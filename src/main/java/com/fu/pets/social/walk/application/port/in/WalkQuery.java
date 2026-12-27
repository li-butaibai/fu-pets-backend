package com.fu.pets.social.walk.application.port.in;

import com.fu.pets.social.walk.application.WalkAdminView;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin-facing read port for the walk subdomain: the full invitation list (all statuses, OFFLINE
 * included) filtered by a username/phone keyword (initiator or participant), region, initiator
 * username/phone, an inclusive {@code [from, to]} activity-time range and an exact status.
 */
public interface WalkQuery {

    List<WalkAdminView> listAdminWalks(String keyword, String region, String initiatorKeyword,
                                       LocalDateTime from, LocalDateTime to, String status);
}
