package com.fu.pets.social.identity.domain;

/**
 * A preset role ({@code system=true}) must not be deleted or renamed.
 * Maps to {@code 40907}「预置角色不可删除 / 改名」.
 */
public class PresetRoleProtectedException extends RuntimeException {

    public PresetRoleProtectedException() {
        super("Preset role is protected");
    }
}
