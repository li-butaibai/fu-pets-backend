package com.fu.pets.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByUsername(String username);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "INSERT INTO user_role (user_id, role_id) VALUES (:userId, :roleId)", nativeQuery = true)
    void insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Query(value = "SELECT ur.role_id FROM user_role ur WHERE ur.user_id = :userId", nativeQuery = true)
    Set<Long> findRoleIdsByUserId(@Param("userId") Long userId);

    @Query(value = "SELECT r.code FROM role r JOIN user_role ur ON ur.role_id = r.id WHERE ur.user_id = :userId",
            nativeQuery = true)
    Set<String> findRoleCodesByUserId(@Param("userId") Long userId);

    @Query(value = "SELECT DISTINCT p.code FROM permission p "
            + "JOIN role_permission rp ON rp.permission_id = p.id "
            + "JOIN user_role ur ON ur.role_id = rp.role_id "
            + "WHERE ur.user_id = :userId", nativeQuery = true)
    Set<String> findPermissionCodesByUserId(@Param("userId") Long userId);
}
