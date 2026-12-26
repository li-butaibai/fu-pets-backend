package com.fu.pets.identity;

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
        String payload = "{\"username\":\"zhangsan\",\"password\":\"abc12345\",\"nickname\":\"张三\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}";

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
    }

    // T2 / AC2
    @Test
    void registerWithTakenUsernameReturns409() throws Exception {
        String payload = "{\"username\":\"admin\",\"password\":\"abc12345\",\"nickname\":\"张三\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}";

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
        expectValidationError("{\"username\":\"u_pw1\",\"password\":\"1234567\",\"nickname\":\"n\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}");
        expectValidationError("{\"username\":\"u_pw2\",\"password\":\"abcdefgh\",\"nickname\":\"n\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}");
        expectValidationError("{\"username\":\"u_pw3\",\"password\":\"12345678\",\"nickname\":\"n\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}");
    }

    // T4 / AC3
    @Test
    void registerRejectsUnknownOrBlankRegionsAndBlankNickname() throws Exception {
        expectValidationError("{\"username\":\"u_r1\",\"password\":\"abc12345\",\"nickname\":\"n\","
                + "\"provinceCode\":\"999999\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}");
        expectValidationError("{\"username\":\"u_r2\",\"password\":\"abc12345\",\"nickname\":\"\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"440305\"}");
        expectValidationError("{\"username\":\"u_r3\",\"password\":\"abc12345\",\"nickname\":\"n\","
                + "\"provinceCode\":\"440000\",\"cityCode\":\"440300\",\"districtCode\":\"\"}");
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

    private void expectValidationError(String payload) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001))
                .andExpect(jsonPath("$.data").value(nullValue()));
    }

    private long count(String sql) {
        Long n = jdbcTemplate.queryForObject(sql, Long.class);
        return n == null ? 0L : n;
    }

    private <T> T query(String sql, Class<T> type) {
        return jdbcTemplate.queryForObject(sql, type);
    }
}
