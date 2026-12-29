package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import tools.jackson.databind.ObjectMapper;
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

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the pet profile endpoints via MockMvc + H2 test profile: an authenticated
 * owner creates / views / edits / deletes / switches pets, the failure branches answer the stable
 * codes 20001~20007, and non-owners see only public fields.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PetApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 2000L;
    private static final long BOB_ID = 2001L;

    private String aliceToken;
    private String bobToken;

    // The H2 test DB is shared across test classes in the same JVM, so this suite only touches its
    // own fixed ids and cleans up after itself to leave the seed state intact (same as the identity
    // API tests).
    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status, "
                + "province_code, city_code, district_code) VALUES (?, 'alice', 'x', 'Alice', 'ENABLED', "
                + "'110000', '110100', '110101')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'bob', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "alice");
        bobToken = tokenService.issueAccessToken(BOB_ID, "bob");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", ALICE_ID, BOB_ID);
    }

    // T5 / AC1
    @Test
    void createPetSucceedsAndResolvesInheritedCity() throws Exception {
        Map<String, Object> fields = baseFields();
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nickname").value("旺财"))
                .andExpect(jsonPath("$.data.species").value("DOG"))
                .andExpect(jsonPath("$.data.birthday").value("2023-06-15"))
                .andExpect(jsonPath("$.data.city").value("北京市 北京市 东城区"))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(JsonPath.<Number>read(body, "$.data.id").longValue()).isPositive();

        // 城市可覆盖
        fields.put("city", "上海市");
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.city").value("上海市"));
    }

    // T5 / AC1 — 生日可选：未填为未知（null）
    @Test
    void createPetAllowsUnknownBirthday() throws Exception {
        Map<String, Object> noBirthday = baseFields();
        noBirthday.remove("birthday");
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(noBirthday)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.birthday").isEmpty());
    }

    // T6 / AC2
    @Test
    void createPetRejectsMissingRequiredFields() throws Exception {
        Map<String, Object> noSpecies = baseFields();
        noSpecies.remove("species");
        Map<String, Object> noNickname = baseFields();
        noNickname.remove("nickname");
        Map<String, Object> noAvatar = baseFields();
        noAvatar.remove("avatarUrl");

        for (Map<String, Object> fields : List.of(noSpecies, noNickname, noAvatar)) {
            mockMvc.perform(post("/api/pets")
                            .header("Authorization", "Bearer " + aliceToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(fields)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(20001));
        }
    }

    // T7 / AC3
    @Test
    void createPetRejectsInvalidFieldValues() throws Exception {
        Map<String, Object> longNickname = baseFields();
        longNickname.put("nickname", "旺".repeat(21));
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(longNickname)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20004));

        Map<String, Object> longIntro = baseFields();
        longIntro.put("intro", "介".repeat(201));
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(longIntro)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20005));

        Map<String, Object> bigAlbum = baseFields();
        List<String> album = new ArrayList<>();
        for (int i = 0; i < 31; i++) {
            album.add("/uploads/202612/photo" + i + ".png");
        }
        bigAlbum.put("album", album);
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(bigAlbum)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20006));

        Map<String, Object> badAvatar = baseFields();
        badAvatar.put("avatarUrl", "/uploads/202612/a.gif");
        mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(badAvatar)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20002));
    }

    // T8 / AC4
    @Test
    void ownerSeesPrivateFieldsNonOwnerSeesPublicOnly() throws Exception {
        Map<String, Object> fields = baseFields();
        fields.put("weight", 12.5);
        fields.put("neuterVaccine", "已绝育");
        fields.put("adoption", "从救助站领养");
        Long petId = createPet(aliceToken, fields);

        mockMvc.perform(get("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.weight").value(12.5))
                .andExpect(jsonPath("$.data.neuterVaccine").value("已绝育"))
                .andExpect(jsonPath("$.data.adoption").value("从救助站领养"));

        mockMvc.perform(get("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.nickname").value("旺财"))
                .andExpect(jsonPath("$.data.weight").isEmpty())
                .andExpect(jsonPath("$.data.neuterVaccine").isEmpty())
                .andExpect(jsonPath("$.data.adoption").isEmpty());
    }

    // T8 / AC4
    @Test
    void ownerEditsPetAndNonOwnerCannot() throws Exception {
        Long petId = createPet(aliceToken, baseFields());

        Map<String, Object> edited = baseFields();
        edited.put("nickname", "皮皮");
        mockMvc.perform(put("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(edited)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nickname").value("皮皮"));

        mockMvc.perform(put("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(edited)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // T9 / AC5
    @Test
    void deleteNonCurrentPetSucceedsAndBecomesInvisible() throws Exception {
        Long petId = createPet(aliceToken, baseFields());

        mockMvc.perform(delete("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/pets/" + petId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // T9 / AC5
    @Test
    void deleteCurrentPetReturns20007() throws Exception {
        Long petId = createPet(aliceToken, baseFields());

        mockMvc.perform(delete("/api/pets/" + petId)
                        .param("current", "true")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(20007));
    }

    // T9 / AC5
    @Test
    void switchValidatesOwnership() throws Exception {
        Long petId = createPet(aliceToken, baseFields());

        mockMvc.perform(post("/api/pets/" + petId + "/switch")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(petId));

        mockMvc.perform(post("/api/pets/" + petId + "/switch")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));
    }

    // T9 / AC5
    @Test
    void listMyPetsReturnsOnlyMine() throws Exception {
        createPet(aliceToken, withNickname(baseFields(), "旺财"));
        createPet(aliceToken, withNickname(baseFields(), "皮皮"));
        createPet(bobToken, withNickname(baseFields(), "小咪"));

        MvcResult result = mockMvc.perform(get("/api/pets/mine")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();

        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> nicknames = JsonPath.read(body, "$.data[*].nickname");
        assertThat(nicknames).containsExactlyInAnyOrder("旺财", "皮皮");
    }

    private Map<String, Object> baseFields() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", "DOG");
        fields.put("nickname", "旺财");
        fields.put("avatarUrl", "/uploads/202612/a.png");
        fields.put("breed", "金毛");
        fields.put("birthday", "2023-06-15");
        fields.put("gender", "MALE");
        fields.put("album", List.of("/uploads/202612/b.jpg"));
        fields.put("hobbies", List.of("游泳"));
        fields.put("intro", "乖巧");
        return fields;
    }

    private Map<String, Object> withNickname(Map<String, Object> base, String nickname) {
        Map<String, Object> copy = new LinkedHashMap<>(base);
        copy.put("nickname", nickname);
        return copy;
    }

    private Long createPet(String token, Map<String, Object> fields) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
