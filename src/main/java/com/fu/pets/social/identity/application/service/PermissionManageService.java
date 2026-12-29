package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.CreatePermissionCommand;
import com.fu.pets.social.identity.application.UpdatePermissionCommand;
import com.fu.pets.social.identity.application.port.in.PermissionManageUseCase;
import com.fu.pets.social.identity.application.port.out.PermissionRepository;
import com.fu.pets.social.identity.domain.Permission;
import com.fu.pets.social.identity.domain.PermissionCodeConflictException;
import com.fu.pets.social.identity.domain.PermissionInUseException;
import com.fu.pets.social.identity.domain.PermissionNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin flows for the permission-point dictionary. The code is unique and immutable after creation;
 * deletion is rejected while any role still references the permission.
 */
@Service
public class PermissionManageService implements PermissionManageUseCase {

    private final PermissionRepository permissionRepository;

    public PermissionManageService(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Permission> listPermissions() {
        return permissionRepository.findAll();
    }

    @Override
    @Transactional
    public Permission createPermission(CreatePermissionCommand command) {
        if (permissionRepository.findByCode(command.code()).isPresent()) {
            throw new PermissionCodeConflictException();
        }
        LocalDateTime now = LocalDateTime.now();
        Permission permission = new Permission(command.code(), command.name());
        permission.setCreatedAt(now);
        permission.setUpdatedAt(now);
        return permissionRepository.save(permission);
    }

    @Override
    @Transactional
    public Permission updatePermission(Long id, UpdatePermissionCommand command) {
        Permission permission = permissionRepository.findById(id)
                .orElseThrow(PermissionNotFoundException::new);
        permission.setName(command.name());
        permission.setUpdatedAt(LocalDateTime.now());
        return permissionRepository.save(permission);
    }

    @Override
    @Transactional
    public void deletePermission(Long id) {
        permissionRepository.findById(id).orElseThrow(PermissionNotFoundException::new);
        if (permissionRepository.existsRolePermissionReference(id)) {
            throw new PermissionInUseException();
        }
        permissionRepository.deleteById(id);
    }
}
