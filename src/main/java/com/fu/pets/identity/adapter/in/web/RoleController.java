package com.fu.pets.identity.adapter.in.web;

import com.fu.pets.identity.application.port.in.RoleQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only role catalog for the user-management form. Requires the {@code role:manage} authority
 * (enforced by the security filter chain); the full role-management flows are a later story.
 */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleQuery roleQuery;

    public RoleController(RoleQuery roleQuery) {
        this.roleQuery = roleQuery;
    }

    @GetMapping
    public List<RoleResponse> list() {
        return roleQuery.listAll().stream().map(RoleResponse::from).toList();
    }
}
