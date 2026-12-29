package com.fu.pets.social.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileUploadApiTest {

    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            'd', 'a', 't', 'a', '-', 'p', 'n', 'g'
    };

    private static final byte[] JPEG_BYTES = {(byte) 0xFF, (byte) 0xD8, 'd', 'a', 't', 'a'};

    private static final byte[] WEBP_BYTES = {
            'R', 'I', 'F', 'F', 0x10, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8'
    };

    @Autowired
    private MockMvc mockMvc;

    // T1 / AC1 + T2 / AC2
    @Test
    void uploadStoresImageAndServesItBack() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", PNG_BYTES);

        MvcResult result = mockMvc.perform(multipart("/api/files").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.url").exists())
                .andReturn();

        String url = com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.url");
        assertThat(url).startsWith("/uploads/").endsWith(".png");

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PNG_BYTES));
    }

    // T3 / AC1 failure branch — magic bytes decide the type, not the filename
    @Test
    void uploadDetectsRealTypeAndRejectsDisguisedOrOversizeFiles() throws Exception {
        // jpeg content stored as .jpg
        MockMultipartFile jpeg = new MockMultipartFile("file", "a.webp", "image/webp", JPEG_BYTES);
        MvcResult jpegResult = mockMvc.perform(multipart("/api/files").file(jpeg))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String jpegUrl = com.jayway.jsonpath.JsonPath.read(
                jpegResult.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.url");
        assertThat(jpegUrl).endsWith(".jpg");

        // webp content
        MockMultipartFile webp = new MockMultipartFile("file", "b.jpg", "image/jpeg", WEBP_BYTES);
        MvcResult webpResult = mockMvc.perform(multipart("/api/files").file(webp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        String webpUrl = com.jayway.jsonpath.JsonPath.read(
                webpResult.getResponse().getContentAsString(StandardCharsets.UTF_8), "$.data.url");
        assertThat(webpUrl).endsWith(".webp");

        // disguised text file named .png -> rejected
        MockMultipartFile disguised = new MockMultipartFile(
                "file", "fake.png", "image/png", "not really an image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/files").file(disguised))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));

        // oversize -> rejected
        MockMultipartFile bigFile = new MockMultipartFile(
                "file", "big.png", "image/png", new byte[2 * 1024 * 1024 + 1]);
        mockMvc.perform(multipart("/api/files").file(bigFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }
}
