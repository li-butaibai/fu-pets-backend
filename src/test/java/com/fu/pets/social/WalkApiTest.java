package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import com.fu.pets.social.application.walk.port.in.WalkUseCase;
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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the walk endpoints via MockMvc + H2 test profile: create (dog-only /
 * required fields / scale limit), signup, confirm, window check-in, withdraw / cancel, message, the
 * blocked-interaction guard (40001) and the scheduled expiry / no-show advance.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WalkApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalkUseCase walkUseCase;

    private static final long ALICE_ID = 9100L;
    private static final long BOB_ID = 9101L;
    private static final long CAROL_ID = 9102L;

    private String aliceToken;
    private String bobToken;
    private String carolToken;

    @BeforeEach
    void setUp() {
        cleanup();
        insertUser(ALICE_ID, "walk-alice");
        insertUser(BOB_ID, "walk-bob");
        insertUser(CAROL_ID, "walk-carol");
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "walk-alice");
        bobToken = tokenService.issueAccessToken(BOB_ID, "walk-bob");
        carolToken = tokenService.issueAccessToken(CAROL_ID, "walk-carol");
    }

    @AfterEach
    void cleanup() {
        String petOwners = "(?,?,?)";
        jdbcTemplate.update("DELETE FROM walk_checkin WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN " + petOwners + "))",
                ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM walk_signup WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN " + petOwners + "))",
                ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM walk_message WHERE invitation_id IN "
                + "(SELECT id FROM walk_invitation WHERE initiator_pet_id IN (SELECT id FROM pet WHERE owner_id IN " + petOwners + "))",
                ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM walk_invitation WHERE initiator_pet_id IN "
                + "(SELECT id FROM pet WHERE owner_id IN " + petOwners + ")", ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?,?,?)", ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?,?,?) OR target_account_id IN (?,?,?) "
                        + "OR target_pet_id IN (SELECT id FROM pet WHERE owner_id IN " + petOwners + ")",
                ALICE_ID, BOB_ID, CAROL_ID, ALICE_ID, BOB_ID, CAROL_ID, ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?,?,?)", ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?,?,?)", ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?,?,?)", ALICE_ID, BOB_ID, CAROL_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?,?,?)", ALICE_ID, BOB_ID, CAROL_ID);
    }

    // T5 / AC1 — create validation: non-dog, missing required, scale limit, success
    @Test
    void createWalkValidationAndSuccess() throws Exception {
        Long cat = createPet(aliceToken, "CAT", "小咪");

        mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(walkFields(cat, iso(LocalDateTime.now().plusHours(2)), null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(50001));

        Long dog = createPet(aliceToken, "DOG", "旺财");

        mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", dog, "dateTime", iso(LocalDateTime.now().plusHours(2)),
                                "district", "朝阳区", "location", "朝阳公园"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(50008));

        mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(walkFields(dog, iso(LocalDateTime.now().minusMinutes(1)), 5))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(50009));

        mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(walkFields(dog, iso(LocalDateTime.now().plusHours(2)), 101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(50002));

        mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(walkFields(dog, iso(LocalDateTime.now().plusHours(2)), 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("RECRUITING"))
                .andExpect(jsonPath("$.data.maxPets").value(5));
    }

    // T5 / AC2–AC4 — full lifecycle to FULFILLED with notifications
    @Test
    void fullLifecycleToFulfilled() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");

        Long walkId = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);

        mockMvc.perform(get("/api/walks/" + walkId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("RECRUITING"));

        Long signupId = signup(bobToken, walkId, bobDog);
        assertThat(signupId).isNotNull();
        assertThat(notificationTypes(aliceToken)).contains("WALK_SIGNUP");

        mockMvc.perform(get("/api/walks/" + walkId).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING_CONFIRM"));

        mockMvc.perform(post("/api/walks/" + walkId + "/signups/" + signupId + "/confirm")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("SUCCESS"));
        assertThat(notificationTypes(bobToken)).contains("WALK_CONFIRM");

        mockMvc.perform(post("/api/walks/" + walkId + "/checkin")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", aliceDog))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"));

        mockMvc.perform(post("/api/walks/" + walkId + "/checkin")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobDog))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FULFILLED"));

        mockMvc.perform(get("/api/walks/" + walkId).header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FULFILLED"))
                .andExpect(jsonPath("$.data.checkedInPetIds.length()").value(2));
    }

    // T6 / AC4 — window and participant failure branches
    @Test
    void checkinFailureBranches() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");
        Long carolDog = createPet(carolToken, "DOG", "小白");

        Long walkId = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        Long signupId = signup(bobToken, walkId, bobDog);
        confirm(aliceToken, walkId, signupId);

        // non-participant checkin -> 50007
        mockMvc.perform(post("/api/walks/" + walkId + "/checkin")
                        .header("Authorization", "Bearer " + carolToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", carolDog))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(50007));

        // outside window -> 50004
        Long farWalk = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusHours(3)), 5);
        Long farSignup = signup(bobToken, farWalk, bobDog);
        confirm(aliceToken, farWalk, farSignup);
        mockMvc.perform(post("/api/walks/" + farWalk + "/checkin")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobDog))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(50004));
    }

    // T6 / AC5 — withdraw and cancel with notifications
    @Test
    void withdrawAndCancel() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");

        // withdraw from SUCCESS -> RECRUITING, notifies initiator
        Long walkId = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        Long signupId = signup(bobToken, walkId, bobDog);
        confirm(aliceToken, walkId, signupId);
        mockMvc.perform(delete("/api/walks/" + walkId + "/signups/" + signupId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("RECRUITING"));
        assertThat(notificationTypes(aliceToken)).contains("WALK_WITHDRAW");

        // cancel -> CANCELLED, notifies participants
        Long walk2 = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        signup(bobToken, walk2, bobDog);
        mockMvc.perform(post("/api/walks/" + walk2 + "/cancel")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
        assertThat(notificationTypes(bobToken)).contains("WALK_CANCEL");
    }

    // T6 / AC8 — blocked signup and initiator/participant authorization
    @Test
    void blockedSignupAndAuthorization() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");
        Long carolDog = createPet(carolToken, "DOG", "小白");

        Long walkId = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        Long signupId = signup(bobToken, walkId, bobDog);

        // non-initiator confirm -> 50006
        mockMvc.perform(post("/api/walks/" + walkId + "/signups/" + signupId + "/confirm")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(50006));

        // non-initiator cancel -> 50006
        mockMvc.perform(post("/api/walks/" + walkId + "/cancel")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(50006));

        // non-participant withdraw -> 50007
        mockMvc.perform(delete("/api/walks/" + walkId + "/signups/" + signupId)
                        .header("Authorization", "Bearer " + carolToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(50007));

        // initiator blocks bob's pet, then bob signup -> 40001
        Long walk2 = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "PET", "targetPetId", bobDog))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(post("/api/walks/" + walk2 + "/signups")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobDog))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // T7 / AC7 — scheduled expiry / no-show advance
    @Test
    void timedAdvance() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");

        // 发起已校验 dateTime 必须在未来，过期/爽约候选改用「定时推进」构造：未来时间发起，再推进到时间之后
        Long expired = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);

        Long noShow = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusMinutes(30)), 5);
        Long signupId = signup(bobToken, noShow, bobDog);
        confirm(aliceToken, noShow, signupId);

        int changed = walkUseCase.advanceTimedStates(LocalDateTime.now().plusDays(1));
        assertThat(changed).isEqualTo(2);

        mockMvc.perform(get("/api/walks/" + expired).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("EXPIRED"));

        mockMvc.perform(get("/api/walks/" + noShow).header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("NO_SHOW"));
    }

    // T8 / AC6 — message appended and visible to any logged-in user
    @Test
    void messageAppendedAndVisible() throws Exception {
        Long aliceDog = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小黄");

        Long walkId = createWalk(aliceToken, aliceDog, iso(LocalDateTime.now().plusHours(2)), 5);

        mockMvc.perform(post("/api/walks/" + walkId + "/messages")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobDog, "content", "一起遛吗"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.content").value("一起遛吗"));

        mockMvc.perform(post("/api/walks/" + walkId + "/messages")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobDog, "content", "  "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        mockMvc.perform(get("/api/walks/" + walkId).header("Authorization", "Bearer " + carolToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.messages.length()").value(1))
                .andExpect(jsonPath("$.data.messages[0].content").value("一起遛吗"));
    }

    private Long createWalk(String token, Long petId, String dateTimeIso, Integer maxPets) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/walks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(walkFields(petId, dateTimeIso, maxPets))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long signup(String token, Long walkId, Long petId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/walks/" + walkId + "/signups")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private void confirm(String token, Long walkId, Long signupId) throws Exception {
        mockMvc.perform(post("/api/walks/" + walkId + "/signups/" + signupId + "/confirm")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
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
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8),
                "$.data.id").longValue();
    }

    private Map<String, Object> walkFields(Long petId, String dateTimeIso, Integer maxPets) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("petId", petId);
        fields.put("dateTime", dateTimeIso);
        fields.put("city", "北京");
        fields.put("district", "朝阳区");
        fields.put("location", "朝阳公园");
        fields.put("note", "一起遛");
        fields.put("maxPets", maxPets);
        return fields;
    }

    private void insertUser(Long id, String username) {
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, ?, 'x', ?, 'ENABLED')", id, username, username);
    }

    private List<String> notificationTypes(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<List<String>>read(body, "$.data[*].type");
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String iso(LocalDateTime dateTime) {
        return dateTime.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
