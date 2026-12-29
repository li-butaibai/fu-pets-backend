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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the admin read-only endpoints via MockMvc + H2 test profile: an admin
 * lists / searches / filters pets (with private fields and owner identity) and walks (initiator or
 * participant matching, region / initiator / time / status filters), a non-admin receives 70001,
 * and invalid species / status values answer 10004.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ADMIN_ID = 1L;
    private static final long OWNER1_ID = 9101L;
    private static final long OWNER2_ID = 9102L;

    private String adminToken;
    private String owner1Token;
    private String owner2Token;

    @BeforeEach
    void setUp() {
        cleanup();
        insertUser(OWNER1_ID, "admin-owner1", "13800000001", "110000", "110100", "110101");
        insertUser(OWNER2_ID, "admin-owner2", "13800000002", "440000", "440300", null);
        adminToken = tokenService.issueAccessToken(ADMIN_ID, "admin");
        owner1Token = tokenService.issueAccessToken(OWNER1_ID, "admin-owner1");
        owner2Token = tokenService.issueAccessToken(OWNER2_ID, "admin-owner2");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM walk_checkin WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?)))",
                OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM walk_signup WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?)))",
                OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM walk_message WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?)))",
                OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM walk_invitation WHERE initiator_pet_id IN "
                + "(SELECT id FROM pet WHERE owner_id IN (?, ?))", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE post_id IN "
                + "(SELECT id FROM post WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?)))",
                OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM post_like WHERE post_id IN "
                + "(SELECT id FROM post WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?)))",
                OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM post WHERE author_pet_id IN "
                + "(SELECT id FROM pet WHERE owner_id IN (?, ?))", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM report WHERE reporter_id IN (?, ?)", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?)", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?) OR target_account_id IN (?, ?)",
                OWNER1_ID, OWNER2_ID, OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", OWNER1_ID, OWNER2_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", OWNER1_ID, OWNER2_ID);
    }

    // T2 / AC1 — admin pet list carries private fields and owner identity
    @Test
    void adminPetsIncludePrivateFields() throws Exception {
        createPet(owner1Token, petFields("DOG", "旺财", "柯基", null,
                "已绝育", "12.5", "领养"));

        mockMvc.perform(get("/api/admin/pets").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].nickname").value("旺财"))
                .andExpect(jsonPath("$.data[0].neuterVaccine").value("已绝育"))
                .andExpect(jsonPath("$.data[0].adoption").value("领养"))
                .andExpect(jsonPath("$.data[0].ownerUsername").value("admin-owner1"))
                .andExpect(jsonPath("$.data[0].ownerPhone").value("13800000001"))
                .andExpect(jsonPath("$.data[0].status").value("NORMAL"))
                .andExpect(jsonPath("$.data[0].city").value("北京市 北京市 东城区"));
    }

    // T3 / AC1 — search pets by owner username or phone
    @Test
    void adminPetsFilterByOwnerKeyword() throws Exception {
        createPet(owner1Token, petFields("DOG", "旺财", "柯基", null, null, null, null));
        createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("ownerKeyword", "admin-owner1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].ownerUsername").value("admin-owner1"));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("ownerKeyword", "13800000002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].ownerUsername").value("admin-owner2"));
    }

    // T4 / AC1 — combine species / breed / region filters
    @Test
    void adminPetsFilterBySpeciesBreedRegion() throws Exception {
        createPet(owner1Token, petFields("DOG", "旺财", "柯基", null, null, null, null));
        createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));
        createPet(owner2Token, petFields("CAT", "咪咪", "英短", "深圳市", null, null, null));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("species", "DOG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("species", "CAT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].nickname").value("咪咪"));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("breed", "柯基"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].nickname").value("旺财"));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("region", "东城区"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].nickname").value("旺财"));

        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("region", "深圳"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    // T5 / AC1 — invalid species answers 10004
    @Test
    void adminPetsInvalidSpecies() throws Exception {
        mockMvc.perform(get("/api/admin/pets")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("species", "HORSE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    // T6 / AC3 — an OFFLINE pet stays visible to the admin
    @Test
    void adminPetsIncludeOffline() throws Exception {
        Long petId = createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));
        Long reportId = submitReport(owner1Token, "PET", petId, "违规");
        resolve(reportId, "OFFLINE");

        mockMvc.perform(get("/api/admin/pets").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].status").value("OFFLINE"));
    }

    // T7 / AC2 — admin walk list is full (all statuses, OFFLINE included)
    @Test
    void adminWalksListAll() throws Exception {
        Long owner1Dog = createPet(owner1Token, petFields("DOG", "旺财", "柯基", null, null, null, null));
        Long owner2Dog = createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));
        createWalk(owner1Token, owner1Dog, iso(LocalDateTime.now().plusHours(2)), "北京", "朝阳区");
        createWalk(owner2Token, owner2Dog, iso(LocalDateTime.now().plusHours(5)), "深圳", "南山区");

        mockMvc.perform(get("/api/admin/walks").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(2));

        cancel(owner1Token, walkIdOfInitiator(owner1Dog));

        mockMvc.perform(get("/api/admin/walks").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    // T8 / AC2 — keyword matches the initiator or a participant
    @Test
    void adminWalksKeywordMatchesInitiatorOrParticipant() throws Exception {
        Long owner1Dog = createPet(owner1Token, petFields("DOG", "旺财", "柯基", null, null, null, null));
        Long owner2Dog = createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));
        Long walkId = createWalk(owner1Token, owner1Dog, iso(LocalDateTime.now().plusHours(2)), "北京", "朝阳区");
        signup(owner2Token, walkId, owner2Dog);

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "admin-owner2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].initiatorOwnerId").value(OWNER1_ID));

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "admin-owner1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].initiatorOwnerId").value(OWNER1_ID));
    }

    // T9 / AC2 — initiator / region / time / status filters
    @Test
    void adminWalksFilterByInitiatorRegionTimeStatus() throws Exception {
        Long owner1Dog = createPet(owner1Token, petFields("DOG", "旺财", "柯基", null, null, null, null));
        Long owner2Dog = createPet(owner2Token, petFields("DOG", "豆豆", "金毛", "深圳市", null, null, null));
        LocalDateTime owner1Time = LocalDateTime.now().plusHours(2);
        createWalk(owner1Token, owner1Dog, iso(owner1Time), "北京", "朝阳区");
        createWalk(owner2Token, owner2Dog, iso(LocalDateTime.now().plusHours(5)), "深圳", "南山区");

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("initiator", "admin-owner2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].initiatorOwnerId").value(OWNER2_ID));

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("region", "深圳"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].city").value("深圳"));

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "RECRUITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("from", iso(LocalDateTime.now().plusHours(1)))
                        .param("to", iso(LocalDateTime.now().plusHours(3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].initiatorOwnerId").value(OWNER1_ID));
    }

    // T10 / AC2 — invalid walk status answers 10004
    @Test
    void adminWalksInvalidStatus() throws Exception {
        mockMvc.perform(get("/api/admin/walks")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "DONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    // T11 / AC4 — non-admin receives 70001 on both admin endpoints
    @Test
    void nonAdminReturns70001() throws Exception {
        mockMvc.perform(get("/api/admin/pets").header("Authorization", "Bearer " + owner1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(70001));

        mockMvc.perform(get("/api/admin/walks").header("Authorization", "Bearer " + owner1Token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(70001));
    }

    // --- helpers ---

    private Long walkIdOfInitiator(Long petId) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM walk_invitation WHERE initiator_pet_id = ?", Long.class, petId);
    }

    private void cancel(String token, Long walkId) throws Exception {
        mockMvc.perform(post("/api/walks/" + walkId + "/cancel").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void signup(String token, Long walkId, Long petId) throws Exception {
        mockMvc.perform(post("/api/walks/" + walkId + "/signups")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void resolve(Long reportId, String resolution) throws Exception {
        mockMvc.perform(post("/api/admin/reports/" + reportId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("resolution", resolution))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private Long submitReport(String token, String targetType, Long targetId, String reason) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/reports")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetType", targetType, "targetId", targetId, "reason", reason))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long createPet(String token, Map<String, Object> fields) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Map<String, Object> petFields(String species, String nickname, String breed, String city,
                                          String neuterVaccine, String weight, String adoption) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", species);
        fields.put("nickname", nickname);
        fields.put("avatarUrl", "/uploads/202612/a.png");
        fields.put("breed", breed);
        if (city != null) {
            fields.put("city", city);
        }
        if (neuterVaccine != null) {
            fields.put("neuterVaccine", neuterVaccine);
        }
        if (weight != null) {
            fields.put("weight", new java.math.BigDecimal(weight));
        }
        if (adoption != null) {
            fields.put("adoption", adoption);
        }
        return fields;
    }

    private Long createWalk(String token, Long petId, String dateTimeIso, String city, String district)
            throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("petId", petId);
        fields.put("dateTime", dateTimeIso);
        fields.put("city", city);
        fields.put("district", district);
        fields.put("location", "公园");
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

    private String iso(LocalDateTime dateTime) {
        return dateTime.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private void insertUser(Long id, String username, String phone, String provinceCode, String cityCode,
                            String districtCode) {
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status, phone, "
                        + "province_code, city_code, district_code) VALUES (?, ?, 'x', ?, 'ENABLED', ?, ?, ?, ?)",
                id, username, username, phone, provinceCode, cityCode, districtCode);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
