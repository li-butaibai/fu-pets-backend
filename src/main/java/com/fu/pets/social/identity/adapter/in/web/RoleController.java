package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.CreateRoleCommand;
import com.fu.pets.social.identity.application.UpdateRoleCommand;
import com.fu.pets.social.identity.application.port.in.RoleManageUseCase;
import com.fu.pets.social.identity.application.port.in.RoleQuery;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for role management. Every endpoint requires the {@code role:manage} authority,
 * enforced by the security filter chain.
 */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleQuery roleQuery;
    private final RoleManageUseCase roleManageUseCase;

    public RoleController(RoleQuery roleQuery, RoleManageUseCase roleManageUseCase) {
        this.roleQuery = roleQuery;
        this.roleManageUseCase = roleManageUseCase;
    }

    @GetMapping
    public List<RoleResponse> list() {
        return roleQuery.listAll().stream().map(RoleResponse::from).toList();
    }

    @PostMapping
    public RoleResponse create(@Valid @RequestBody CreateRoleRequest request) {
        return RoleResponse.from(roleManageUseCase.createRole(
                new CreateRoleCommand(request.code(), request.name(), request.permissionIds())));
    }

    @PutMapping("/{id}")
    public RoleResponse update(@PathVariable Long id, @Valid @RequestBody UpdateRoleRequest request) {
        return RoleResponse.from(roleManageUseCase.updateRole(
                id, new UpdateRoleCommand(request.name(), request.permissionIds())));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        roleManageUseCase.deleteRole(id);
        return ApiResponse.ok(null);
    }
}
