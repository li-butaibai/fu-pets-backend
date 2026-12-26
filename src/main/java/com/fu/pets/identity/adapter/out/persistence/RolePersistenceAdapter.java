package com.fu.pets.identity.adapter.out.persistence;

import com.fu.pets.identity.application.port.out.RoleRepository;
import com.fu.pets.identity.domain.Role;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Outbound adapter: adapts the role port to Spring Data JPA.
 */
@Component
public class RolePersistenceAdapter implements RoleRepository {

    private final RoleJpaRepository roleJpaRepository;

    public RolePersistenceAdapter(RoleJpaRepository roleJpaRepository) {
        this.roleJpaRepository = roleJpaRepository;
    }

    @Override
    public Optional<Role> findByCode(String code) {
        return roleJpaRepository.findByCode(code).map(this::toDomain);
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
}
