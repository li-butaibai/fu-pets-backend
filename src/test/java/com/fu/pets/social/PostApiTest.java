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
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the post endpoints via MockMvc + H2 test profile: publish (text/photos
 * with three-tier visibility), like/unlike (idempotent), comment and one-level reply, the
 * like/comment notifications to the post author's owner, and the blocked-interaction guard (40001).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PostApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private static final long ALICE_ID = 4002L;
    private static final long BOB_ID = 4003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'post-author', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'post-actor', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "post-author");
        bobToken = tokenService.issueAccessToken(BOB_ID, "post-actor");
    }

    @AfterEach
    void cleanup() {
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

    // T6 / AC1
    @Test
    void publishReturnsPostWithVisibility() throws Exception {
        Long petId = createPet(aliceToken, "旺财");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("text", "今天遛狗了");
        body.put("photos", List.of("/uploads/202612/a.jpg", "/uploads/202612/b.webp"));
        body.put("visibility", "FOLLOWERS");

        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.authorPetId").value(petId))
                .andExpect(jsonPath("$.data.visibility").value("FOLLOWERS"))
                .andExpect(jsonPath("$.data.likeCount").value(0))
                .andExpect(jsonPath("$.data.status").value("NORMAL"));
    }

    // T7 / AC2
    @Test
    void publishRejectsEmptyTooManyPhotosAndBadImageType() throws Exception {
        Long petId = createPet(aliceToken, "旺财");

        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "text", "", "photos", List.of()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(30001));

        List<String> ten = List.of("/u/1.jpg", "/u/2.jpg", "/u/3.jpg", "/u/4.jpg", "/u/5.jpg",
                "/u/6.jpg", "/u/7.jpg", "/u/8.jpg", "/u/9.jpg", "/u/10.jpg");
        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "text", "x", "photos", ten))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(30002));

        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "text", "x", "photos", List.of("/u/1.gif")))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20002));
    }

    // T8 / AC3
    @Test
    void likeTogglesOnAndOff() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1));

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.likeCount").value(0));
    }

    // T9 / AC4
    @Test
    void commentAndOneLevelReply() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        Long commentId = comment(bobToken, actorPet, postId, "好看");

        mockMvc.perform(post("/api/comments/" + commentId + "/reply")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", authorPet, "content", "谢谢"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.parentId").value(commentId));

        mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet, "content", "a".repeat(501)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(30003));
    }

    // T10 / AC5 — others' like/comment notifies the post author's owner
    @Test
    void othersInteractionNotifiesAuthor() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isOk());

        comment(bobToken, actorPet, postId, "好看");

        List<String> types = notificationTypes(aliceToken);
        assertThat(types).contains("LIKED", "COMMENTED");
        assertThat(notificationRefIds(aliceToken)).contains(postId.intValue());
    }

    // T10 / AC5 — self interaction produces no notification
    @Test
    void selfInteractionDoesNotNotify() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", authorPet))))
                .andExpect(status().isOk());

        assertThat(notificationTypes(aliceToken)).isEmpty();
    }

    // T11 / AC6 — blocked actor cannot like or comment
    @Test
    void blockedActorIsRejectedWith40001() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        mockMvc.perform(post("/api/blocks")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("level", "PET", "targetPetId", actorPet))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));

        mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet, "content", "好看"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(40001));
    }

    // 已下架(OFFLINE)动态不可点赞/评论（10003）
    @Test
    void offlinePostRejectsLikeAndComment() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        jdbcTemplate.update("UPDATE post SET status = 'OFFLINE' WHERE id = ?", postId);

        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));

        mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet, "content", "好看"))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // 详情 liked/followed（当前宠物由 petId 传参；无 petId 时均为 false）
    @Test
    void detailExposesLikedAndFollowedForCurrentPet() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet, "你好", null, "PUBLIC");
        Long actorPet = createPet(bobToken, "豆豆");

        // 无 petId：liked/followed 均为 false
        mockMvc.perform(get("/api/posts/" + postId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.liked").value(false))
                .andExpect(jsonPath("$.data.followed").value(false));

        // bob 关注 alice + 点赞后：带 petId 返回 liked=true、followed=true
        follow(bobToken, actorPet, authorPet);
        mockMvc.perform(post("/api/posts/" + postId + "/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", actorPet))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/" + postId)
                        .param("petId", String.valueOf(actorPet))
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.followed").value(true));
    }

    // T12 — ownership, existence and reply-depth failure branches
    @Test
    void failureBranchesOwnershipExistenceAndReplyDepth() throws Exception {
        Long alicePet = createPet(aliceToken, "旺财");
        Long bobPet = createPet(bobToken, "豆豆");
        Long postId = createPost(aliceToken, alicePet, "你好", null, "PUBLIC");
        Long commentId = comment(bobToken, bobPet, postId, "好看");
        Long replyId = reply(aliceToken, alicePet, commentId, "谢谢");

        // publishing as someone else's pet -> 10002
        mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobPet, "text", "x"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        // liking a missing post -> 10003
        mockMvc.perform(post("/api/posts/999999/like")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobPet))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));

        // deleting someone else's post -> 10002
        mockMvc.perform(delete("/api/posts/" + postId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        // deleting someone else's comment -> 10002
        mockMvc.perform(delete("/api/comments/" + commentId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));

        // replying to a reply (level 2) -> 10004
        mockMvc.perform(post("/api/comments/" + replyId + "/reply")
                        .header("Authorization", "Bearer " + bobToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", bobPet, "content", "再回"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(10004));
    }

    private Long createPet(String token, String nickname) throws Exception {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("species", "DOG");
        fields.put("nickname", nickname);
        fields.put("avatarUrl", "/uploads/202612/a.png");
        MvcResult result = mockMvc.perform(post("/api/pets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(fields)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.id").longValue();
    }

    private Long createPost(String token, Long petId, String text, List<String> photos, String visibility) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("text", text);
        body.put("photos", photos);
        body.put("visibility", visibility);
        MvcResult result = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.id").longValue();
    }

    private void follow(String token, Long followerPetId, Long targetPetId) throws Exception {
        mockMvc.perform(post("/api/pets/" + targetPetId + "/follow")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", followerPetId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    private Long comment(String token, Long petId, Long postId, String content) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.id").longValue();
    }

    private Long reply(String token, Long petId, Long commentId, String content) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/comments/" + commentId + "/reply")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return JsonPath.<Number>read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.id").longValue();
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

    private List<Number> notificationRefIds(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<List<Number>>read(body, "$.data[*].refId");
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }
}
