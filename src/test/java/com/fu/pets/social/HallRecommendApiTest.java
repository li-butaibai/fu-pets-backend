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
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the recommend feed via MockMvc + H2 test profile: interest + heat +
 * freshness ordering, the every-five diversity reorder, the cold-start heat ordering, and the
 * candidate filtering (deleted / offline / private / blocked authors excluded, followed pets kept).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HallRecommendApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 6202L;
    private static final long BOB_ID = 6203L;
    private static final long CHARLIE_ID = 6204L;

    private String aliceToken;
    private String bobToken;
    private String charlieToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'rec-alice', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'rec-bob', 'x', 'Bob', 'ENABLED')", BOB_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'rec-charlie', 'x', 'Charlie', 'ENABLED')", CHARLIE_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "rec-alice");
        bobToken = tokenService.issueAccessToken(BOB_ID, "rec-bob");
        charlieToken = tokenService.issueAccessToken(CHARLIE_ID, "rec-charlie");
    }

    @AfterEach
    void cleanup() {
        String pets = "(SELECT id FROM pet WHERE owner_id IN (?, ?, ?))";
        String posts = "(SELECT id FROM post WHERE author_pet_id IN " + pets + ")";

        jdbcTemplate.update("DELETE FROM channel_subscription WHERE user_id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM follow WHERE follower_pet_id IN " + pets
                        + " OR following_pet_id IN " + pets,
                ALICE_ID, BOB_ID, CHARLIE_ID, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM post_like WHERE pet_id IN " + pets, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE parent_id IS NOT NULL AND (author_pet_id IN " + pets
                        + " OR post_id IN " + posts + ")",
                ALICE_ID, BOB_ID, CHARLIE_ID, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE author_pet_id IN " + pets + " OR post_id IN " + posts,
                ALICE_ID, BOB_ID, CHARLIE_ID, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM post WHERE author_pet_id IN " + pets, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?, ?) OR target_account_id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID, ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?, ?)", ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?, ?)",
                ALICE_ID, BOB_ID, CHARLIE_ID);
    }

    // T3 / AC1 — owned species ranks higher at equal freshness and heat.
    @Test
    void ownedSpeciesRanksBeforeOtherSpecies() throws Exception {
        createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小咪");
        Long bobCat = createPet(bobToken, "CAT", "小喵");

        Long dogPost = createPost(bobToken, bobDog, "狗动态", "PUBLIC");
        Long catPost = createPost(bobToken, bobCat, "猫动态", "PUBLIC");

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(dogPost, catPost), ids);
    }

    // T3 / AC1 — higher engagement (like + comment) ranks first at equal freshness.
    @Test
    void higherEngagementRanksFirst() throws Exception {
        Long alicePet = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小咪");

        Long plain = createPost(bobToken, bobDog, "无互动", "PUBLIC");
        Long hot = createPost(bobToken, bobDog, "有互动", "PUBLIC");
        like(aliceToken, alicePet, hot);
        comment(aliceToken, alicePet, hot, "好看");

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(hot, plain), ids);
    }

    // T3 / AC1 — a two-day-old post loses freshness and ranks below a fresh one.
    @Test
    void olderPostRanksBelowFreshOne() throws Exception {
        createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小咪");

        Long fresh = createPost(bobToken, bobDog, "新鲜", "PUBLIC");
        Long stale = createPost(bobToken, bobDog, "两天前", "PUBLIC");
        backdatePost(stale, 48);

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(fresh, stale), ids);
    }

    // T4 / AC2 — every five contains an exploration item and top twenty is >=20% exploration.
    @Test
    void diversityReorderKeepsExplorationQuota() throws Exception {
        createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小咪");
        Long bobCat = createPet(bobToken, "CAT", "小喵");

        Map<Long, String> speciesById = new LinkedHashMap<>();
        for (int i = 0; i < 16; i++) {
            Long id = createPost(bobToken, bobDog, "狗动态" + i, "PUBLIC");
            speciesById.put(id, "DOG");
        }
        for (int i = 0; i < 4; i++) {
            Long id = createPost(bobToken, bobCat, "猫动态" + i, "PUBLIC");
            speciesById.put(id, "CAT");
        }

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertEquals(20, ids.size());
        List<String> species = ids.stream().map(speciesById::get).toList();
        long catCount = species.stream().filter("CAT"::equals).count();
        org.junit.jupiter.api.Assertions.assertEquals(4, catCount);

        // every window of five consecutive items contains at least one non-main-interest (CAT) post
        for (int i = 0; i + 5 <= species.size(); i++) {
            boolean hasExplore = species.subList(i, i + 5).stream().anyMatch("CAT"::equals);
            org.junit.jupiter.api.Assertions.assertTrue(hasExplore, "window at " + i + " has no exploration");
        }
    }

    // T5 / AC3 — cold start drops interest and orders by heat + freshness.
    @Test
    void coldStartOrdersByHeat() throws Exception {
        Long bobDog = createPet(bobToken, "DOG", "小咪");
        Long bobCat = createPet(bobToken, "CAT", "小喵");

        Long dogPost = createPost(bobToken, bobDog, "狗动态", "PUBLIC");
        Long catPost = createPost(bobToken, bobCat, "猫动态", "PUBLIC");
        like(bobToken, bobDog, catPost);
        comment(bobToken, bobDog, catPost, "可爱");

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertEquals(List.of(catPost, dogPost), ids);
    }

    // T6 / AC4 — deleted / offline / private / blocked-author posts are excluded, followed kept.
    @Test
    void candidateFilteringExcludesBadPostsAndKeepsFollowed() throws Exception {
        Long alicePet = createPet(aliceToken, "DOG", "旺财");
        Long bobDog = createPet(bobToken, "DOG", "小咪");
        Long bobCat = createPet(bobToken, "CAT", "小喵");
        Long charliePet = createPet(charlieToken, "DOG", "小汪");

        Long publicPost = createPost(bobToken, bobDog, "公开", "PUBLIC");
        Long deletedPost = createPost(bobToken, bobDog, "已删除", "PUBLIC");
        deletePost(bobToken, deletedPost);
        Long offlinePost = createPost(bobToken, bobDog, "已下架", "PUBLIC");
        offlinePost(offlinePost);
        Long privatePost = createPost(bobToken, bobDog, "私密", "PRIVATE");
        Long blockedPost = createPost(charlieToken, charliePet, "被拉黑作者", "PUBLIC");

        // alice follows bob's dog, so the followed author must NOT be excluded
        follow(aliceToken, alicePet, bobDog);
        // alice blocks charlie's pet, so charlie's post must be excluded
        blockPet(aliceToken, charliePet);

        List<Long> ids = recommendIds(aliceToken);

        org.junit.jupiter.api.Assertions.assertTrue(ids.contains(publicPost));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(deletedPost));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(offlinePost));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(privatePost));
        org.junit.jupiter.api.Assertions.assertFalse(ids.contains(blockedPost));
        // bob's cat has no posts; only the public post should remain
        org.junit.jupiter.api.Assertions.assertEquals(List.of(publicPost), ids);
    }

    // T7 — unauthenticated access is rejected.
    @Test
    void recommendRequiresLogin() throws Exception {
        mockMvc.perform(get("/api/feed/recommend"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }

    // ---- helpers ----

    private List<Long> recommendIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/feed/recommend")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<Number> ids = JsonPath.read(body, "$.data[*].id");
        if (ids == null) {
            return List.of();
        }
        return ids.stream().map(Number::longValue).collect(Collectors.toList());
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

    private Long createPost(String token, Long petId, String text, String visibility) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("text", text);
        body.put("visibility", visibility);
        MvcResult result = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private void like(String token, Long petId, Long postId) throws Exception {
        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void comment(String token, Long petId, Long postId, String content) throws Exception {
        mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void follow(String token, Long followerPetId, Long targetPetId) throws Exception {
        mockMvc.perform(post("/api/pets/" + targetPetId + "/follow")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", followerPetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void blockPet(String token, Long targetPetId) throws Exception {
        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "PET", "targetPetId", targetPetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void deletePost(String token, Long postId) throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/posts/" + postId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void offlinePost(Long postId) {
        jdbcTemplate.update("UPDATE post SET status = 'OFFLINE' WHERE id = ?", postId);
    }

    private void backdatePost(Long postId, int hoursAgo) {
        jdbcTemplate.update("UPDATE post SET created_at = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.now().minusHours(hoursAgo)), postId);
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
