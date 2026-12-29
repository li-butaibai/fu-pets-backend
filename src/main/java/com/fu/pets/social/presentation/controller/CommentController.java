package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.post.port.in.PostUseCase;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.presentation.dto.request.ReplyRequest;
import com.fu.pets.social.presentation.dto.response.CommentResponse;
import com.fu.pets.social.presentation.mapper.CommentMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for comment replies and comment deletion.
 */
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final PostUseCase postUseCase;

    public CommentController(PostUseCase postUseCase) {
        this.postUseCase = postUseCase;
    }

    @PostMapping("/{id}/reply")
    public CommentResponse reply(@PathVariable Long id, @RequestBody ReplyRequest request) {
        return CommentMapper.toResponse(postUseCase.reply(currentUserId(), request.petId(), id, request.content()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        postUseCase.deleteComment(currentUserId(), id);
        return ApiResponse.ok(null);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
