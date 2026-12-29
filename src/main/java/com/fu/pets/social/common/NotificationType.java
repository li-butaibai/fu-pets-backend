package com.fu.pets.social.common;

/**
 * Shared notification trigger types. Living in the {@code common} shared kernel lets the producing
 * subdomains (follow / post / walk) pass a typed constant to the decoupled notification writer
 * without importing the notification subdomain internals.
 */
public enum NotificationType {

    /** 被关注 */
    FOLLOWED,
    /** 被点赞 */
    LIKED,
    /** 被评论 */
    COMMENTED,
    /** 关注请求 */
    FOLLOW_REQUEST,
    /** 约遛报名 */
    WALK_SIGNUP,
    /** 约遛确认 */
    WALK_CONFIRM,
    /** 约遛取消 */
    WALK_CANCEL,
    /** 约遛撤回 */
    WALK_WITHDRAW
}
