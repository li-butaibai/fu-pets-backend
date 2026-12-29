package com.fu.pets.social.identity.domain;

/**
 * The built-in admin account must not be disabled, deleted or demoted.
 * Maps to {@code 40906}「内置管理员不可禁用 / 删除 / 降权」.
 */
public class ProtectedAdminException extends RuntimeException {

    public ProtectedAdminException() {
        super("Protected admin");
    }
}
