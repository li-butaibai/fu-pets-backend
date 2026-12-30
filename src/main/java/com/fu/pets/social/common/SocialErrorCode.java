package com.fu.pets.social.common;

import org.springframework.http.HttpStatus;

/**
 * Error codes for the social bounded context, aligned with the technical-design error-code table.
 * Distinct from identity's {@code ApiErrorCode} by design: social resources carry stable codes in
 * the 10002~70001 range (unauthenticated access is handled globally by identity's 40101).
 */
public enum SocialErrorCode {

    FORBIDDEN(10002, HttpStatus.FORBIDDEN, "无权限"),
    RESOURCE_NOT_FOUND(10003, HttpStatus.NOT_FOUND, "资源不存在"),
    BAD_REQUEST(10004, HttpStatus.BAD_REQUEST, "参数错误"),

    PET_PROFILE_REQUIRED(20001, HttpStatus.BAD_REQUEST, "请补充种类/昵称/头像"),
    UNSUPPORTED_IMAGE_TYPE(20002, HttpStatus.BAD_REQUEST, "请上传图片格式文件"),
    IMAGE_TOO_LARGE(20003, HttpStatus.BAD_REQUEST, "图片过大"),
    NICKNAME_TOO_LONG(20004, HttpStatus.BAD_REQUEST, "字数超出限制"),
    INTRO_TOO_LONG(20005, HttpStatus.BAD_REQUEST, "字数超出限制"),
    ALBUM_TOO_MANY(20006, HttpStatus.BAD_REQUEST, "相册最多 30 张"),
    CURRENT_PET_IN_USE(20007, HttpStatus.CONFLICT, "当前宠物不能删除，请先切换"),

    POST_EMPTY(30001, HttpStatus.BAD_REQUEST, "请填写内容或添加照片"),
    POST_PHOTOS_TOO_MANY(30002, HttpStatus.BAD_REQUEST, "最多上传 9 张照片"),
    COMMENT_TOO_LONG(30003, HttpStatus.BAD_REQUEST, "字数超出限制"),

    BLOCKED_INTERACTION(40001, HttpStatus.FORBIDDEN, "无法互动该宠物"),

    WALK_DOG_ONLY(50001, HttpStatus.BAD_REQUEST, "约遛仅限狗"),
    WALK_SCALE_LIMIT(50002, HttpStatus.BAD_REQUEST, "上限最多 100"),
    WALK_FULL(50003, HttpStatus.CONFLICT, "该邀约已满员"),
    WALK_CHECKIN_WINDOW(50004, HttpStatus.CONFLICT, "不在签到窗口内"),
    WALK_STATE_INVALID(50005, HttpStatus.CONFLICT, "当前状态不可操作"),
    WALK_NOT_INITIATOR(50006, HttpStatus.FORBIDDEN, "仅发起人可操作"),
    WALK_NOT_PARTICIPANT(50007, HttpStatus.FORBIDDEN, "仅参与者可操作"),
    WALK_REQUIRED_MISSING(50008, HttpStatus.BAD_REQUEST, "请填写日期时段与地点"),
    WALK_TIME_NOT_FUTURE(50009, HttpStatus.BAD_REQUEST, "约遛时间必须在未来"),

    REPORT_TARGET_INVALID(60001, HttpStatus.BAD_REQUEST, "举报对象非法"),
    BLOCK_CONFLICT(60002, HttpStatus.CONFLICT, "已拉黑或对象不存在"),

    ADMIN_ONLY(70001, HttpStatus.FORBIDDEN, "无访问权限");

    private final int code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;

    SocialErrorCode(int code, HttpStatus httpStatus, String defaultMessage) {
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

    public static SocialErrorCode byCode(int code) {
        for (SocialErrorCode error : values()) {
            if (error.code == code) {
                return error;
            }
        }
        return null;
    }
}
