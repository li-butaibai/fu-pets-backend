package com.fu.pets.social;

import com.fu.pets.social.common.SocialErrorCode;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the social bounded-context skeleton: a layer-first layout with a flat
 * {@code presentation} layer (controllers + DTOs + scheduler) on top of per-module
 * {@code application / domain / infrastructure} layers, and a {@code common} shared
 * kernel holding the error-code constants.
 */
class SocialStructureTest {

    private static final List<String> MODULES =
            List.of("pet", "post", "follow", "hall", "walk", "moderation", "notification", "breed", "admin");

    private static final List<String> LAYERS =
            List.of("application", "domain", "infrastructure");

    // T2 / AC2
    @Test
    void presentationIsFlatAndEveryModuleHasAllThreeLayers() {
        Path base = Paths.get("src/main/java/com/fu/pets/social");
        assertThat(base).isDirectory();
        assertThat(base.resolve("presentation"))
                .as("package com.fu.pets.social.presentation exists")
                .isDirectory();
        for (String mod : MODULES) {
            for (String layer : LAYERS) {
                Path pkg = base.resolve(layer).resolve(mod);
                assertThat(Files.isDirectory(pkg))
                        .as("package com.fu.pets.social.%s.%s exists", layer, mod)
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
