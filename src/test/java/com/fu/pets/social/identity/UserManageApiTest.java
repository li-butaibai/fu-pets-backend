package com.fu.pets.social.identity;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserManageApiTest {

    private static final String P_GUANGDONG = "440000";
    private static final String C_SHENZHEN = "440300";
    private static final String D_NANSHAN = "440305";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // T1 / AC1
    @Test
    void listUsersReturnsPagedListAndKeywordFilters() throws Exception {
        String token = adminToken();
        createUser(token, "um_alice", "爱丽丝");

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token)
                        .param("page", "1").param("size", "10").param("keyword", "爱丽丝"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.list", hasSize(1)))
                .andExpect(jsonPath("$.data.list[0].username").value("um_alice"))
                .andExpect(jsonPath("$.data.list[0].nickname").value("爱丽丝"))
                .andExpect(jsonPath("$.data.list[0].status").value("ENABLED"))
                .andExpect(jsonPath("$.data.list[0].provinceName").value("广东省"))
                .andExpect(jsonPath("$.data.list[0].cityName").value("深圳市"))
                .andExpect(jsonPath("$.data.list[0].roles[0].code").value("user"));

        // keyword matches region name and role name
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token)
                        .param("page", "1").param("size", "10").param("keyword", "广东省"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[*].username", hasItem("um_alice")));

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + token)
                        .param("page", "1").param("size", "10").param("keyword", "普通用户"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[*].username", hasItem("um_alice")));
    }

    // T2 / AC2
    @Test
    void createUserBindsRolesAndValidatesConflicts() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_bob\",\"password\":\"abc12345\",\"nickname\":\"鲍勃\","
                                + "\"avatar\":\"http://a/um_bob.png\",\"phone\":\"" + phone("um_bob")
                                + "\",\"email\":\"" + email("um_bob") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.username").value("um_bob"))
                .andExpect(jsonPath("$.data.roles[0].code").value("user"));

        String roleCode = jdbcTemplate.queryForObject(
                "SELECT r.code FROM role r JOIN user_role ur ON ur.role_id = r.id "
                        + "JOIN user_account u ON u.id = ur.user_id WHERE u.username = 'um_bob'",
                String.class);
        org.assertj.core.api.Assertions.assertThat(roleCode).isEqualTo("user");

        // taken username -> 40901
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"abc12345\",\"nickname\":\"n\","
                                + "\"avatar\":\"http://a/admin.png\",\"phone\":\"" + phone("admin")
                                + "\",\"email\":\"" + email("admin") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901));

        // unknown role -> 40001
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_bob2\",\"password\":\"abc12345\",\"nickname\":\"n\","
                                + "\"avatar\":\"http://a/um_bob2.png\",\"phone\":\"" + phone("um_bob2")
                                + "\",\"email\":\"" + email("um_bob2") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[99999]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // T3 / AC3
    @Test
    void updateEditableFieldsButRejectsUsernameChange() throws Exception {
        String token = adminToken();
        createUser(token, "um_carol", "卡罗尔");

        String changedNamePayload = "{\"username\":\"renamed\",\"nickname\":\"卡罗尔改\","
                + "\"avatar\":\"http://a/carol.png\",\"phone\":\"" + phone("um_carol")
                + "\",\"email\":\"" + email("um_carol") + "\","
                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}";
        mockMvc.perform(put("/api/users/" + userId("um_carol")).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(changedNamePayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40908))
                .andExpect(jsonPath("$.message").value("用户名创建后不可修改"));

        String sameNamePayload = "{\"username\":\"um_carol\",\"nickname\":\"卡罗尔改\","
                + "\"avatar\":\"http://a/b.png\",\"phone\":\"13900000099\",\"email\":\"carol@example.com\","
                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}";
        mockMvc.perform(put("/api/users/" + userId("um_carol")).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(sameNamePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nickname").value("卡罗尔改"))
                .andExpect(jsonPath("$.data.avatar").value("http://a/b.png"))
                .andExpect(jsonPath("$.data.phone").value("13900000099"))
                .andExpect(jsonPath("$.data.email").value("carol@example.com"));
    }

    // T4 / AC4
    @Test
    void disableRevokesRefreshTokensAndKicksOut() throws Exception {
        String token = adminToken();
        createUser(token, "um_dave", "大卫");

        MvcResult login = login("um_dave", "abc12345");
        String accessToken = JsonPath.read(body(login), "$.data.accessToken");
        String refreshToken = JsonPath.read(body(login), "$.data.refreshToken");

        mockMvc.perform(post("/api/users/" + userId("um_dave") + "/disable")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        // next request with the user's access token -> 401
        mockMvc.perform(get("/api/auth/profile").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));

        // refresh revoked -> 401
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40102));

        Long active = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refresh_token WHERE user_id = " + userId("um_dave")
                        + " AND revoked_at IS NULL", Long.class);
        org.assertj.core.api.Assertions.assertThat(active).isZero();
    }

    // T5 / AC5
    @Test
    void enableRestoresLogin() throws Exception {
        String token = adminToken();
        createUser(token, "um_erin", "艾琳");

        mockMvc.perform(post("/api/users/" + userId("um_erin") + "/disable")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/users/" + userId("um_erin") + "/enable")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        login("um_erin", "abc12345");
    }

    // T6 / AC6
    @Test
    void resetPasswordChangesCredential() throws Exception {
        String token = adminToken();
        createUser(token, "um_frank", "弗兰克");

        mockMvc.perform(post("/api/users/" + userId("um_frank") + "/reset-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"xyz98765\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_frank\",\"password\":\"abc12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40002));

        login("um_frank", "xyz98765");
    }

    // T7 / AC7
    @Test
    void softDeleteIsTerminalAndKeepsData() throws Exception {
        String token = adminToken();
        createUser(token, "um_gina", "吉娜");

        mockMvc.perform(delete("/api/users/" + userId("um_gina"))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM user_account WHERE username = 'um_gina'", String.class);
        org.assertj.core.api.Assertions.assertThat(status).isEqualTo("SOFT_DELETED");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_gina\",\"password\":\"abc12345\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40003));

        // cannot be enabled again
        mockMvc.perform(post("/api/users/" + userId("um_gina") + "/enable")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        // username still occupies
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_gina\",\"password\":\"abc12345\",\"nickname\":\"吉娜\","
                                + "\"avatar\":\"http://a/um_gina.png\",\"phone\":\"" + phone("um_gina")
                                + "\",\"email\":\"" + email("um_gina") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901));
    }

    // T8 / AC8
    @Test
    void builtInAdminIsProtected() throws Exception {
        String token = adminToken();

        mockMvc.perform(post("/api/users/1/disable").header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40906));

        mockMvc.perform(delete("/api/users/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40906));

        // demote: remove the admin role
        mockMvc.perform(put("/api/users/1").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"管理员\",\"avatar\":\"http://a/admin.png\","
                                + "\"phone\":\"" + phone("admin") + "\",\"email\":\"" + email("admin") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG
                                + "\",\"cityCode\":\"" + C_SHENZHEN + "\",\"districtCode\":\"" + D_NANSHAN
                                + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40906));
    }

    // T9 / role catalog (read-only dependency for the user form)
    @Test
    void roleCatalogIsReadable() throws Exception {
        String token = adminToken();
        mockMvc.perform(get("/api/roles").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].code", hasItem("admin")))
                .andExpect(jsonPath("$.data[*].code", hasItem("user")));
    }

    // T10 / security constraint
    @Test
    void userEndpointsRequireUserManageAuthority() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));

        String token = adminToken();
        createUser(token, "um_hank", "汉克");
        String userToken = loginToken("um_hank", "abc12345");

        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40301));
    }

    // Story 07 / AC6
    @Test
    void createValidatesAvatarEmailPhoneFormatAndUniqueness() throws Exception {
        String token = adminToken();
        createUser(token, "um_ivan", "伊万");

        // missing avatar -> 40001
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_noavatar\",\"password\":\"abc12345\",\"nickname\":\"n\","
                                + "\"phone\":\"" + phone("um_noavatar") + "\",\"email\":\"" + email("um_noavatar") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        // taken email -> 40909
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_dupemail\",\"password\":\"abc12345\",\"nickname\":\"n\","
                                + "\"avatar\":\"http://a/x.png\",\"phone\":\"" + phone("um_dupemail")
                                + "\",\"email\":\"" + email("um_ivan") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40909));

        // taken phone -> 40910
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"um_dupphone\",\"password\":\"abc12345\",\"nickname\":\"n\","
                                + "\"avatar\":\"http://a/x.png\",\"phone\":\"" + phone("um_ivan")
                                + "\",\"email\":\"" + email("um_dupphone") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40910));
    }

    // Story 07 / AC6
    @Test
    void updateRejectsEmailTakenByAnotherUser() throws Exception {
        String token = adminToken();
        createUser(token, "um_jack", "杰克");
        createUser(token, "um_kate", "凯特");

        mockMvc.perform(put("/api/users/" + userId("um_jack")).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"杰克\",\"avatar\":\"http://a/j.png\","
                                + "\"phone\":\"" + phone("um_jack") + "\",\"email\":\"" + email("um_kate") + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG + "\",\"cityCode\":\"" + C_SHENZHEN
                                + "\",\"districtCode\":\"" + D_NANSHAN + "\",\"roleIds\":[2]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40909));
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

    private long createUser(String token, String username, String nickname) throws Exception {
        mockMvc.perform(post("/api/users").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"abc12345\","
                                + "\"nickname\":\"" + nickname + "\",\"avatar\":\"http://a/" + username + ".png\","
                                + "\"phone\":\"" + phone(username) + "\",\"email\":\"" + email(username) + "\","
                                + "\"provinceCode\":\"" + P_GUANGDONG
                                + "\",\"cityCode\":\"" + C_SHENZHEN + "\",\"districtCode\":\"" + D_NANSHAN
                                + "\",\"roleIds\":[2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        return userId(username);
    }

    private long userId(String username) {
        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM user_account WHERE username = ?", Long.class, username);
        return id == null ? -1L : id;
    }

    private static String email(String username) {
        return username + "@example.com";
    }

    private static String phone(String username) {
        return "13" + String.format("%09d", Math.floorMod(username.hashCode(), 1_000_000_000));
    }

    private String body(MvcResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
