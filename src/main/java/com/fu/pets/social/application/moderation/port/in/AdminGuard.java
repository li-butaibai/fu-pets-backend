package com.fu.pets.social.application.moderation.port.in;

/**
 * Admin role guard consumed by the admin subdomain: throws {@code 70001} unless the caller is bound
 * to the preset {@code admin} role. Exposed here so the admin subdomain stays on the
 * {@code admin -> moderation} dependency edge and never reaches into identity directly.
 */
public interface AdminGuard {

    void requireAdmin(Long userId);
}
