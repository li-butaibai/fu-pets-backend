package com.fu.pets.social.presentation;

import com.fu.pets.social.application.hall.ChannelView;

/**
 * REST response for a hall channel.
 */
public record ChannelResponse(
        String type,
        String species,
        String name,
        boolean defaultVisible,
        boolean subscribed) {

    public static ChannelResponse from(ChannelView view) {
        return new ChannelResponse(
                view.type(),
                view.species(),
                view.name(),
                view.defaultVisible(),
                view.subscribed());
    }
}
