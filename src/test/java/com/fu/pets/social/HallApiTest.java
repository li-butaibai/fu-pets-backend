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
import java.util.LinkedHashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the hall endpoints via MockMvc + H2 test profile: the channel list with
 * fixed + species channels and their defaultVisible / subscribed flags, the follow feed (followed
 * pets, PUBLIC + FOLLOWERS, time desc), the species feed (PUBLIC, time desc), and the account-level
 * subscribe / unsubscribe of species channels.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HallApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 6002L;
    private static final long BOB_ID = 6003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'hall-viewer', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'hall-author', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "hall-viewer");
        bobToken = tokenService.issueAccessToken(BOB_ID, "hall-author");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM channel_subscription WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM follow WHERE follower_pet_id IN "
                        + "(SELECT id FROM pet WHERE owner_id IN (?, ?)) "
                        + "OR following_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))",
                ALICE_ID, BOB_ID, ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM post_like WHERE pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))",
                ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE parent_id IS NOT NULL "
                        + "AND author_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM post_comment WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))",
                ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM post WHERE author_pet_id IN (SELECT id FROM pet WHERE owner_id IN (?, ?))",
                ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM block WHERE blocker_id IN (?, ?) OR target_account_id IN (?, ?)",
                ALICE_ID, BOB_ID, ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM pet WHERE owner_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", ALICE_ID, BOB_ID);
    }

    // T2 / AC1
    @Test
    void channelListHasFixedAndSpeciesChannelsWithFlags() throws Exception {
        createPet(aliceToken, "DOG", "旺财");

        mockMvc.perform(get("/api/channels")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(12))
                .andExpect(jsonPath("$.data[0].type").value("RECOMMEND"))
                .andExpect(jsonPath("$.data[0].name").value("推荐"))
                .andExpect(jsonPath("$.data[0].defaultVisible").value(true))
                .andExpect(jsonPath("$.data[1].type").value("FOLLOW"))
                .andExpect(jsonPath("$.data[1].name").value("关注"))
                .andExpect(jsonPath("$.data[1].defaultVisible").value(true))
                .andExpect(jsonPath("$.data[2].type").value("SPECIES"))
                .andExpect(jsonPath("$.data[2].species").value("DOG"))
                .andExpect(jsonPath("$.data[2].name").value("狗狗频道"))
                .andExpect(jsonPath("$.data[2].defaultVisible").value(true))
                .andExpect(jsonPath("$.data[2].subscribed").value(false))
                .andExpect(jsonPath("$.data[3].type").value("SPECIES"))
                .andExpect(jsonPath("$.data[3].species").value("CAT"))
                .andExpect(jsonPath("$.data[3].name").value("猫猫频道"))
                .andExpect(jsonPath("$.data[3].defaultVisible").value(false))
                .andExpect(jsonPath("$.data[3].subscribed").value(false))
                .andExpect(jsonPath("$.data[4].type").value("SPECIES"))
                .andExpect(jsonPath("$.data[4].species").value("BIRD"))
                .andExpect(jsonPath("$.data[4].name").value("鸟类频道"))
                .andExpect(jsonPath("$.data[4].defaultVisible").value(false))
                .andExpect(jsonPath("$.data[5].species").value("FISH"))
                .andExpect(jsonPath("$.data[5].name").value("鱼类频道"))
                .andExpect(jsonPath("$.data[6].species").value("RABBIT"))
                .andExpect(jsonPath("$.data[6].name").value("兔兔频道"))
                .andExpect(jsonPath("$.data[7].species").value("RODENT"))
                .andExpect(jsonPath("$.data[7].name").value("鼠类频道"))
                .andExpect(jsonPath("$.data[8].species").value("TURTLE"))
                .andExpect(jsonPath("$.data[8].name").value("乌龟频道"))
                .andExpect(jsonPath("$.data[9].species").value("REPTILE"))
                .andExpect(jsonPath("$.data[9].name").value("爬宠频道"))
                .andExpect(jsonPath("$.data[10].species").value("AMPHIBIAN"))
                .andExpect(jsonPath("$.data[10].name").value("两栖频道"))
                .andExpect(jsonPath("$.data[11].species").value("EXOTIC"))
                .andExpect(jsonPath("$.data[11].name").value("异宠频道"))
                .andExpect(jsonPath("$.data[11].defaultVisible").value(false))
                .andExpect(jsonPath("$.data[11].subscribed").value(false));
    }

    // T3 / AC2
    @Test
    void followFeedShowsFollowedPetsPublicAndFollowersPostsTimeDesc() throws Exception {
        Long alicePet = createPet(aliceToken, "DOG", "旺财");
        Long bobPet = createPet(bobToken, "DOG", "小咪");
        Long bobCat = createPet(bobToken, "CAT", "小喵");
        follow(aliceToken, alicePet, bobPet);

        Long older = createPost(bobToken, bobPet, "公开动态", "PUBLIC");
        Thread.sleep(10);
        Long newer = createPost(bobToken, bobPet, "仅关注者动态", "FOLLOWERS");
        createPost(bobToken, bobPet, "私密动态", "PRIVATE");
        createPost(bobToken, bobCat, "猫的动态", "PUBLIC");

        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(newer))
                .andExpect(jsonPath("$.data[0].visibility").value("FOLLOWERS"))
                .andExpect(jsonPath("$.data[1].id").value(older))
                .andExpect(jsonPath("$.data[1].visibility").value("PUBLIC"));
    }

    // 被下架(OFFLINE)/已删除(DELETED)宠物名下的动态不出现在关注流
    @Test
    void followFeedHidesPostsOfOfflineOrDeletedPets() throws Exception {
        Long alicePet = createPet(aliceToken, "DOG", "旺财");
        Long bobPet = createPet(bobToken, "DOG", "小咪");
        follow(aliceToken, alicePet, bobPet);
        createPost(bobToken, bobPet, "正常动态", "PUBLIC");

        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        jdbcTemplate.update("UPDATE pet SET status = 'OFFLINE' WHERE id = ?", bobPet);
        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));

        jdbcTemplate.update("UPDATE pet SET status = 'NORMAL' WHERE id = ?", bobPet);
        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        jdbcTemplate.update("UPDATE pet SET status = 'DELETED' WHERE id = ?", bobPet);
        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    // liked/followed enrichment on feed items（大厅卡片点赞/关注高亮）
    @Test
    void feedItemsExposeLikedAndFollowedForCurrentPet() throws Exception {
        Long alicePet = createPet(aliceToken, "DOG", "旺财");
        Long bobPet = createPet(bobToken, "DOG", "小咪");
        follow(aliceToken, alicePet, bobPet);
        Long postId = createPost(bobToken, bobPet, "公开动态", "PUBLIC");
        like(aliceToken, alicePet, postId);

        // 关注频道（本就带 petId）：已赞 + 已关注作者
        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].liked").value(true))
                .andExpect(jsonPath("$.data[0].followed").value(true));

        // 类型频道：无 petId 时 liked/followed 均为 false
        mockMvc.perform(get("/api/feed/channel/DOG")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].liked").value(false))
                .andExpect(jsonPath("$.data[0].followed").value(false));

        // 类型频道带 petId：liked=true、followed=true
        mockMvc.perform(get("/api/feed/channel/DOG")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].liked").value(true))
                .andExpect(jsonPath("$.data[0].followed").value(true));

        // 推荐频道：无 petId 时 liked/followed 均为 false
        mockMvc.perform(get("/api/feed/recommend")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].liked").value(false))
                .andExpect(jsonPath("$.data[0].followed").value(false));

        // 推荐频道带 petId：liked=true、followed=true
        mockMvc.perform(get("/api/feed/recommend")
                        .param("petId", String.valueOf(alicePet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].liked").value(true))
                .andExpect(jsonPath("$.data[0].followed").value(true));
    }

    // T4 / AC3
    @Test
    void speciesFeedShowsOnlyThatSpeciesPublicPostsTimeDesc() throws Exception {
        Long bobPet = createPet(bobToken, "DOG", "旺财");
        Long bobCat = createPet(bobToken, "CAT", "小喵");

        Long olderDog = createPost(bobToken, bobPet, "狗公开1", "PUBLIC");
        Thread.sleep(10);
        Long newerDog = createPost(bobToken, bobPet, "狗公开2", "PUBLIC");
        createPost(bobToken, bobPet, "狗仅关注者", "FOLLOWERS");
        createPost(bobToken, bobPet, "狗私密", "PRIVATE");
        createPost(bobToken, bobCat, "猫公开", "PUBLIC");

        mockMvc.perform(get("/api/feed/channel/DOG")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(newerDog))
                .andExpect(jsonPath("$.data[1].id").value(olderDog));

        mockMvc.perform(get("/api/feed/channel/CAT")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].authorPetId").value(bobCat));
    }

    // T5 / AC4
    @Test
    void subscribeAndUnsubscribeToggleTheChannelListFlag() throws Exception {
        createPet(aliceToken, "DOG", "旺财");

        mockMvc.perform(post("/api/channel-subscriptions/CAT")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/channels")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[3].species").value("CAT"))
                .andExpect(jsonPath("$.data[3].subscribed").value(true))
                .andExpect(jsonPath("$.data[2].species").value("DOG"))
                .andExpect(jsonPath("$.data[2].subscribed").value(false));

        mockMvc.perform(delete("/api/channel-subscriptions/CAT")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/channels")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[3].subscribed").value(false));
    }

    // T5 / T6 — invalid species
    @Test
    void subscribeWithInvalidSpeciesIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/channel-subscriptions/HORSE")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));

        mockMvc.perform(delete("/api/channel-subscriptions/HORSE")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    // T6 — ownership and existence failure branches
    @Test
    void followFeedRejectsForeignAndMissingPet() throws Exception {
        Long bobPet = createPet(bobToken, "DOG", "小咪");

        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", String.valueOf(bobPet))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        mockMvc.perform(get("/api/feed/follow")
                        .param("petId", "999999")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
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

    private void follow(String token, Long followerPetId, Long targetPetId) throws Exception {
        mockMvc.perform(post("/api/pets/" + targetPetId + "/follow")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", followerPetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private void like(String token, Long petId, Long postId) throws Exception {
        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private Long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data.id").longValue();
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
