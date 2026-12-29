package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.domain.Role;

import java.util.List;

/**
 * Inbound query for the role catalog (read-only). Used by the user-management form to offer role
 * assignment; the full role-management flows are a later story.
 */
public interface RoleQuery {

    List<Role> listAll();
}
