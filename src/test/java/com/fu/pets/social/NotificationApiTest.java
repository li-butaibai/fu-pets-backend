package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.application.notification.port.in.NotificationWriter;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the notification endpoints and the decoupled {@link NotificationWriter}
 * port via MockMvc + H2 test profile: a producer writes an unread notification, the recipient lists
 * notifications (time-descending, scoped to the current account), and marks one as read; failure
 * branches cover a missing notification (10003) and reading another account's notification (10002).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private NotificationWriter notificationWriter;

    private static final long ALICE_ID = 3002L;
    private static final long BOB_ID = 3003L;

    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        cleanup();
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'alice', 'x', 'Alice', 'ENABLED')", ALICE_ID);
        jdbcTemplate.update("INSERT INTO user_account (id, username, password_hash, nickname, status) "
                + "VALUES (?, 'bob', 'x', 'Bob', 'ENABLED')", BOB_ID);
        aliceToken = tokenService.issueAccessToken(ALICE_ID, "alice");
        bobToken = tokenService.issueAccessToken(BOB_ID, "bob");
    }

    @AfterEach
    void cleanup() {
        jdbcTemplate.update("DELETE FROM notification WHERE recipient_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM refresh_token WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_role WHERE user_id IN (?, ?)", ALICE_ID, BOB_ID);
        jdbcTemplate.update("DELETE FROM user_account WHERE id IN (?, ?)", ALICE_ID, BOB_ID);
    }

    // T5 / AC1 + AC2
    @Test
    void writeThenListReturnsRecipientNotificationsTimeDescending() throws Exception {
        notificationWriter.write(ALICE_ID, NotificationType.FOLLOWED, "PET", 10L);
        notificationWriter.write(ALICE_ID, NotificationType.WALK_SIGNUP, "WALK", 20L);

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].type").value("WALK_SIGNUP"))
                .andExpect(jsonPath("$.data[0].refType").value("WALK"))
                .andExpect(jsonPath("$.data[0].refId").value(20))
                .andExpect(jsonPath("$.data[0].read").value(false))
                .andExpect(jsonPath("$.data[1].type").value("FOLLOWED"))
                .andExpect(jsonPath("$.data[1].read").value(false));
    }

    // T6 / AC3
    @Test
    void markReadSetsNotificationToRead() throws Exception {
        notificationWriter.write(ALICE_ID, NotificationType.FOLLOWED, "PET", 10L);
        Long id = firstNotificationId(aliceToken);

        mockMvc.perform(post("/api/notifications/" + id + "/read")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.data[0].read").value(true));
    }

    // T7 / AC2 — list is scoped to the current account
    @Test
    void listOnlyReturnsOwnNotifications() throws Exception {
        notificationWriter.write(ALICE_ID, NotificationType.FOLLOWED, "PET", 10L);
        notificationWriter.write(BOB_ID, NotificationType.LIKED, "POST", 30L);

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].type").value("FOLLOWED"));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].type").value("LIKED"));
    }

    // T8 / AC3 — failure branches
    @Test
    void markReadGuardsNotFoundAndOwnership() throws Exception {
        notificationWriter.write(BOB_ID, NotificationType.LIKED, "POST", 30L);
        Long bobNotificationId = firstNotificationId(bobToken);

        mockMvc.perform(post("/api/notifications/999999/read")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(10003));

        mockMvc.perform(post("/api/notifications/" + bobNotificationId + "/read")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(10002));
    }

    private Long firstNotificationId(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.<Number>read(body, "$.data[0].id").longValue();
    }
}
