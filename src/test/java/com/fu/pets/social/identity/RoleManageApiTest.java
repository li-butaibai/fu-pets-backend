package com.fu.pets.social.identity;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RoleManageApiTest {

    private static final long TEST_USER_ID = 3000L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // The H2 test DB is shared across test classes in the same JVM, so leave it in the seed state
    // to keep the count assertions in IdentityFoundationTest order-independent.
    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM user_role WHERE role_id IN "
                + "(SELECT id FROM role WHERE code IN ('operator', 'moderator', 'temprole', 'ac6role'))");
        jdbcTemplate.update("DELETE FROM role_permission WHERE role_id IN "
                + "(SELECT id FROM role WHERE code IN ('operator', 'moderator', 'temprole', 'ac6role'))");
        jdbcTemplate.update("DELETE FROM role WHERE code IN ('operator', 'moderator', 'temprole', 'ac6role')");
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id = ?", TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id = ?", TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id = ?", TEST_USER_ID);
    }

    // T1 / AC1
    @Test
    void listReturnsRolesWithPermissionIds() throws Exception {
        String token = adminToken();
        MvcResult result = mockMvc.perform(get("/api/roles").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].code", hasItems("admin", "user")))
                .andExpect(jsonPath("$.data[?(@.code == 'admin')].system").value(hasItems(true)))
                .andReturn();

        List<Map<String, Object>> roles = JsonPath.read(body(result), "$.data");
        Map<String, Object> admin = roles.stream()
                .filter(role -> "admin".equals(role.get("code")))
                .findFirst()
                .orElseThrow();
        List<Integer> adminPermissionIds = (List<Integer>) admin.get("permissionIds");
        // admin holds the 5 identity permission points plus the 5 social ones seeded by V5
        assertThat(adminPermissionIds).hasSize(10).contains(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
    }

    // T2 / AC2
    @Test
    void createValidatesUniquenessAndCodeFormat() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/api/roles").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"operator\",\"name\":\"运营\",\"permissionIds\":[4]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.code").value("operator"))
                .andExpect(jsonPath("$.data.name").value("运营"))
                .andExpect(jsonPath("$.data.system").value(false))
                .andExpect(jsonPath("$.data.permissionIds", hasItems(4)));

        // duplicate code -> 40902
        mockMvc.perform(post("/api/roles").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"operator\",\"name\":\"重复\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40902));

        // uppercase / non-lowercase code -> 40001
        mockMvc.perform(post("/api/roles").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"Operator\",\"name\":\"大写\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // T3 / AC3
    @Test
    void updateChangesNameAndPermissionsButCodeIsImmutable() throws Exception {
        String token = adminToken();
        long id = createRole(token, "moderator", "版主", List.of(4L));

        mockMvc.perform(put("/api/roles/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"版主改名\",\"permissionIds\":[5]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("版主改名"))
                .andExpect(jsonPath("$.data.permissionIds", hasItems(5)));

        // a code field smuggled into the body is ignored; code stays unchanged
        mockMvc.perform(put("/api/roles/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"版主再改名\",\"permissionIds\":[5],\"code\":\"hacked\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.code").value("moderator"));

        String stored = jdbcTemplate.queryForObject(
                "SELECT code FROM role WHERE id = ?", String.class, id);
        assertThat(stored).isEqualTo("moderator");
    }

    // T4 / AC4
    @Test
    void presetRolesCannotBeRenamedOrDeleted() throws Exception {
        String token = adminToken();
        Long adminRoleId = jdbcTemplate.queryForObject(
                "SELECT id FROM role WHERE code = 'admin'", Long.class);

        mockMvc.perform(put("/api/roles/" + adminRoleId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"改名\",\"permissionIds\":[1,2,3,4,5]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40907))
                .andExpect(jsonPath("$.message").value("预置角色不可删除 / 改名"));

        mockMvc.perform(delete("/api/roles/" + adminRoleId).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40907));
    }

    // T5 / AC5
    @Test
    void deleteRejectsWhenRoleIsUsedByUser() throws Exception {
        String token = adminToken();
        long id = createRole(token, "temprole", "临时角色", List.of(4L));
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", 1L, id);

        mockMvc.perform(delete("/api/roles/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40904))
                .andExpect(jsonPath("$.message").value("该角色仍被用户使用，禁止删除"));
    }

    // T6 / AC2+AC5
    @Test
    void deleteRemovesUnusedRole() throws Exception {
        String token = adminToken();
        long id = createRole(token, "temprole", "临时角色", List.of(4L));

        mockMvc.perform(delete("/api/roles/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        Long remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM role WHERE id = ?", Long.class, id);
        assertThat(remaining).isZero();
    }

    // T7 / security constraint
    @Test
    void roleEndpointsRequireRoleManageAuthority() throws Exception {
        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));

        jdbcTemplate.update(
                "INSERT INTO user_account (id, username, password_hash, nickname, status) VALUES (?, ?, ?, ?, 'ENABLED')",
                TEST_USER_ID, "role_plain_user", passwordEncoder.encode("abc12345"), "普通用户");
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, 2)", TEST_USER_ID);
        String userToken = loginToken("role_plain_user", "abc12345");

        mockMvc.perform(get("/api/roles").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301));
    }

    // T8 / AC6
    @Test
    void permissionChangeTakesEffectOnNextRequest() throws Exception {
        String token = adminToken();
        Long roleManageId = jdbcTemplate.queryForObject(
                "SELECT id FROM permission WHERE code = 'role:manage'", Long.class);
        long id = createRole(token, "ac6role", "AC6角色", List.of(roleManageId));

        jdbcTemplate.update(
                "INSERT INTO user_account (id, username, password_hash, nickname, status) VALUES (?, ?, ?, ?, 'ENABLED')",
                TEST_USER_ID, "ac6_user", passwordEncoder.encode("abc12345"), "AC6用户");
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, ?)", TEST_USER_ID, id);
        String userToken = loginToken("ac6_user", "abc12345");

        // The role still holds role:manage, so the first request is allowed.
        mockMvc.perform(get("/api/roles").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // Remove the permission from the role.
        mockMvc.perform(put("/api/roles/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"AC6角色\",\"permissionIds\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // The next request re-aggregates permissions and is now forbidden.
        mockMvc.perform(get("/api/roles").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301));
    }

    private String adminToken() throws Exception {
        return loginToken("admin", "123456");
    }

    private String loginToken(String username, String password) throws Exception {
        return JsonPath.read(body(login(username, password)), "$.data.accessToken");
    }

    private MvcResult login(String username, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
    }

    private long createRole(String token, String code, String name, List<Long> permissionIds) throws Exception {
        String ids = permissionIds.stream().map(String::valueOf)
                .reduce((a, b) -> a + "," + b).orElse("");
        mockMvc.perform(post("/api/roles").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"" + name + "\",\"permissionIds\":[" + ids + "]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        Long id = jdbcTemplate.queryForObject("SELECT id FROM role WHERE code = ?", Long.class, code);
        return id == null ? -1L : id;
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
