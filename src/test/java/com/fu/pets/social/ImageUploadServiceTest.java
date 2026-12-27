package com.fu.pets.social;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.common.upload.ImageUploadService;
import com.fu.pets.social.common.upload.LocalDiskStorageClient;
import com.fu.pets.social.common.upload.StoredImage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit coverage for the shared image upload component: the real magic-byte detection and the
 * {@code /uploads/{yyyyMM}/{uuid}.{ext}} URL shape, plus the failure branches 20002 / 20003.
 */
class ImageUploadServiceTest {

    private static final byte[] PNG_BYTES = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            'd', 'a', 't', 'a', '-', 'p', 'n', 'g'
    };

    private static final byte[] JPEG_BYTES = {(byte) 0xFF, (byte) 0xD8, 'd', 'a', 't', 'a'};

    private static final byte[] WEBP_BYTES = {
            'R', 'I', 'F', 'F', 0x10, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8'
    };

    private static final Pattern URL_PATTERN =
            Pattern.compile("/uploads/\\d{6}/[0-9a-f]{32}\\.(png|jpg|webp)");

    @TempDir
    Path tmp;

    private ImageUploadService service() {
        return new ImageUploadService(new LocalDiskStorageClient(tmp.toString()));
    }

    // T4 / AC3 — jpg/png/webp are accepted and land under a year-month directory
    @Test
    void storesPngJpegAndWebpUnderYearMonthDirectory() throws Exception {
        ImageUploadService service = service();
        for (byte[] content : new byte[][]{PNG_BYTES, JPEG_BYTES, WEBP_BYTES}) {
            StoredImage stored = service.store(content);
            assertThat(stored.url()).as("url shape: %s", stored.url()).matches(URL_PATTERN);

            // the URL is actually served from the local upload dir: file exists and round-trips
            Path relative = tmp.resolve(stored.url().substring("/uploads/".length()));
            assertThat(Files.exists(relative)).isTrue();
            assertThat(Files.readAllBytes(relative)).isEqualTo(content);
        }
    }

    // T4 / AC3 — magic bytes decide the type, not the original filename
    @Test
    void detectsRealImageTypeFromContent() {
        ImageUploadService service = service();
        StoredImage jpeg = service.store(JPEG_BYTES);
        assertThat(jpeg.url()).endsWith(".jpg");

        StoredImage webp = service.store(WEBP_BYTES);
        assertThat(webp.url()).endsWith(".webp");
    }

    // T4 / AC3 failure branch — non-image content maps to 20002
    @Test
    void rejectsNonImageContentWith20002() {
        ImageUploadService service = service();
        byte[] disguised = "not really an image".getBytes(StandardCharsets.UTF_8);
        assertThatThrownBy(() -> service.store(disguised))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE));
    }

    // T4 / AC3 failure branch — oversized content maps to 20003
    @Test
    void rejectsOversizedContentWith20003() {
        ImageUploadService service = service();
        byte[] big = new byte[2 * 1024 * 1024 + 1];
        System.arraycopy(PNG_BYTES, 0, big, 0, PNG_BYTES.length);
        assertThatThrownBy(() -> service.store(big))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.IMAGE_TOO_LARGE));
    }

    // T4 / AC3 failure branch — empty content is treated as a non-image
    @Test
    void rejectsEmptyContentWith20002() {
        ImageUploadService service = service();
        assertThatThrownBy(() -> service.store(new byte[0]))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE));
    }
}
