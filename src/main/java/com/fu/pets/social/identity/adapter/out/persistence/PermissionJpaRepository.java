package com.fu.pets.social.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PermissionJpaRepository extends JpaRepository<PermissionJpaEntity, Long> {

    Optional<PermissionJpaEntity> findByCode(String code);

    List<PermissionJpaEntity> findAllByOrderByIdAsc();

    @Query(value = "SELECT COUNT(*) FROM role_permission WHERE permission_id = :permissionId", nativeQuery = true)
    long countRolePermissionReferences(@Param("permissionId") Long permissionId);
}
