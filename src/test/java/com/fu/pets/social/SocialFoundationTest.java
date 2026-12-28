package com.fu.pets.social;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the social Flyway migrations (12 tables + indexes + foreign keys) and the social
 * permission-point seed assigned to the preset roles.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SocialFoundationTest {

    private static final List<String> SOCIAL_TABLES = List.of(
            "PET", "POST", "POST_COMMENT", "POST_LIKE", "FOLLOW", "CHANNEL_SUBSCRIPTION",
            "WALK_INVITATION", "WALK_SIGNUP", "WALK_MESSAGE", "REPORT", "BLOCK", "NOTIFICATION",
            "BREED");

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // T1 / AC1
    @Test
    void migrationCreatesAllThirteenSocialTablesWithIndexesAndForeignKeys() throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            Set<String> tables = new HashSet<>();
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME").toUpperCase(Locale.ROOT));
                }
            }
            for (String table : SOCIAL_TABLES) {
                assertThat(tables).as("table %s exists", table).contains(table);
            }

            // unique constraints that back idempotent interactions
            assertThat(hasUniqueIndex(md, "POST_LIKE")).as("post_like unique index").isTrue();
            assertThat(hasUniqueIndex(md, "FOLLOW")).as("follow unique index").isTrue();
            assertThat(hasUniqueIndex(md, "CHANNEL_SUBSCRIPTION")).as("channel_subscription unique index").isTrue();
            assertThat(hasUniqueIndex(md, "WALK_SIGNUP")).as("walk_signup unique index").isTrue();
            assertThat(hasUniqueIndex(md, "BREED")).as("breed unique index").isTrue();

            // foreign keys back to the aggregates / identity
            assertThat(hasForeignKey(md, "PET", "OWNER_ID")).as("pet.owner_id FK").isTrue();
            assertThat(hasForeignKey(md, "POST", "AUTHOR_PET_ID")).as("post.author_pet_id FK").isTrue();
            assertThat(hasForeignKey(md, "POST_COMMENT", "POST_ID")).as("post_comment.post_id FK").isTrue();
            assertThat(hasForeignKey(md, "WALK_SIGNUP", "INVITATION_ID")).as("walk_signup.invitation_id FK").isTrue();
            assertThat(hasForeignKey(md, "NOTIFICATION", "RECIPIENT_ID")).as("notification.recipient_id FK").isTrue();
        }
    }

    // T3 / 技术约束
    @Test
    void socialPermissionSeedIsPresentAndAssignedToPresetRoles() {
        assertThat(count("permission")).isEqualTo(10L);
        assertThat(count("role")).isEqualTo(2L);

        List<String> socialCodes = List.of("hall:read", "walk:read", "me:read", "admin:pet:read", "admin:walk:read");
        for (String code : socialCodes) {
            assertThat(countPermissionByCode(code)).as("permission %s exists", code).isEqualTo(1L);
        }

        // 普通用户 (role id 2): hall:read / walk:read / me:read only
        assertThat(permissionCodesForRole(2L))
                .contains("hall:read", "walk:read", "me:read")
                .doesNotContain("admin:pet:read", "admin:walk:read");

        // 管理员 (role id 1): all five
        assertThat(permissionCodesForRole(1L))
                .contains("hall:read", "walk:read", "me:read", "admin:pet:read", "admin:walk:read");
    }

    // T1 / AC3
    @Test
    void breedSeedHasOneHundredSixtyTwoRowsAcrossTenSpecies() {
        assertThat(count("breed")).isEqualTo(162L);
        Long distinctSpecies = jdbcTemplate.queryForObject(
                "SELECT COUNT(DISTINCT species) FROM breed", Long.class);
        assertThat(distinctSpecies).isEqualTo(10L);
    }

    private long count(String table) {
        Long n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return n == null ? 0L : n;
    }

    private long countPermissionByCode(String code) {
        Long n = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM permission WHERE code = ?", Long.class, code);
        return n == null ? 0L : n;
    }

    private List<String> permissionCodesForRole(long roleId) {
        return jdbcTemplate.queryForList(
                "SELECT p.code FROM role_permission rp JOIN permission p ON p.id = rp.permission_id WHERE rp.role_id = ? ORDER BY p.code",
                String.class, roleId);
    }

    private boolean hasUniqueIndex(DatabaseMetaData md, String table) throws Exception {
        try (ResultSet rs = md.getIndexInfo(null, null, table, true, false)) {
            return rs.next();
        }
    }

    private boolean hasForeignKey(DatabaseMetaData md, String table, String column) throws Exception {
        try (ResultSet rs = md.getImportedKeys(null, null, table)) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("FKCOLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
