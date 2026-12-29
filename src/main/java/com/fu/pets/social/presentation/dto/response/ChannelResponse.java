package com.fu.pets.social.presentation.dto.response;

/**
 * REST response for a hall channel.
 */
public record ChannelResponse(
        String type,
        String species,
        String name,
        boolean defaultVisible,
        boolean subscribed) {
}
