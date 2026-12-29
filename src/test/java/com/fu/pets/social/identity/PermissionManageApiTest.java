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
class PermissionManageApiTest {

    private static final long TEST_USER_ID = 2000L;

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
        jdbcTemplate.update("DELETE FROM role_permission WHERE permission_id IN "
                + "(SELECT id FROM permission WHERE code IN ('pet:play', 'pet:edit', 'pet:like'))");
        jdbcTemplate.update("DELETE FROM permission WHERE code IN ('pet:play', 'pet:edit', 'pet:like')");
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id = ?", TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id = ?", TEST_USER_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id = ?", TEST_USER_ID);
    }

    // T1 / AC1
    @Test
    void listReturnsAllPermissionPoints() throws Exception {
        String token = adminToken();
        mockMvc.perform(get("/api/permissions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].code",
                        hasItems("user:manage", "role:manage", "permission:manage", "item:read", "pet:read")));
    }

    // T2 / AC2
    @Test
    void createValidatesUniquenessAndCodeFormat() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/api/permissions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"pet:play\",\"name\":\"宠物互动\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.code").value("pet:play"))
                .andExpect(jsonPath("$.data.name").value("宠物互动"));

        // duplicate code -> 40903
        mockMvc.perform(post("/api/permissions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"pet:play\",\"name\":\"重复\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40903));

        // missing colon -> 40001
        mockMvc.perform(post("/api/permissions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"item\",\"name\":\"无冒号\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        // uppercase -> 40001
        mockMvc.perform(post("/api/permissions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ITEM:read\",\"name\":\"大写\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // T3 / AC3
    @Test
    void updateChangesNameButCodeIsImmutable() throws Exception {
        String token = adminToken();
        long id = createPermission(token, "pet:edit", "宠物编辑");

        mockMvc.perform(put("/api/permissions/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"宠物编辑改名\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("宠物编辑改名"))
                .andExpect(jsonPath("$.data.code").value("pet:edit"));

        // a code field smuggled into the body is ignored; code stays unchanged
        mockMvc.perform(put("/api/permissions/" + id).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"宠物编辑改名2\",\"code\":\"hacked:read\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.name").value("宠物编辑改名2"))
                .andExpect(jsonPath("$.data.code").value("pet:edit"));

        String stored = jdbcTemplate.queryForObject(
                "SELECT code FROM permission WHERE id = ?", String.class, id);
        assertThat(stored).isEqualTo("pet:edit");
    }

    // T4 / AC4
    @Test
    void deleteRejectsWhenReferencedByRole() throws Exception {
        String token = adminToken();
        Long itemReadId = jdbcTemplate.queryForObject(
                "SELECT id FROM permission WHERE code = 'item:read'", Long.class);

        mockMvc.perform(delete("/api/permissions/" + itemReadId).header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40905))
                .andExpect(jsonPath("$.message").value("该权限点仍被角色引用，禁止删除"));
    }

    // T5 / AC4
    @Test
    void deleteRemovesUnreferencedPermission() throws Exception {
        String token = adminToken();
        long id = createPermission(token, "pet:like", "宠物点赞");

        mockMvc.perform(delete("/api/permissions/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        Long remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM permission WHERE id = ?", Long.class, id);
        assertThat(remaining).isZero();
    }

    // T6 / AC5 security constraint
    @Test
    void permissionEndpointsRequirePermissionManageAuthority() throws Exception {
        mockMvc.perform(get("/api/permissions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));

        jdbcTemplate.update(
                "INSERT INTO user_account (id, username, password_hash, nickname, status) VALUES (?, ?, ?, ?, 'ENABLED')",
                TEST_USER_ID, "perm_user", passwordEncoder.encode("abc12345"), "普通用户");
        jdbcTemplate.update("INSERT INTO user_role (user_id, role_id) VALUES (?, 2)", TEST_USER_ID);
        String userToken = loginToken("perm_user", "abc12345");

        mockMvc.perform(get("/api/permissions").header("Authorization", "Bearer " + userToken))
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

    private long createPermission(String token, String code, String name) throws Exception {
        mockMvc.perform(post("/api/permissions").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"" + code + "\",\"name\":\"" + name + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        Long id = jdbcTemplate.queryForObject("SELECT id FROM permission WHERE code = ?", Long.class, code);
        return id == null ? -1L : id;
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
