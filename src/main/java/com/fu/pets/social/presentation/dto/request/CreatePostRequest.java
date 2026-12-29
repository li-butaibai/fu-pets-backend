package com.fu.pets.social.presentation.dto.request;

import java.util.List;

/**
 * REST payload for publishing a post. {@code petId} is the acting (current) pet; visibility is an
 * optional string mapped to PUBLIC when omitted.
 */
public record CreatePostRequest(
        Long petId,
        String text,
        List<String> photos,
        String visibility) {
}
