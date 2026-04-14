package com.mariculture.auth;

import com.mariculture.api.UnauthorizedException;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum AppRole {

    ADMIN("ADMIN", Set.of(AppPermission.values())),
    DISPATCHER("DISPATCHER", Set.of(
            AppPermission.DASHBOARD_VIEW,
            AppPermission.SPECIES_VIEW,
            AppPermission.BATCH_VIEW,
            AppPermission.FEEDING_VIEW,
            AppPermission.FEEDING_MANAGE,
            AppPermission.CAGE_VIEW,
            AppPermission.CAGE_MANAGE,
            AppPermission.ALERT_VIEW,
            AppPermission.ALERT_MANAGE,
            AppPermission.TASK_VIEW,
            AppPermission.TASK_MANAGE,
            AppPermission.INSPECTION_VIEW,
            AppPermission.WATER_QUALITY_VIEW,
            AppPermission.DEVICE_VIEW,
            AppPermission.DEVICE_MANAGE,
            AppPermission.MAINTENANCE_VIEW,
            AppPermission.MAINTENANCE_MANAGE,
            AppPermission.DICTIONARY_VIEW
    )),
    INSPECTOR("INSPECTOR", Set.of(
            AppPermission.DASHBOARD_VIEW,
            AppPermission.SPECIES_VIEW,
            AppPermission.BATCH_VIEW,
            AppPermission.CAGE_VIEW,
            AppPermission.ALERT_VIEW,
            AppPermission.ALERT_MANAGE,
            AppPermission.TASK_VIEW,
            AppPermission.TASK_MANAGE,
            AppPermission.INSPECTION_VIEW,
            AppPermission.INSPECTION_CREATE,
            AppPermission.WATER_QUALITY_VIEW,
            AppPermission.WATER_QUALITY_CREATE
    ));

    private final String code;
    private final Set<AppPermission> permissions;

    AppRole(String code, Set<AppPermission> permissions) {
        this.code = code;
        this.permissions = Set.copyOf(permissions);
    }

    public String code() {
        return code;
    }

    public boolean hasPermission(AppPermission permission) {
        return permissions.contains(permission);
    }

    public List<String> permissionCodes() {
        return permissions.stream()
                .map(AppPermission::code)
                .sorted()
                .toList();
    }

    public static AppRole fromCode(String code) {
        String normalized = code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(role -> role.code.equals(normalized))
                .findFirst()
                .orElseThrow(() -> new UnauthorizedException("账号角色不受支持: " + code));
    }
}
