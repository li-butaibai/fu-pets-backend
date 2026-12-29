package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.hall.ChannelView;
import com.fu.pets.social.presentation.dto.response.ChannelResponse;

/**
 * Maps the hall channel read model to its REST response DTO. Stateless utility.
 */
public final class ChannelMapper {

    private ChannelMapper() {
    }

    public static ChannelResponse toResponse(ChannelView view) {
        return new ChannelResponse(
                view.type(),
                view.species(),
                view.name(),
                view.defaultVisible(),
                view.subscribed());
    }
}
