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
 * End-to-end coverage for the comment-list read endpoint {@code GET /api/posts/{id}/comments} via
 * MockMvc + H2 test profile: top-level comments and one-level replies (parent relation) ordered by
 * creation time ascending, deleted comments excluded, and the missing / deleted post failure branch
 * (10003).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PostCommentsApiTest {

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
                + "VALUES (?, 'comments-author', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'comments-actor', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "comments-author");
        bobToken = tokenService.issueAccessToken(BOB_ID, "comments-actor");
    }

    @AfterEach
    void cleanup() {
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

    // C1 / AC1 — top-level comments and one-level replies, ascending creation order, deleted excluded
    @Test
    void listCommentsReturnsRepliesAscendingAndExcludesDeleted() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet);
        Long actorPet = createPet(bobToken, "豆豆");

        Long c1 = comment(bobToken, actorPet, postId, "第一句");
        Long r1 = reply(aliceToken, authorPet, c1, "回你");
        Long c2 = comment(bobToken, actorPet, postId, "第二句");
        Long c3 = comment(bobToken, actorPet, postId, "要删的一句");
        deleteComment(bobToken, c3);

        mockMvc.perform(get("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].id").value(c1))
                .andExpect(jsonPath("$.data[0].parentId").isEmpty())
                .andExpect(jsonPath("$.data[1].id").value(r1))
                .andExpect(jsonPath("$.data[1].parentId").value(c1))
                .andExpect(jsonPath("$.data[2].id").value(c2))
                .andExpect(jsonPath("$.data[2].parentId").isEmpty());
    }

    // C2 / AC1 failure branch — missing post
    @Test
    void listCommentsForMissingPostReturns404() throws Exception {
        mockMvc.perform(get("/api/posts/999999/comments")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
    }

    // C3 / AC1 failure branch — deleted post
    @Test
    void listCommentsForDeletedPostReturns404() throws Exception {
        Long authorPet = createPet(aliceToken, "旺财");
        Long postId = createPost(aliceToken, authorPet);

        mockMvc.perform(delete("/api/posts/" + postId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));

        mockMvc.perform(get("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));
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
        return readId(result);
    }

    private Long createPost(String token, Long petId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("petId", petId);
        body.put("text", "你好");
        body.put("visibility", "PUBLIC");
        MvcResult result = mockMvc.perform(post("/api/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long comment(String token, Long petId, Long postId, String content) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private Long reply(String token, Long petId, Long commentId, String content) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/comments/" + commentId + "/reply")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("petId", petId, "content", content))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        return readId(result);
    }

    private void deleteComment(String token, Long commentId) throws Exception {
        mockMvc.perform(delete("/api/comments/" + commentId)
                        .header("Authorization", "Bearer " + token))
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
