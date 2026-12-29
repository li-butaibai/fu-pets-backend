package com.fu.pets.social.identity;

import com.fu.pets.social.identity.adapter.in.web.JwtAuthenticationFilter;
import com.fu.pets.social.identity.application.port.in.AuthenticatedUserQuery;
import com.fu.pets.social.identity.application.port.in.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IdentityFoundationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private AuthenticatedUserQuery authenticatedUserQuery;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // T1 / AC1
    @Test
    void migrationsCreateAllTablesAndUniqueIndexes() throws Exception {
        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData md = conn.getMetaData();
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME").toUpperCase(Locale.ROOT));
                }
            }
            for (String expected : List.of("USER_ACCOUNT", "ROLE", "PERMISSION", "USER_ROLE",
                    "ROLE_PERMISSION", "REFRESH_TOKEN", "REGION")) {
                assertThat(tables).as("table %s exists", expected).contains(expected);
            }
            assertThat(hasUniqueColumn(md, "USER_ACCOUNT", "USERNAME")).isTrue();
            assertThat(hasUniqueColumn(md, "ROLE", "CODE")).isTrue();
            assertThat(hasUniqueColumn(md, "PERMISSION", "CODE")).isTrue();
            assertThat(hasUniqueColumn(md, "REFRESH_TOKEN", "TOKEN_HASH")).isTrue();
            assertThat(hasUniqueColumn(md, "REGION", "CODE")).isTrue();
        }
    }

    // T2 / AC2
    @Test
    void seedDataIsPresent() {
        // identity seeds 4 permission points (V3, item:read 已清理) ; social adds 5 more (V5) -> 9 in total
        assertThat(count("permission")).isEqualTo(9L);
        assertThat(count("role")).isEqualTo(2L);
        assertThat(count("user_account")).isEqualTo(1L);

        Long systemRoles = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role WHERE is_system = TRUE", Long.class);
        assertThat(systemRoles).isEqualTo(2L);

        String hash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM user_account WHERE username = 'admin'", String.class);
        assertThat(hash).isNotNull();
        assertThat(passwordEncoder.matches("123456", hash)).as("admin password is BCrypt(123456)").isTrue();

        Long provinces = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM region WHERE level = 1", Long.class);
        Long totalRegions = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM region", Long.class);
        assertThat(provinces).isEqualTo(34L);
        assertThat(totalRegions).isGreaterThan(3000L);
    }

    // T3 / AC3
    @Test
    void successResponseUsesUnifiedEnvelope() throws Exception {
        String token = tokenService.issueAccessToken(1L, "admin");
        mockMvc.perform(get("/api/permissions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("ok"))
                .andExpect(jsonPath("$.data").isArray());
    }

    // T4 / AC4
    @Test
    void businessExceptionMapsToErrorEnvelope() throws Exception {
        String token = tokenService.issueAccessToken(1L, "admin");
        mockMvc.perform(get("/api/users/999999").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(40401))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // T5 / AC5
    @Test
    void missingTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/permissions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }

    // T6 / AC6
    @Test
    void validTokenAggregatesPermissionsIntoAuthorities() throws Exception {
        String token = tokenService.issueAccessToken(1L, "admin");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityContextHolder.clearContext();
        try {
            new JwtAuthenticationFilter(tokenService, authenticatedUserQuery)
                    .doFilter(request, response, (req, res) -> {
                    });
            var authorities = SecurityContextHolder.getContext().getAuthentication().getAuthorities();
            assertThat(authorities)
                    .extracting(GrantedAuthority::getAuthority)
                    .contains("user:manage", "role:manage", "permission:manage", "pet:read");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private long count(String table) {
        Long n = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return n == null ? 0L : n;
    }

    private boolean hasUniqueColumn(DatabaseMetaData md, String table, String column) throws Exception {
        String actualTable = null;
        try (ResultSet rs = md.getTables(null, null, null, new String[]{"TABLE"})) {
            while (rs.next()) {
                if (table.equalsIgnoreCase(rs.getString("TABLE_NAME"))) {
                    actualTable = rs.getString("TABLE_NAME");
                    break;
                }
            }
        }
        if (actualTable == null) {
            return false;
        }
        try (ResultSet rs = md.getIndexInfo(null, null, actualTable, true, false)) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
