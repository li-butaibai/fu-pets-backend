package com.fu.pets.social;

import com.fu.pets.social.identity.application.port.in.TokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end coverage for the social image upload endpoint: an authenticated caller uploads
 * jpg/png/webp, gets back a {@code /uploads/{yyyyMM}/{uuid}.{ext}} URL it can read back, and the
 * failure branches answer the stable codes 20002 / 20003.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SocialFileUploadApiTest {

    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            'd', 'a', 't', 'a', '-', 'p', 'n', 'g'
    };

    private static final byte[] JPEG_BYTES = {(byte) 0xFF, (byte) 0xD8, 'd', 'a', 't', 'a'};

    private static final Pattern URL_PATTERN =
            Pattern.compile("/uploads/\\d{6}/[0-9a-f]{32}\\.(png|jpg|webp)");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenService tokenService;

    private String token() {
        return tokenService.issueAccessToken(1L, "admin");
    }

    // T5 / AC3
    @Test
    void uploadStoresImageAndServesItBack() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", PNG_BYTES);

        MvcResult result = mockMvc.perform(multipart("/api/social/files")
                        .file(file)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.url").exists())
                .andReturn();

        String url = com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.url");
        assertThat(url).as("url shape: %s", url).matches(URL_PATTERN);
        assertThat(url).endsWith(".png");

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PNG_BYTES));
    }

    // T5 / AC3
    @Test
    void uploadDetectsRealTypeAndRejectsDisguisedOrOversizeFiles() throws Exception {
        // jpeg content stored as .jpg regardless of the declared name
        MockMultipartFile jpeg = new MockMultipartFile("file", "a.webp", "image/webp", JPEG_BYTES);
        MvcResult jpegResult = mockMvc.perform(multipart("/api/social/files")
                        .file(jpeg)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String jpegUrl = com.jayway.jsonpath.JsonPath.read(
                jpegResult.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.url");
        assertThat(jpegUrl).endsWith(".jpg");

        // disguised text file named .png -> 20002
        MockMultipartFile disguised = new MockMultipartFile(
                "file", "fake.png", "image/png", "not really an image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/social/files")
                        .file(disguised)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20002));

        // oversized -> 20003
        MockMultipartFile bigFile = new MockMultipartFile(
                "file", "big.png", "image/png", new byte[2 * 1024 * 1024 + 1]);
        mockMvc.perform(multipart("/api/social/files")
                        .file(bigFile)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(20003));
    }

    // 复用 identity 鉴权：未登录调用走 identity 的 401 信封（40101），而不是社交 10001
    @Test
    void missingTokenIsRejectedByIdentityAuth() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", PNG_BYTES);
        mockMvc.perform(multipart("/api/social/files").file(file))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }
}
