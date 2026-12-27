package com.fu.pets.social.post.domain;

/**
 * Distribution scope of a post: public, followers-only, or private. The value decides which feed the
 * post is distributed to (see hall subdomain).
 */
public enum Visibility {
    PUBLIC,
    FOLLOWERS,
    PRIVATE
}
