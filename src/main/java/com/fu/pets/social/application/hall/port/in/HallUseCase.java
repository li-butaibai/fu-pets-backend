package com.fu.pets.social.application.hall.port.in;

import com.fu.pets.social.application.hall.ChannelView;
import com.fu.pets.social.application.post.PostView;

import java.util.List;

/**
 * Inbound port for the hall flows: the channel list (fixed + species channels with visibility and
 * subscription flags), the follow feed and species feeds, and the account-level subscribe /
 * unsubscribe of species channels. The recommend feed scoring is delivered by S08, not here.
 */
public interface HallUseCase {

    List<ChannelView> listChannels(Long userId);

    List<PostView> followFeed(Long userId, Long petId);

    List<PostView> speciesFeed(String species, Long petId);

    /**
     * The account-level recommend feed: candidates scored by interest + freshness + heat and reordered
     * for diversity. See {@code RecommendationScorer} for the approved scoring rules.
     */
    List<PostView> recommendFeed(Long userId, Long petId);

    void subscribe(Long userId, String species);

    void unsubscribe(Long userId, String species);
}
