package com.fu.pets.social.presentation;

import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.application.post.port.in.PostUseCase;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for the post flows. All endpoints require a valid access token; the acting pet is
 * carried in the request body and re-validated by the application layer.
 */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostUseCase postUseCase;

    public PostController(PostUseCase postUseCase) {
        this.postUseCase = postUseCase;
    }

    @PostMapping
    public PostResponse publish(@RequestBody CreatePostRequest request) {
        return PostResponse.from(postUseCase.publish(
                currentUserId(), request.petId(), request.text(), request.photos(), request.visibility()));
    }

    @GetMapping("/{id}")
    public PostResponse get(@PathVariable Long id) {
        return PostResponse.from(postUseCase.getPost(id));
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> comments(@PathVariable Long id) {
        return postUseCase.listComments(id).stream().map(CommentResponse::from).toList();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        postUseCase.deletePost(currentUserId(), id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/like")
    public LikeResponse like(@PathVariable Long id, @RequestBody LikeRequest request) {
        return LikeResponse.from(postUseCase.toggleLike(currentUserId(), request.petId(), id));
    }

    @PostMapping("/{id}/comments")
    public CommentResponse comment(@PathVariable Long id, @RequestBody CommentRequest request) {
        return CommentResponse.from(postUseCase.comment(currentUserId(), request.petId(), id, request.content()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
