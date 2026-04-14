package com.mariculture.auth;

public record AuthSession(String accessToken, String tokenType, String expiresAt, AuthProfile user) {
}
