package com.mariculture.auth;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mariculture.api.UnauthorizedException;
import com.mariculture.config.AppAuthProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class TokenService {

    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final AppAuthProperties authProperties;
    private final ObjectMapper objectMapper;

    public TokenService(AppAuthProperties authProperties, ObjectMapper objectMapper) {
        this.authProperties = authProperties;
        this.objectMapper = objectMapper;
    }

    public AuthSession issueSession(AppAuthProperties.User user) {
        AppRole role = AppRole.fromCode(user.getRole());
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(authProperties.getTokenTtl());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("iss", authProperties.getIssuer());
        payload.put("sub", user.getUsername());
        payload.put("name", user.getDisplayName());
        payload.put("role", role.code());
        payload.put("iat", issuedAt.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String token = signToken(payload);
        return new AuthSession(
                token,
                "Bearer",
                expiresAt.toString(),
                new AuthProfile(user.getUsername(), user.getDisplayName(), role.code(), role.permissionCodes())
        );
    }

    public AuthenticatedUser parse(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("缺少访问令牌");
        }

        String[] segments = token.split("\\.");
        if (segments.length != 3) {
            throw new UnauthorizedException("访问令牌格式不正确");
        }

        String content = segments[0] + "." + segments[1];
        byte[] expectedSignature = hmac(content);
        byte[] actualSignature = decodeSegment(segments[2]);
        if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
            throw new UnauthorizedException("访问令牌签名无效");
        }

        Map<String, Object> payload = readPayload(segments[1]);
        String issuer = readString(payload, "iss");
        if (!authProperties.getIssuer().equals(issuer)) {
            throw new UnauthorizedException("访问令牌签发方不正确");
        }

        long expiresAtEpoch = readLong(payload, "exp");
        Instant expiresAt = Instant.ofEpochSecond(expiresAtEpoch);
        if (expiresAt.isBefore(Instant.now())) {
            throw new UnauthorizedException("访问令牌已过期");
        }

        return new AuthenticatedUser(
                readString(payload, "sub"),
                readString(payload, "name"),
                AppRole.fromCode(readString(payload, "role")),
                expiresAt
        );
    }

    private String signToken(Map<String, Object> payload) {
        String headerSegment = encodeSegment(Map.of("alg", "HS256", "typ", "JWT"));
        String payloadSegment = encodeSegment(payload);
        String content = headerSegment + "." + payloadSegment;
        String signatureSegment = URL_ENCODER.encodeToString(hmac(content));
        return content + "." + signatureSegment;
    }

    private Map<String, Object> readPayload(String payloadSegment) {
        try {
            return objectMapper.readValue(decodeSegment(payloadSegment), MAP_TYPE);
        } catch (Exception exception) {
            throw new UnauthorizedException("访问令牌内容不正确");
        }
    }

    private String encodeSegment(Object value) {
        try {
            return URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(value));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to encode auth token", exception);
        }
    }

    private byte[] decodeSegment(String value) {
        try {
            return URL_DECODER.decode(value);
        } catch (IllegalArgumentException exception) {
            throw new UnauthorizedException("访问令牌编码不正确");
        }
    }

    private byte[] hmac(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(authProperties.getTokenSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to sign auth token", exception);
        }
    }

    private String readString(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new UnauthorizedException("访问令牌缺少字段: " + key);
    }

    private long readLong(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new UnauthorizedException("访问令牌缺少字段: " + key);
    }
}
