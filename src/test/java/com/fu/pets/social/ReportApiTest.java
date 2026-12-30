package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the report endpoints via MockMvc + H2 test profile: a logged-in user
 * submits a report (PENDING), an admin resolves it as OFFLINE / BAN / IGNORE against the three
 * reportable target types, and the failure branches (illegal type 60001, non-admin 70001, missing
 * report 10003) are exercised from the HTTP boundary down to the observable DB state.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    /** Seeded admin account (id 1, role admin). */
    private static final long ADMIN_ID = 1L;
    private static final long REPORTER_ID = 8001L;
    private static final long OWNER_ID = 8002L;

    private String adminToken;
    private String reporterToken;
    private String ownerToken;

    @BeforeEach
    void setUp() {
        cleanup();
        insertUser(REPORTER_ID, "report-reporter");
        insertUser(OWNER_ID, "report-owner");
        adminToken = tokenService.issueAccessToken(ADMIN_ID, "admin");
        reporterToken = tokenService.issueAccessToken(REPORTER_ID, "report-reporter");
        ownerToken = tokenService.issueAccessToken(OWNER_ID, "report-owner");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM walk_checkin WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id = ?))", OWNER_ID);
        jdbcTemplate.update("DELETE FROM walk_signup WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id = ?))", OWNER_ID);
        jdbcTemplate.update("DELETE FROM walk_message WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id = ?))", OWNER_ID);
        jdbcTemplate.update("DELETE FROM walk_invitation WHERE initiator_pet_id IN "
                + "(SELECT id FROM pet WHERE owner_id = ?)", OWNER_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE post_id IN "
                + "(SELECT id FROM post WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id = ?))", OWNER_ID);
        jdbcTemplate.update("DELETE FROM post_like WHERE post_id IN "
                + "(SELECT id FROM post WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id = ?))", OWNER_ID);
        jdbcTemplate.update("DELETE FROM post WHERE author_pet_id IN "
                + "(SELECT id FROM pet WHERE owner_id = ?)", OWNER_ID);
        jdbcTemplate.update("DELETE FROM report WHERE reporter_id = ?", REPORTER_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?)", REPORTER_ID, OWNER_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?) OR target_account_id IN (?, ?)",
                REPORTER_ID, OWNER_ID, REPORTER_ID, OWNER_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", REPORTER_ID, OWNER_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", REPORTER_ID, OWNER_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", REPORTER_ID, OWNER_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", REPORTER_ID, OWNER_ID);
    }

    // T1 / AC1 — submitting a report generates a PENDING report
    @Test
    void submitReportCreatesPendingReport() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");

        mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(reportBody("PET", petId, "内容违规"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.targetType").value("PET"))
                .andExpect(jsonPath("$.data.targetId").value(petId))
                .andExpect(jsonPath("$.data.resolution").doesNotExist());
    }

    // T2 / AC2 — an illegal target type returns 60001
    @Test
    void invalidTargetTypeReturns60001() throws Exception {
        mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(reportBody("COMMENT", 1L, "x"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(60001));

        mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(reportBody(" ", 1L, "x"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(60001));
    }

    // T4 / AC3 — OFFLINE a pet: status becomes OFFLINE and the public detail returns 10003
    @Test
    void offlinePetHidesFromPublic() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long reportId = submitReport(reporterToken, "PET", petId, "违规");

        mockMvc.perform(resolve(reportId, "OFFLINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("OFFLINE"));

        assertThat(statusOf("pet", petId)).isEqualTo("OFFLINE");

        mockMvc.perform(get("/api/pets/" + petId).header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // T5 / AC3 — OFFLINE a post: status becomes OFFLINE and the public detail returns 10003
    @Test
    void offlinePostHidesFromPublic() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long postId = createPost(ownerToken, petId);
        Long reportId = submitReport(reporterToken, "POST", postId, "违规");

        mockMvc.perform(resolve(reportId, "OFFLINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("OFFLINE"));

        assertThat(statusOf("post", postId)).isEqualTo("OFFLINE");

        mockMvc.perform(get("/api/posts/" + postId).header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // T6 / AC3 — OFFLINE a walk: status becomes OFFLINE and list / detail hide it publicly
    @Test
    void offlineWalkHidesFromPublic() throws Exception {
        Long dogId = createPet(ownerToken, "DOG", "旺财");
        Long walkId = createWalk(ownerToken, dogId);
        Long reportId = submitReport(reporterToken, "WALK", walkId, "违规");

        mockMvc.perform(resolve(reportId, "OFFLINE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("OFFLINE"));

        assertThat(statusOf("walk_invitation", walkId)).isEqualTo("OFFLINE");

        mockMvc.perform(get("/api/walks").header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        mockMvc.perform(get("/api/walks/" + walkId).header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // T7 / AC4 — BAN disables the reported object's owner account
    @Test
    void banDisablesOwnerAccount() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long reportId = submitReport(reporterToken, "PET", petId, "违规");

        mockMvc.perform(resolve(reportId, "BAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("BAN"));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM user_account WHERE id = ?", String.class, OWNER_ID))
                .isEqualTo("DISABLED");
        assertThat(statusOf("pet", petId)).isEqualTo("NORMAL");
    }

    // T8 / AC5 — IGNORE marks the report resolved and leaves the target unchanged
    @Test
    void ignoreLeavesTargetUntouched() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long reportId = submitReport(reporterToken, "PET", petId, "违规");

        mockMvc.perform(resolve(reportId, "IGNORE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolution").value("IGNORE"));

        assertThat(statusOf("pet", petId)).isEqualTo("NORMAL");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM user_account WHERE id = ?", String.class, OWNER_ID))
                .isEqualTo("ENABLED");
    }

    // 已处理(RESOLVED)举报再 resolve（BAN）→ 10004 且无副作用（账号仍启用、宠物不下架）
    @Test
    void reResolveResolvedReportIsBadRequestWithoutSideEffects() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long reportId = submitReport(reporterToken, "PET", petId, "违规");

        mockMvc.perform(resolve(reportId, "IGNORE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        mockMvc.perform(resolve(reportId, "BAN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM user_account WHERE id = ?", String.class, OWNER_ID))
                .isEqualTo("ENABLED");
        assertThat(statusOf("pet", petId)).isEqualTo("NORMAL");
    }

    // T10 — a non-admin cannot resolve a report (70001)
    @Test
    void nonAdminResolveReturns70001() throws Exception {
        Long petId = createPet(ownerToken, "DOG", "旺财");
        Long reportId = submitReport(reporterToken, "PET", petId, "违规");

        mockMvc.perform(post("/api/admin/reports/" + reportId + "/resolve")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("resolution", "OFFLINE"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(70001));

        assertThat(statusOf("pet", petId)).isEqualTo("NORMAL");
    }

    // T11 — resolving a missing report returns 10003
    @Test
    void resolveMissingReportReturns10003() throws Exception {
        mockMvc.perform(post("/api/admin/reports/999999/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("resolution", "OFFLINE"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // --- helpers ---

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder resolve(
            Long reportId, String resolution) throws Exception {
        return post("/api/admin/reports/" + reportId + "/resolve")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("resolution", resolution)));
    }

    private String statusOf(String table, Long id) {
        return jdbcTemplate.queryForObject("SELECT status FROM " + table + " WHERE id = ?", String.class, id);
    }

    private Long submitReport(String token, String targetType, Long targetId, String reason) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(reportBody(targetType, targetId, reason))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Map<String, Object> reportBody(String targetType, Long targetId, String reason) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("targetType", targetType);
        body.put("targetId", targetId);
        body.put("reason", reason);
        return body;
    }

    private Long createPet(String token, String species, String nickname) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", species);
        fields.put("nickname", nickname);
        fields.put("avatarUrl", "/uploads/202612/a.png");
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long createPost(String token, Long petId) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("petId", petId);
        fields.put("text", "今天的遛狗日常");
        fields.put("photos", java.util.List.of("/uploads/202612/b.jpg"));
        fields.put("visibility", "PUBLIC");
        MvcResult result = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long createWalk(String token, Long dogPetId) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("petId", dogPetId);
        fields.put("dateTime", LocalDateTime.now().plusHours(2).truncatedTo(ChronoUnit.SECONDS).toString());
        fields.put("city", "北京");
        fields.put("district", "朝阳区");
        fields.put("location", "朝阳公园");
        fields.put("note", "一起遛");
        fields.put("maxPets", 5);
        MvcResult result = mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private void insertUser(Long id, String username) {
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, ?, 'x', ?, 'ENABLED')", id, username, username);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
