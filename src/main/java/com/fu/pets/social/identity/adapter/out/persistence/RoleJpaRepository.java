package com.fu.pets.social.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface RoleJpaRepository extends JpaRepository<RoleJpaEntity, Long> {

    Optional<RoleJpaEntity> findByCode(String code);

    @Query(value = "SELECT rp.permission_id FROM role_permission rp WHERE rp.role_id = :roleId", nativeQuery = true)
    Set<Long> findPermissionIdsByRoleId(@Param("roleId") Long roleId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "INSERT INTO role_permission (role_id, permission_id) VALUES (:roleId, :permissionId)", nativeQuery = true)
    void insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM role_permission WHERE role_id = :roleId", nativeQuery = true)
    void deleteRolePermissions(@Param("roleId") Long roleId);

    @Query(value = "SELECT COUNT(*) FROM user_role WHERE role_id = :roleId", nativeQuery = true)
    long countUserRoleReferences(@Param("roleId") Long roleId);
}
