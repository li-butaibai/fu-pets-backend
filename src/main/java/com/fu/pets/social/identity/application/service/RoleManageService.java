package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.CreateRoleCommand;
import com.fu.pets.social.identity.application.UpdateRoleCommand;
import com.fu.pets.social.identity.application.port.in.RoleManageUseCase;
import com.fu.pets.social.identity.application.port.out.PermissionRepository;
import com.fu.pets.social.identity.application.port.out.RoleRepository;
import com.fu.pets.social.identity.domain.PresetRoleProtectedException;
import com.fu.pets.social.identity.domain.RegistrationValidationException;
import com.fu.pets.social.identity.domain.Role;
import com.fu.pets.social.identity.domain.RoleCodeConflictException;
import com.fu.pets.social.identity.domain.RoleInUseException;
import com.fu.pets.social.identity.domain.RoleNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * Admin flows for role management. The code is unique and immutable after creation; preset roles
 * ({@code system=true}) cannot be renamed or deleted; a role still bound to users cannot be deleted.
 */
@Service
public class RoleManageService implements RoleManageUseCase {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public RoleManageService(RoleRepository roleRepository, PermissionRepository permissionRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Override
    @Transactional
    public Role createRole(CreateRoleCommand command) {
        if (roleRepository.findByCode(command.code()).isPresent()) {
            throw new RoleCodeConflictException();
        }
        Set<Long> permissionIds = normalize(command.permissionIds());
        validatePermissionsExist(permissionIds);

        LocalDateTime now = LocalDateTime.now();
        Role role = new Role(command.code(), command.name(), false);
        role.setPermissionIds(permissionIds);
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        return roleRepository.save(role);
    }

    @Override
    @Transactional
    public Role updateRole(Long id, UpdateRoleCommand command) {
        Role role = roleRepository.findById(id).orElseThrow(RoleNotFoundException::new);
        if (role.isSystem() && !role.getName().equals(command.name())) {
            throw new PresetRoleProtectedException();
        }
        Set<Long> permissionIds = normalize(command.permissionIds());
        validatePermissionsExist(permissionIds);

        role.setName(command.name());
        role.setPermissionIds(permissionIds);
        role.setUpdatedAt(LocalDateTime.now());
        return roleRepository.save(role);
    }

    @Override
    @Transactional
    public void deleteRole(Long id) {
        Role role = roleRepository.findById(id).orElseThrow(RoleNotFoundException::new);
        if (role.isSystem()) {
            throw new PresetRoleProtectedException();
        }
        if (roleRepository.existsUserRoleReference(id)) {
            throw new RoleInUseException();
        }
        roleRepository.deleteById(id);
    }

    private void validatePermissionsExist(Set<Long> permissionIds) {
        for (Long permissionId : permissionIds) {
            if (permissionRepository.findById(permissionId).isEmpty()) {
                throw new RegistrationValidationException("权限点不存在");
            }
        }
    }

    private Set<Long> normalize(Set<Long> permissionIds) {
        return permissionIds == null ? new HashSet<>() : new HashSet<>(permissionIds);
    }
}
