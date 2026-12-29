package com.fu.pets.social.application.post.port.in;

import com.fu.pets.social.application.post.CommentView;
import com.fu.pets.social.application.post.LikeView;
import com.fu.pets.social.application.post.PostView;

import java.util.List;

/**
 * Inbound port for the post flows: publish, view, delete, like (idempotent toggle), comment,
 * one-level reply and delete comment. Mutating operations are pet-scoped and re-validate that the
 * acting pet belongs to the current account.
 */
public interface PostUseCase {

    PostView publish(Long userId, Long authorPetId, String text, List<String> photos, String visibility);

    PostView getPost(Long postId, Long petId);

    /**
     * Non-deleted comments of a visible post (top-level comments and one-level replies), ordered by
     * creation time ascending. Fails with 10003 when the post is missing, deleted or offline.
     */
    List<CommentView> listComments(Long postId);

    void deletePost(Long userId, Long postId);

    LikeView toggleLike(Long userId, Long petId, Long postId);

    CommentView comment(Long userId, Long petId, Long postId, String content);

    CommentView reply(Long userId, Long petId, Long commentId, String content);

    void deleteComment(Long userId, Long commentId);
}
