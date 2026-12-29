package com.fu.pets.social.identity.adapter.in.web;

import org.springframework.http.HttpStatus;

/**
 * Error codes aligned with the technical design error-code table.
 */
public enum ApiErrorCode {

    VALIDATION_FAILED(40001, HttpStatus.BAD_REQUEST, "参数校验失败"),
    BAD_CREDENTIALS(40002, HttpStatus.BAD_REQUEST, "用户名或密码错误"),
    ACCOUNT_DISABLED(40003, HttpStatus.BAD_REQUEST, "账号已被禁用"),
    UNAUTHORIZED(40101, HttpStatus.UNAUTHORIZED, "未登录或登录已过期"),
    INVALID_REFRESH_TOKEN(40102, HttpStatus.UNAUTHORIZED, "登录已过期，请重新登录"),
    ACCESS_DENIED(40301, HttpStatus.FORBIDDEN, "无权限访问"),
    NOT_FOUND(40401, HttpStatus.NOT_FOUND, "资源不存在"),
    USERNAME_CONFLICT(40901, HttpStatus.CONFLICT, "用户名已被占用"),
    ROLE_CODE_CONFLICT(40902, HttpStatus.CONFLICT, "角色 code 已存在"),
    PERMISSION_CODE_CONFLICT(40903, HttpStatus.CONFLICT, "权限点 code 已存在"),
    ROLE_IN_USE(40904, HttpStatus.CONFLICT, "该角色仍被用户使用，禁止删除"),
    PERMISSION_IN_USE(40905, HttpStatus.CONFLICT, "该权限点仍被角色引用，禁止删除"),
    PROTECTED_ADMIN(40906, HttpStatus.CONFLICT, "内置管理员不可禁用 / 删除 / 降权"),
    PRESET_ROLE_PROTECTED(40907, HttpStatus.CONFLICT, "预置角色不可删除 / 改名"),
    USERNAME_IMMUTABLE(40908, HttpStatus.CONFLICT, "用户名创建后不可修改"),
    EMAIL_CONFLICT(40909, HttpStatus.CONFLICT, "邮箱已被占用"),
    PHONE_CONFLICT(40910, HttpStatus.CONFLICT, "手机号已被占用"),
    SYSTEM_ERROR(50000, HttpStatus.INTERNAL_SERVER_ERROR, "系统错误");

    private final int code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ApiErrorCode(int code, HttpStatus httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public int code() {
        return code;
    }

    public HttpStatus httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
