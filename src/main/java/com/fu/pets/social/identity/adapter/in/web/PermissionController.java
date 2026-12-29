package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.CreatePermissionCommand;
import com.fu.pets.social.identity.application.UpdatePermissionCommand;
import com.fu.pets.social.identity.application.port.in.PermissionManageUseCase;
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
 * REST adapter for the permission-point dictionary. Every endpoint requires the
 * {@code permission:manage} authority, enforced by the security filter chain.
 */
@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final PermissionManageUseCase permissionManageUseCase;

    public PermissionController(PermissionManageUseCase permissionManageUseCase) {
        this.permissionManageUseCase = permissionManageUseCase;
    }

    @GetMapping
    public List<PermissionResponse> list() {
        return permissionManageUseCase.listPermissions().stream().map(PermissionResponse::from).toList();
    }

    @PostMapping
    public PermissionResponse create(@Valid @RequestBody CreatePermissionRequest request) {
        return PermissionResponse.from(permissionManageUseCase.createPermission(
                new CreatePermissionCommand(request.code(), request.name())));
    }

    @PutMapping("/{id}")
    public PermissionResponse update(@PathVariable Long id, @Valid @RequestBody UpdatePermissionRequest request) {
        return PermissionResponse.from(permissionManageUseCase.updatePermission(
                id, new UpdatePermissionCommand(request.name())));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        permissionManageUseCase.deletePermission(id);
        return ApiResponse.ok(null);
    }
}
