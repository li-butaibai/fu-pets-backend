package com.fu.pets.social.post;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.post.domain.Comment;
import com.fu.pets.social.post.domain.Post;
import com.fu.pets.social.post.domain.PostLike;
import com.fu.pets.social.post.domain.PostStatus;
import com.fu.pets.social.post.domain.Visibility;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Post aggregate and its Comment / PostLike child entities: the publish
 * rule (text or photos, at most 9 photos, image URL extension), the visibility parsing, the like
 * counter transitions, and the comment length / reply rules mapped to stable social error codes.
 */
class PostDomainTest {

    private static final long AUTHOR_PET_ID = 10L;
    private static final long POST_ID = 100L;

    // T1 / AC1
    @Test
    void createWithTextOnlyDefaultsToPublic() {
        Post post = Post.create(AUTHOR_PET_ID, "  今天遛狗了  ", null, null);

        assertThat(post.getAuthorPetId()).isEqualTo(AUTHOR_PET_ID);
        assertThat(post.getText()).isEqualTo("今天遛狗了");
        assertThat(post.getPhotos()).isEmpty();
        assertThat(post.getVisibility()).isEqualTo(Visibility.PUBLIC);
        assertThat(post.getStatus()).isEqualTo(PostStatus.NORMAL);
        assertThat(post.getLikeCount()).isZero();
        assertThat(post.isDeleted()).isFalse();
    }

    // T2 / AC1
    @Test
    void createAcceptsPhotosAndVisibility() {
        Post post = Post.create(AUTHOR_PET_ID, null,
                List.of("/uploads/202612/a.jpg", "/uploads/202612/b.webp"), "followers");

        assertThat(post.getText()).isNull();
        assertThat(post.getPhotos()).containsExactly("/uploads/202612/a.jpg", "/uploads/202612/b.webp");
        assertThat(post.getVisibility()).isEqualTo(Visibility.FOLLOWERS);

        Post privatePost = Post.create(AUTHOR_PET_ID, "x", List.of(), "PRIVATE");
        assertThat(privatePost.getVisibility()).isEqualTo(Visibility.PRIVATE);
    }

    // T2 / AC1 + failure branches
    @Test
    void createRejectsMissingAuthorOrInvalidVisibility() {
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Post.create(null, "x", null, null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Post.create(AUTHOR_PET_ID, "x", null, "INVISIBLE"));
    }

    // T3 / AC2
    @Test
    void createEnforcesPublishValidation() {
        assertErrorCode(SocialErrorCode.POST_EMPTY, () ->
                Post.create(AUTHOR_PET_ID, "   ", List.of(), null));
        assertErrorCode(SocialErrorCode.POST_EMPTY, () ->
                Post.create(AUTHOR_PET_ID, null, null, null));

        List<String> ten = List.of(
                "/u/1.jpg", "/u/2.jpg", "/u/3.jpg", "/u/4.jpg", "/u/5.jpg",
                "/u/6.jpg", "/u/7.jpg", "/u/8.jpg", "/u/9.jpg", "/u/10.jpg");
        assertErrorCode(SocialErrorCode.POST_PHOTOS_TOO_MANY, () ->
                Post.create(AUTHOR_PET_ID, null, ten, null));

        assertErrorCode(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE, () ->
                Post.create(AUTHOR_PET_ID, "x", List.of("/u/1.gif"), null));
    }

    // T4 / AC3
    @Test
    void likeCounterIncrementsAndDecrements() {
        Post post = Post.create(AUTHOR_PET_ID, "x", null, null);

        post.incrementLikeCount();
        assertThat(post.getLikeCount()).isEqualTo(1);
        post.incrementLikeCount();
        assertThat(post.getLikeCount()).isEqualTo(2);

        post.decrementLikeCount();
        assertThat(post.getLikeCount()).isEqualTo(1);
        post.decrementLikeCount();
        assertThat(post.getLikeCount()).isZero();
    }

    // T4 / AC3 — the redundant counter must never go negative
    @Test
    void likeCounterRejectsUnderflow() {
        Post post = Post.create(AUTHOR_PET_ID, "x", null, null);
        IllegalStateException ex = catchThrowableOfType(post::decrementLikeCount, IllegalStateException.class);
        assertThat(ex).isNotNull();
    }

    // T5 / AC4
    @Test
    void commentValidatesContentLengthAndMarksDeleted() {
        Comment comment = Comment.create(POST_ID, AUTHOR_PET_ID, null, "  好看  ");
        assertThat(comment.getContent()).isEqualTo("好看");
        assertThat(comment.getParentId()).isNull();
        assertThat(comment.getPostId()).isEqualTo(POST_ID);

        Comment reply = Comment.create(POST_ID, AUTHOR_PET_ID, 101L, "回复");
        assertThat(reply.getParentId()).isEqualTo(101L);

        assertErrorCode(SocialErrorCode.COMMENT_TOO_LONG, () ->
                Comment.create(POST_ID, AUTHOR_PET_ID, null, "a".repeat(501)));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Comment.create(POST_ID, AUTHOR_PET_ID, null, "   "));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Comment.create(POST_ID, null, null, "x"));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Comment.create(null, AUTHOR_PET_ID, null, "x"));

        comment.markDeleted();
        assertThat(comment.isDeleted()).isTrue();
    }

    // T5 — PostLike idempotence row invariants
    @Test
    void postLikeRejectsMissingTargets() {
        PostLike like = PostLike.create(POST_ID, AUTHOR_PET_ID);
        assertThat(like.getPostId()).isEqualTo(POST_ID);
        assertThat(like.getPetId()).isEqualTo(AUTHOR_PET_ID);

        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> PostLike.create(null, AUTHOR_PET_ID));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> PostLike.create(POST_ID, null));
    }

    @Test
    void markDeletedSetsDeletedStatus() {
        Post post = Post.create(AUTHOR_PET_ID, "x", null, null);
        post.markDeleted();
        assertThat(post.getStatus()).isEqualTo(PostStatus.DELETED);
        assertThat(post.isDeleted()).isTrue();
    }

    // S10 / 举报下架 — moderation sets OFFLINE without deleting
    @Test
    void markOfflineSetsOfflineStatus() {
        Post post = Post.create(AUTHOR_PET_ID, "x", null, null);
        post.markOffline();
        assertThat(post.getStatus()).isEqualTo(PostStatus.OFFLINE);
        assertThat(post.isDeleted()).isFalse();
    }

    private void assertErrorCode(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
