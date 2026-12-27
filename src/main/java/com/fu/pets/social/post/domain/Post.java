package com.fu.pets.social.post.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Post aggregate root. Publish invariants: at least one of text / photos is present, at most nine
 * photos, and every photo URL carries a jpg/png/webp extension. {@code likeCount} is a redundant
 * counter maintained by the like/unlike transitions.
 */
public class Post {

    private static final int PHOTOS_MAX = 9;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "png", "webp");

    private Long id;
    private Long authorPetId;
    private String text;
    private List<String> photos = new ArrayList<>();
    private Visibility visibility;
    private PostStatus status = PostStatus.NORMAL;
    private int likeCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Post() {
    }

    public static Post create(Long authorPetId, String text, List<String> photos, String visibilityRaw) {
        if (authorPetId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Post post = new Post();
        post.authorPetId = authorPetId;
        post.text = blankToNull(text);
        post.photos = normalizePhotos(photos);
        if (post.text == null && post.photos.isEmpty()) {
            throw new SocialException(SocialErrorCode.POST_EMPTY);
        }
        post.visibility = parseVisibility(visibilityRaw);
        post.status = PostStatus.NORMAL;
        post.likeCount = 0;
        post.createdAt = LocalDateTime.now();
        post.updatedAt = post.createdAt;
        return post;
    }

    public void incrementLikeCount() {
        this.likeCount++;
    }

    public void decrementLikeCount() {
        if (this.likeCount <= 0) {
            throw new IllegalStateException("likeCount underflow");
        }
        this.likeCount--;
    }

    public void markDeleted() {
        this.status = PostStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markOffline() {
        this.status = PostStatus.OFFLINE;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isDeleted() {
        return status == PostStatus.DELETED;
    }

    public boolean isAuthoredBy(Long petId) {
        return petId != null && petId.equals(this.authorPetId);
    }

    private static List<String> normalizePhotos(List<String> photos) {
        if (photos == null) {
            return List.of();
        }
        List<String> cleaned = photos.stream()
                .filter(url -> url != null && !url.isBlank())
                .toList();
        if (cleaned.size() > PHOTOS_MAX) {
            throw new SocialException(SocialErrorCode.POST_PHOTOS_TOO_MANY);
        }
        List<String> result = new ArrayList<>(cleaned.size());
        for (String url : cleaned) {
            result.add(validateImageUrl(url));
        }
        return result;
    }

    private static String validateImageUrl(String raw) {
        String url = raw.trim();
        if (!IMAGE_EXTENSIONS.contains(extensionOf(url))) {
            throw new SocialException(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE);
        }
        return url;
    }

    private static String extensionOf(String url) {
        int dot = url.lastIndexOf('.');
        if (dot < 0 || dot == url.length() - 1) {
            return null;
        }
        String afterDot = url.substring(dot + 1);
        int query = afterDot.indexOf('?');
        if (query >= 0) {
            afterDot = afterDot.substring(0, query);
        }
        return afterDot.toLowerCase(Locale.ROOT);
    }

    private static Visibility parseVisibility(String raw) {
        if (raw == null || raw.isBlank()) {
            return Visibility.PUBLIC;
        }
        try {
            return Visibility.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAuthorPetId() {
        return authorPetId;
    }

    public void setAuthorPetId(Long authorPetId) {
        this.authorPetId = authorPetId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public List<String> getPhotos() {
        return photos;
    }

    public void setPhotos(List<String> photos) {
        this.photos = photos;
    }

    public Visibility getVisibility() {
        return visibility;
    }

    public void setVisibility(Visibility visibility) {
        this.visibility = visibility;
    }

    public PostStatus getStatus() {
        return status;
    }

    public void setStatus(PostStatus status) {
        this.status = status;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
