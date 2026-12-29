package com.fu.pets.social.identity.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    String SEARCH_WHERE = "(:keyword = '' "
            + "OR u.username LIKE CONCAT('%', :keyword, '%') "
            + "OR u.nickname LIKE CONCAT('%', :keyword, '%') "
            + "OR u.status LIKE CONCAT('%', :keyword, '%') "
            + "OR CASE u.status WHEN 'ENABLED' THEN '启用' WHEN 'DISABLED' THEN '禁用' WHEN 'SOFT_DELETED' THEN '软删除' END LIKE CONCAT('%', :keyword, '%') "
            + "OR EXISTS (SELECT 1 FROM region rg WHERE rg.code = u.province_code AND rg.name LIKE CONCAT('%', :keyword, '%')) "
            + "OR EXISTS (SELECT 1 FROM region rg WHERE rg.code = u.city_code AND rg.name LIKE CONCAT('%', :keyword, '%')) "
            + "OR EXISTS (SELECT 1 FROM region rg WHERE rg.code = u.district_code AND rg.name LIKE CONCAT('%', :keyword, '%')) "
            + "OR EXISTS (SELECT 1 FROM user_role ur JOIN role r ON r.id = ur.role_id WHERE ur.user_id = u.id AND r.name LIKE CONCAT('%', :keyword, '%')))";

    Optional<UserJpaEntity> findByUsername(String username);

    Optional<UserJpaEntity> findByEmail(String email);

    Optional<UserJpaEntity> findByPhone(String phone);

    @Query(value = "SELECT u.* FROM user_account u WHERE " + SEARCH_WHERE + " ORDER BY u.id",
            countQuery = "SELECT COUNT(*) FROM user_account u WHERE " + SEARCH_WHERE,
            nativeQuery = true)
    Page<UserJpaEntity> search(@Param("keyword") String keyword, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "INSERT INTO user_role (user_id, role_id) VALUES (:userId, :roleId)", nativeQuery = true)
    void insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "DELETE FROM user_role WHERE user_id = :userId", nativeQuery = true)
    void deleteUserRoles(@Param("userId") Long userId);

    @Query(value = "SELECT ur.user_id AS userId, r.id AS id, r.code AS code, r.name AS name "
            + "FROM user_role ur JOIN role r ON r.id = ur.role_id WHERE ur.user_id IN :userIds",
            nativeQuery = true)
    List<UserRoleProjection> findRolesByUserIds(@Param("userIds") Set<Long> userIds);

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

    /**
     * Lightweight projection used to batch-load the roles bound to a set of users.
     */
    interface UserRoleProjection {
        Long getUserId();

        Long getId();

        String getCode();

        String getName();
    }
}
