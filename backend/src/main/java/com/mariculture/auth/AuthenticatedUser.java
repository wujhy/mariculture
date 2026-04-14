package com.mariculture.auth;

import java.time.Instant;

public record AuthenticatedUser(String username, String displayName, AppRole role, Instant expiresAt) {

    public AuthProfile profile() {
        return new AuthProfile(username, displayName, role.code(), role.permissionCodes());
    }

    public boolean hasPermission(AppPermission permission) {
        return role.hasPermission(permission);
    }

    public String roleCode() {
        return role.code();
    }
}
