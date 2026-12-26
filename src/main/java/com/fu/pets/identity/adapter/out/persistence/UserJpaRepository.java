package com.fu.pets.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    @Query(value = "SELECT ur.role_id FROM user_role ur WHERE ur.user_id = :userId", nativeQuery = true)
    Set<Long> findRoleIdsByUserId(@Param("userId") Long userId);

    @Query(value = "SELECT DISTINCT p.code FROM permission p "
            + "JOIN role_permission rp ON rp.permission_id = p.id "
            + "JOIN user_role ur ON ur.role_id = rp.role_id "
            + "WHERE ur.user_id = :userId", nativeQuery = true)
    Set<String> findPermissionCodesByUserId(@Param("userId") Long userId);
}
