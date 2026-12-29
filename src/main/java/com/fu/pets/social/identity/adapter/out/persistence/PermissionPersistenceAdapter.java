package com.fu.pets.social.identity.adapter.out.persistence;

import com.fu.pets.social.identity.application.port.out.PermissionRepository;
import com.fu.pets.social.identity.domain.Permission;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the permission port to Spring Data JPA. Role references are counted with
 * a lightweight native query over the {@code role_permission} join table.
 */
@Component
public class PermissionPersistenceAdapter implements PermissionRepository {

    private final PermissionJpaRepository permissionJpaRepository;

    public PermissionPersistenceAdapter(PermissionJpaRepository permissionJpaRepository) {
        this.permissionJpaRepository = permissionJpaRepository;
    }

    @Override
    public List<Permission> findAll() {
        return permissionJpaRepository.findAllByOrderByIdAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Permission> findById(Long id) {
        return permissionJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Permission> findByCode(String code) {
        return permissionJpaRepository.findByCode(code).map(this::toDomain);
    }

    @Override
    public Permission save(Permission permission) {
        PermissionJpaEntity saved = permissionJpaRepository.save(toEntity(permission));
        permission.setId(saved.getId());
        return permission;
    }

    @Override
    public void deleteById(Long id) {
        permissionJpaRepository.deleteById(id);
    }

    @Override
    public boolean existsRolePermissionReference(Long permissionId) {
        return permissionJpaRepository.countRolePermissionReferences(permissionId) > 0;
    }

    private Permission toDomain(PermissionJpaEntity entity) {
        Permission permission = new Permission();
        permission.setId(entity.getId());
        permission.setCode(entity.getCode());
        permission.setName(entity.getName());
        permission.setCreatedAt(entity.getCreatedAt());
        permission.setUpdatedAt(entity.getUpdatedAt());
        return permission;
    }

    private PermissionJpaEntity toEntity(Permission permission) {
        PermissionJpaEntity entity = new PermissionJpaEntity();
        entity.setId(permission.getId());
        entity.setCode(permission.getCode());
        entity.setName(permission.getName());
        entity.setCreatedAt(permission.getCreatedAt());
        entity.setUpdatedAt(permission.getUpdatedAt());
        return entity;
    }
}
