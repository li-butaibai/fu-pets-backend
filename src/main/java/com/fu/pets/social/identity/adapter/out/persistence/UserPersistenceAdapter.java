package com.fu.pets.social.identity.adapter.out.persistence;

import com.fu.pets.social.identity.application.UserSearchResult;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.Role;
import com.fu.pets.social.identity.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    public User update(User user) {
        return toDomain(userJpaRepository.save(toEntity(user)));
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
    public Optional<User> findByEmail(String email) {
        return userJpaRepository.findByEmail(email).map(this::toDomain);
    }

    @Override
    public Optional<User> findByPhone(String phone) {
        return userJpaRepository.findByPhone(phone).map(this::toDomain);
    }

    @Override
    public UserSearchResult search(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page - 1, size);
        Page<UserJpaEntity> result = userJpaRepository.search(keyword == null ? "" : keyword, pageable);
        List<User> users = result.getContent().stream().map(this::toDomain).toList();
        return new UserSearchResult(users, result.getTotalElements());
    }

    @Override
    public void replaceUserRoles(Long userId, Set<Long> roleIds) {
        userJpaRepository.deleteUserRoles(userId);
        roleIds.forEach(roleId -> userJpaRepository.insertUserRole(userId, roleId));
    }

    @Override
    public Map<Long, List<Role>> findRolesByUserIds(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Role>> result = new HashMap<>();
        for (UserJpaRepository.UserRoleProjection projection : userJpaRepository.findRolesByUserIds(userIds)) {
            Role role = new Role();
            role.setId(projection.getId());
            role.setCode(projection.getCode());
            role.setName(projection.getName());
            result.computeIfAbsent(projection.getUserId(), key -> new ArrayList<>()).add(role);
        }
        return result;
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
