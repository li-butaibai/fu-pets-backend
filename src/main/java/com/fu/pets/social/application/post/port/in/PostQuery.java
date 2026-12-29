package com.fu.pets.social.application.post.port.in;

import com.fu.pets.social.application.post.PostView;

import java.util.List;
import java.util.Map;

/**
 * Read-only port used by other subdomains (the hall feeds) to list NORMAL posts authored by a set of
 * pets, filtered to the given visibility set and ordered by creation time descending. Visibility
 * strings are the canonical {@code Visibility} names (PUBLIC / FOLLOWERS / PRIVATE); an unknown value
 * is a bad-request failure. The recommend feed additionally reads per-post comment counts (for the
 * heat score) and the author pet ids of posts the given pets have liked or commented on (for the
 * interaction-history interest signal).
 */
public interface PostQuery {

    List<PostView> listFeedPosts(List<Long> authorPetIds, List<String> visibilities);

    /**
     * Number of non-deleted comments per post (top-level comments and one-level replies), keyed by
     * post id. Posts without comments are absent from the map.
     */
    Map<Long, Integer> commentCounts(List<Long> postIds);

    /**
     * Distinct author pet ids of the posts the given pets have liked or commented on (non-deleted
     * comments), used by the recommend interaction-history signal.
     */
    List<Long> listInteractedAuthorPetIds(List<Long> petIds);

    /**
     * Distinct post ids the given pet has liked, used to fill the per-current-pet {@code liked}
     * flag on feed and detail responses.
     */
    List<Long> listLikedPostIds(Long petId);
}
