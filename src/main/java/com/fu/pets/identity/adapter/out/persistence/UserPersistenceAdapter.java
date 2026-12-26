package com.fu.pets.identity.adapter.out.persistence;

import com.fu.pets.identity.application.port.out.UserRepository;
import com.fu.pets.identity.domain.User;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

/**
 * Outbound adapter: adapts the user aggregate port to Spring Data JPA. Permission codes and role
 * ids are aggregated with lightweight native queries across the join tables.
 */
@Component
public class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository userJpaRepository;

    public UserPersistenceAdapter(UserJpaRepository userJpaRepository) {
        this.userJpaRepository = userJpaRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity saved = userJpaRepository.save(toEntity(user));
        user.getRoleIds().forEach(roleId -> userJpaRepository.insertUserRole(saved.getId(), roleId));
        user.setId(saved.getId());
        return user;
    }

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id).map(entity -> {
            User user = toDomain(entity);
            user.setRoleIds(findRoleIdsByUserId(id));
            return user;
        });
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userJpaRepository.findByUsername(username).map(this::toDomain);
    }

    @Override
    public Set<Long> findRoleIdsByUserId(Long userId) {
        return userJpaRepository.findRoleIdsByUserId(userId);
    }

    @Override
    public Set<String> findRoleCodesByUserId(Long userId) {
        return userJpaRepository.findRoleCodesByUserId(userId);
    }

    @Override
    public Set<String> findPermissionCodesByUserId(Long userId) {
        return userJpaRepository.findPermissionCodesByUserId(userId);
    }

    private User toDomain(UserJpaEntity entity) {
        User user = new User();
        user.setId(entity.getId());
        user.setUsername(entity.getUsername());
        user.setPasswordHash(entity.getPasswordHash());
        user.setNickname(entity.getNickname());
        user.setAvatar(entity.getAvatar());
        user.setPhone(entity.getPhone());
        user.setEmail(entity.getEmail());
        user.setProvinceCode(entity.getProvinceCode());
        user.setCityCode(entity.getCityCode());
        user.setDistrictCode(entity.getDistrictCode());
        user.setStatus(entity.getStatus());
        user.setCreatedAt(entity.getCreatedAt());
        user.setUpdatedAt(entity.getUpdatedAt());
        return user;
    }

    private UserJpaEntity toEntity(User user) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.setId(user.getId());
        entity.setUsername(user.getUsername());
        entity.setPasswordHash(user.getPasswordHash());
        entity.setNickname(user.getNickname());
        entity.setAvatar(user.getAvatar());
        entity.setPhone(user.getPhone());
        entity.setEmail(user.getEmail());
        entity.setProvinceCode(user.getProvinceCode());
        entity.setCityCode(user.getCityCode());
        entity.setDistrictCode(user.getDistrictCode());
        entity.setStatus(user.getStatus());
        entity.setCreatedAt(user.getCreatedAt());
        entity.setUpdatedAt(user.getUpdatedAt());
        return entity;
    }
}
