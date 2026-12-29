package com.fu.pets.social.application.hall;

/**
 * Read model for a hall channel. Fixed channels (RECOMMEND / FOLLOW) carry {@code species = null}
 * and are always visible; species channels carry the canonical species name and are visible when
 * they match a pet the user owns ({@code defaultVisible}) or are subscribed ({@code subscribed}).
 */
public record ChannelView(
        String type,
        String species,
        String name,
        boolean defaultVisible,
        boolean subscribed) {
}
