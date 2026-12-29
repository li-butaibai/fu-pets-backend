package com.fu.pets.social.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegisterApiTest {

    private static final String REGION_GUANGDONG = "440000";
    private static final String REGION_SHENZHEN = "440300";
    private static final String REGION_NANSHAN = "440305";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // T1 / AC1
    @Test
    void registerCreatesEnabledUserBoundToPresetUserRole() throws Exception {
        String payload = registerJson("zhangsan", "abc12345", "张三",
                "http://a/zhangsan.png", phone("zhangsan"), email("zhangsan"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(nullValue()));

        assertThat(count("SELECT COUNT(*) FROM user_account WHERE username = 'zhangsan'")).isEqualTo(1L);
        String status = query("SELECT status FROM user_account WHERE username = 'zhangsan'", String.class);
        assertThat(status).isEqualTo("ENABLED");

        String roleCode = query("SELECT r.code FROM role r "
                + "JOIN user_role ur ON ur.role_id = r.id "
                + "JOIN user_account u ON u.id = ur.user_id WHERE u.username = 'zhangsan'", String.class);
        assertThat(roleCode).isEqualTo("user");

        String hash = query("SELECT password_hash FROM user_account WHERE username = 'zhangsan'", String.class);
        assertThat(passwordEncoder.matches("abc12345", hash)).isTrue();

        assertThat(query("SELECT avatar FROM user_account WHERE username = 'zhangsan'", String.class))
                .isEqualTo("http://a/zhangsan.png");
        assertThat(query("SELECT phone FROM user_account WHERE username = 'zhangsan'", String.class))
                .isEqualTo(phone("zhangsan"));
        assertThat(query("SELECT email FROM user_account WHERE username = 'zhangsan'", String.class))
                .isEqualTo(email("zhangsan"));
    }

    // T2 / AC2
    @Test
    void registerWithTakenUsernameReturns409() throws Exception {
        String payload = registerJson("admin", "abc12345", "张三",
                "http://a/x.png", phone("admin"), email("admin"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901))
                .andExpect(jsonPath("$.message").value("用户名已被占用"))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    // T3 / AC3
    @Test
    void registerRejectsInvalidPasswordFormat() throws Exception {
        expectValidationError(registerJson("u_pw1", "1234567", "n",
                "http://a/1.png", phone("u_pw1"), email("u_pw1")));
        expectValidationError(registerJson("u_pw2", "abcdefgh", "n",
                "http://a/2.png", phone("u_pw2"), email("u_pw2")));
        expectValidationError(registerJson("u_pw3", "12345678", "n",
                "http://a/3.png", phone("u_pw3"), email("u_pw3")));
    }

    // T4 / AC3
    @Test
    void registerRejectsUnknownOrBlankRegionsAndBlankNickname() throws Exception {
        expectValidationError(registerJson("u_r1", "abc12345", "n",
                "http://a/4.png", phone("u_r1"), email("u_r1"), "999999", "440300", "440305"));
        expectValidationError(registerJson("u_r2", "abc12345", "",
                "http://a/5.png", phone("u_r2"), email("u_r2")));
        expectValidationError(registerJson("u_r3", "abc12345", "n",
                "http://a/6.png", phone("u_r3"), email("u_r3"), "440000", "440300", ""));
    }

    // T5 / AC4
    @Test
    void regionsCascadeReturnsProvincesCitiesAndDistricts() throws Exception {
        mockMvc.perform(get("/api/regions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data", hasSize(34)))
                .andExpect(jsonPath("$.data[0].code").isNotEmpty())
                .andExpect(jsonPath("$.data[0].name").isNotEmpty());

        mockMvc.perform(get("/api/regions").param("parentCode", REGION_GUANGDONG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].code", hasItem(REGION_SHENZHEN)));

        mockMvc.perform(get("/api/regions").param("parentCode", REGION_SHENZHEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[*].code", hasItem(REGION_NANSHAN)));
    }

    // T5 (edge) / AC4
    @Test
    void regionsWithUnknownParentCodeReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/regions").param("parentCode", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    // Story 07 / AC3
    @Test
    void registerRequiresAvatarPhoneAndValidFormats() throws Exception {
        expectValidationError(registerJson("u_miss_avatar", "abc12345", "n", "", phone("u_miss_avatar"), email("u_miss_avatar")));
        expectValidationError(registerJson("u_miss_phone", "abc12345", "n", "http://a/x.png", "", email("u_miss_phone")));
        expectValidationError(registerJson("u_bad_email", "abc12345", "n", "http://a/x.png", phone("u_bad_email"), "not-an-email"));
        expectValidationError(registerJson("u_bad_phone", "abc12345", "n", "http://a/x.png", "12345", email("u_bad_phone")));
    }

    // Story 07 / 修正：邮箱可选
    @Test
    void registerEmailIsOptionalAndStoredAsNull() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg_noemail", "abc12345", "无邮箱",
                                "http://a/no.png", phone("reg_noemail"), "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        assertThat(query("SELECT email FROM user_account WHERE username = 'reg_noemail'", String.class))
                .isNull();
    }

    // Story 07 / AC4
    @Test
    void registerRejectsTakenEmailOrPhone() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg_owner", "abc12345", "拥有者",
                                "http://a/o.png", phone("reg_owner"), email("reg_owner"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg_dup_email", "abc12345", "重复邮箱",
                                "http://a/e.png", phone("reg_dup_email"), email("reg_owner"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40909))
                .andExpect(jsonPath("$.message").value("邮箱已被占用"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("reg_dup_phone", "abc12345", "重复手机",
                                "http://a/p.png", phone("reg_owner"), email("reg_dup_phone"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40910))
                .andExpect(jsonPath("$.message").value("手机号已被占用"));
    }

    private void expectValidationError(String payload) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    private String registerJson(String username, String password, String nickname,
                                String avatar, String phone, String email) {
        return registerJson(username, password, nickname, avatar, phone, email,
                REGION_GUANGDONG, REGION_SHENZHEN, REGION_NANSHAN);
    }

    private String registerJson(String username, String password, String nickname,
                                String avatar, String phone, String email,
                                String province, String city, String district) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\",\"nickname\":\""
                + nickname + "\",\"avatar\":\"" + avatar + "\",\"phone\":\"" + phone + "\",\"email\":\""
                + email + "\",\"provinceCode\":\"" + province + "\",\"cityCode\":\"" + city
                + "\",\"districtCode\":\"" + district + "\"}";
    }

    private static String email(String username) {
        return username + "@example.com";
    }

    private static String phone(String username) {
        return "13" + String.format("%09d", Math.floorMod(username.hashCode(), 1_000_000_000));
    }

    private long count(String sql) {
        Long n = jdbcTemplate.queryForObject(sql, Long.class);
        return n == null ? 0L : n;
    }

    private <T> T query(String sql, Class<T> type) {
        return jdbcTemplate.queryForObject(sql, type);
    }
}
