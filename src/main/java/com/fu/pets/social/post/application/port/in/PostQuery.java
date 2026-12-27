package com.fu.pets.social.post.application.port.in;

import com.fu.pets.social.post.application.PostView;

import java.util.List;

/**
 * Read-only port used by other subdomains (the hall feeds) to list NORMAL posts authored by a set of
 * pets, filtered to the given visibility set and ordered by creation time descending. Visibility
 * strings are the canonical {@code Visibility} names (PUBLIC / FOLLOWERS / PRIVATE); an unknown value
 * is a bad-request failure.
 */
public interface PostQuery {

    List<PostView> listFeedPosts(List<Long> authorPetIds, List<String> visibilities);
}
