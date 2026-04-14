package com.mariculture.auth;

import java.util.List;

public record AuthProfile(String username, String displayName, String role, List<String> permissions) {
}
