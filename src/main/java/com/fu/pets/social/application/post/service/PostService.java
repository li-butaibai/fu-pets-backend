package com.fu.pets.social.application.post.service;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.port.in.BlockGuard;
import com.fu.pets.social.application.notification.port.in.NotificationWriter;
import com.fu.pets.social.application.follow.port.in.FollowQuery;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.post.CommentView;
import com.fu.pets.social.application.post.LikeView;
import com.fu.pets.social.application.post.PostView;
import com.fu.pets.social.application.post.port.in.PostModeration;
import com.fu.pets.social.application.post.port.in.PostQuery;
import com.fu.pets.social.application.post.port.in.PostUseCase;
import com.fu.pets.social.application.post.port.out.CommentRepository;
import com.fu.pets.social.application.post.port.out.PostLikeRepository;
import com.fu.pets.social.application.post.port.out.PostRepository;
import com.fu.pets.social.domain.post.Comment;
import com.fu.pets.social.domain.post.Post;
import com.fu.pets.social.domain.post.PostLike;
import com.fu.pets.social.domain.post.PostStatus;
import com.fu.pets.social.domain.post.Visibility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Post flows: publish, view, delete, like (idempotent toggle), comment and one-level reply. The
 * acting pet is re-validated against the current account, the block guard intercepts interactions
 * from blocked parties, and the decoupled notification writer notifies the post author's owner.
 */
@Service
public class PostService implements PostUseCase, PostQuery, PostModeration {

    private static final String REF_TYPE_POST = "POST";

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final PostLikeRepository postLikeRepository;
    private final PetQuery petQuery;
    private final FollowQuery followQuery;
    private final BlockGuard blockGuard;
    private final NotificationWriter notificationWriter;

    public PostService(PostRepository postRepository,
                       CommentRepository commentRepository,
                       PostLikeRepository postLikeRepository,
                       PetQuery petQuery,
                       FollowQuery followQuery,
                       BlockGuard blockGuard,
                       NotificationWriter notificationWriter) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.postLikeRepository = postLikeRepository;
        this.petQuery = petQuery;
        this.followQuery = followQuery;
        this.blockGuard = blockGuard;
        this.notificationWriter = notificationWriter;
    }

    @Override
    @Transactional
    public PostView publish(Long userId, Long authorPetId, String text, List<String> photos, String visibility) {
        requireOwnedPet(userId, authorPetId);
        Post post = Post.create(authorPetId, text, photos, visibility);
        return toView(postRepository.save(post));
    }

    @Override
    @Transactional(readOnly = true)
    public PostView getPost(Long postId, Long petId) {
        Post post = requireVisiblePost(postId);
        return toView(post, isLiked(postId, petId), isFollowed(post.getAuthorPetId(), petId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentView> listComments(Long postId) {
        requireVisiblePost(postId);
        return commentRepository.findByPostIdOrderByCreatedAtAsc(postId).stream()
                .map(this::toView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostView> listFeedPosts(List<Long> authorPetIds, List<String> visibilities) {
        if (authorPetIds == null || authorPetIds.isEmpty()) {
            return List.of();
        }
        List<Long> normalAuthorPetIds = petQuery.filterNormalPetIds(authorPetIds);
        if (normalAuthorPetIds.isEmpty()) {
            return List.of();
        }
        Set<Visibility> parsed = parseVisibilities(visibilities);
        return postRepository.findByAuthorPetIdInAndStatusAndVisibilityInOrderByCreatedAtDesc(
                        normalAuthorPetIds, PostStatus.NORMAL, parsed)
                .stream()
                .map(this::toView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Integer> commentCounts(List<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        return commentRepository.countByPostIdIn(postIds);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> listInteractedAuthorPetIds(List<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return List.of();
        }
        Collection<Long> interactedPostIds = new LinkedHashSet<>();
        interactedPostIds.addAll(postLikeRepository.findPostIdsByPetIdIn(petIds));
        interactedPostIds.addAll(commentRepository.findPostIdsByAuthorPetIdIn(petIds));
        if (interactedPostIds.isEmpty()) {
            return List.of();
        }
        return postRepository.findAuthorPetIdsByIdIn(interactedPostIds);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findOwnerAccountId(Long postId) {
        return postRepository.findById(postId)
                .filter(post -> !post.isDeleted())
                .flatMap(post -> petQuery.findOwnerId(post.getAuthorPetId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> listLikedPostIds(Long petId) {
        if (petId == null) {
            return List.of();
        }
        return postLikeRepository.findPostIdsByPetIdIn(List.of(petId));
    }

    @Override
    @Transactional
    public void takeOffline(Long postId) {
        Post post = postRepository.findById(postId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        post.markOffline();
        postRepository.update(post);
    }

    @Override
    @Transactional
    public void deletePost(Long userId, Long postId) {
        Post post = requirePost(postId);
        requireAuthorOwner(userId, post.getAuthorPetId());
        post.markDeleted();
        postRepository.update(post);
    }

    @Override
    @Transactional
    public LikeView toggleLike(Long userId, Long petId, Long postId) {
        requireOwnedPet(userId, petId);
        Post post = requireVisiblePost(postId);
        requireNotBlockedByAuthor(post, petId);
        if (postLikeRepository.exists(postId, petId)) {
            postLikeRepository.delete(postId, petId);
            post.decrementLikeCount();
            postRepository.update(post);
            return new LikeView(false, post.getLikeCount());
        }
        postLikeRepository.save(PostLike.create(postId, petId));
        post.incrementLikeCount();
        postRepository.update(post);
        notifyAuthor(post, userId, NotificationType.LIKED);
        return new LikeView(true, post.getLikeCount());
    }

    @Override
    @Transactional
    public CommentView comment(Long userId, Long petId, Long postId, String content) {
        requireOwnedPet(userId, petId);
        Post post = requireVisiblePost(postId);
        requireNotBlockedByAuthor(post, petId);
        Comment comment = Comment.create(postId, petId, null, content);
        CommentView view = toView(commentRepository.save(comment));
        notifyAuthor(post, userId, NotificationType.COMMENTED);
        return view;
    }

    @Override
    @Transactional
    public CommentView reply(Long userId, Long petId, Long commentId, String content) {
        requireOwnedPet(userId, petId);
        Comment parent = commentRepository.findById(commentId)
                .filter(comment -> !comment.isDeleted())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (parent.isReply()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Post post = requireVisiblePost(parent.getPostId());
        requireNotBlockedByAuthor(post, petId);
        Comment reply = Comment.create(post.getId(), petId, parent.getId(), content);
        CommentView view = toView(commentRepository.save(reply));
        notifyAuthor(post, userId, NotificationType.COMMENTED);
        return view;
    }

    @Override
    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .filter(c -> !c.isDeleted())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        requireAuthorOwner(userId, comment.getAuthorPetId());
        comment.markDeleted();
        commentRepository.update(comment);
    }

    private void requireOwnedPet(Long userId, Long petId) {
        if (petId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Long ownerId = petQuery.findOwnerId(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!ownerId.equals(userId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
    }

    private Post requirePost(Long postId) {
        return postRepository.findById(postId)
                .filter(post -> !post.isDeleted())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private Post requireVisiblePost(Long postId) {
        return postRepository.findById(postId)
                .filter(post -> !post.isDeleted() && post.getStatus() != PostStatus.OFFLINE)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private void requireAuthorOwner(Long userId, Long authorPetId) {
        Long ownerId = petQuery.findOwnerId(authorPetId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!ownerId.equals(userId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
    }

    private void requireNotBlockedByAuthor(Post post, Long petId) {
        Long authorOwnerId = petQuery.findOwnerId(post.getAuthorPetId())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        blockGuard.requireNotBlocked(authorOwnerId, petId);
    }

    private Set<Visibility> parseVisibilities(List<String> raw) {
        if (raw == null || raw.isEmpty()) {
            return EnumSet.noneOf(Visibility.class);
        }
        return raw.stream()
                .map(value -> {
                    if (value == null || value.isBlank()) {
                        throw new SocialException(SocialErrorCode.BAD_REQUEST);
                    }
                    try {
                        return Visibility.valueOf(value.trim().toUpperCase(Locale.ROOT));
                    } catch (IllegalArgumentException e) {
                        throw new SocialException(SocialErrorCode.BAD_REQUEST);
                    }
                })
                .collect(Collectors.toSet());
    }

    private void notifyAuthor(Post post, Long actorUserId, NotificationType type) {
        Long authorOwnerId = petQuery.findOwnerId(post.getAuthorPetId())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!authorOwnerId.equals(actorUserId)) {
            notificationWriter.write(authorOwnerId, type, REF_TYPE_POST, post.getId());
        }
    }

    private PostView toView(Post post) {
        return toView(post, false, false);
    }

    private PostView toView(Post post, boolean liked, boolean followed) {
        return new PostView(
                post.getId(),
                post.getAuthorPetId(),
                post.getText(),
                post.getPhotos(),
                post.getVisibility().name(),
                post.getStatus().name(),
                post.getLikeCount(),
                post.getCreatedAt(),
                post.getUpdatedAt(),
                liked,
                followed);
    }

    private boolean isLiked(Long postId, Long petId) {
        return petId != null && postLikeRepository.exists(postId, petId);
    }

    private boolean isFollowed(Long authorPetId, Long petId) {
        return petId != null && followQuery.listFollowingPetIds(petId).contains(authorPetId);
    }

    private CommentView toView(Comment comment) {
        return new CommentView(
                comment.getId(),
                comment.getPostId(),
                comment.getAuthorPetId(),
                comment.getParentId(),
                comment.getContent(),
                comment.getCreatedAt());
    }
}
