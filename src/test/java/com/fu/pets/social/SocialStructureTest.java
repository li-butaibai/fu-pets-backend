package com.fu.pets.social;

import com.fu.pets.social.common.SocialErrorCode;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the social bounded-context skeleton: eight subdomains each with the four hexagonal
 * layers {@code adapter.in / application / domain / adapter.out}, and a {@code common} shared
 * kernel holding the error-code constants.
 */
class SocialStructureTest {

    private static final List<String> SUBDOMAINS =
            List.of("pet", "post", "follow", "hall", "walk", "moderation", "notification", "admin");

    private static final List<String> LAYERS =
            List.of("adapter.in", "application", "domain", "adapter.out");

    // T2 / AC2
    @Test
    void everySubdomainHasAllFourLayers() {
        Path base = Paths.get("src/main/java/com/fu/pets/social");
        assertThat(base).isDirectory();
        for (String sub : SUBDOMAINS) {
            for (String layer : LAYERS) {
                Path pkg = base.resolve(sub).resolve(layer.replace('.', '/'));
                assertThat(Files.isDirectory(pkg))
                        .as("package com.fu.pets.social.%s.%s exists", sub, layer)
                        .isTrue();
            }
        }
    }

    // T2 / AC2 — common holds the error-code constants and enums
    @Test
    void commonHoldsErrorCodeConstants() {
        assertThat(SocialErrorCode.class.getPackageName()).isEqualTo("com.fu.pets.social.common");
        assertThat(SocialErrorCode.values()).isNotEmpty();
    }
}
