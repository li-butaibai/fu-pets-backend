package com.fu.pets.social.identity.adapter.out.persistence;

import com.fu.pets.social.identity.application.port.out.RoleRepository;
import com.fu.pets.social.identity.domain.Role;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the role port to Spring Data JPA. Permission bindings live in the pure
 * {@code role_permission} join table and are read / written with lightweight native queries, mirroring
 * {@link PermissionPersistenceAdapter}'s treatment of the same table.
 */
@Component
public class RolePersistenceAdapter implements RoleRepository {

    private final RoleJpaRepository roleJpaRepository;

    public RolePersistenceAdapter(RoleJpaRepository roleJpaRepository) {
        this.roleJpaRepository = roleJpaRepository;
    }

    @Override
    public Optional<Role> findById(Long id) {
        return roleJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Role> findByCode(String code) {
        return roleJpaRepository.findByCode(code).map(this::toDomain);
    }

    @Override
    public List<Role> findAll() {
        return roleJpaRepository.findAll().stream().map(entity -> {
            Role role = toDomain(entity);
            role.setPermissionIds(roleJpaRepository.findPermissionIdsByRoleId(entity.getId()));
            return role;
        }).toList();
    }

    @Override
    public Role save(Role role) {
        RoleJpaEntity saved = roleJpaRepository.save(toEntity(role));
        role.setId(saved.getId());
        roleJpaRepository.deleteRolePermissions(saved.getId());
        role.getPermissionIds().forEach(permissionId ->
                roleJpaRepository.insertRolePermission(saved.getId(), permissionId));
        return role;
    }

    @Override
    public void deleteById(Long id) {
        roleJpaRepository.deleteRolePermissions(id);
        roleJpaRepository.deleteById(id);
    }

    @Override
    public boolean existsUserRoleReference(Long roleId) {
        return roleJpaRepository.countUserRoleReferences(roleId) > 0;
    }

    private Role toDomain(RoleJpaEntity entity) {
        Role role = new Role();
        role.setId(entity.getId());
        role.setCode(entity.getCode());
        role.setName(entity.getName());
        role.setSystem(entity.isSystem());
        role.setCreatedAt(entity.getCreatedAt());
        role.setUpdatedAt(entity.getUpdatedAt());
        return role;
    }

    private RoleJpaEntity toEntity(Role role) {
        RoleJpaEntity entity = new RoleJpaEntity();
        entity.setId(role.getId());
        entity.setCode(role.getCode());
        entity.setName(role.getName());
        entity.setSystem(role.isSystem());
        entity.setCreatedAt(role.getCreatedAt());
        entity.setUpdatedAt(role.getUpdatedAt());
        return entity;
    }
}
