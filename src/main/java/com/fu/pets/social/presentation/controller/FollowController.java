package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.follow.port.in.FollowUseCase;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.presentation.dto.request.FollowRequest;
import com.fu.pets.social.presentation.dto.response.FollowResponse;
import com.fu.pets.social.presentation.dto.response.FollowStatusResponse;
import com.fu.pets.social.presentation.dto.response.PetResponse;
import com.fu.pets.social.presentation.mapper.FollowMapper;
import com.fu.pets.social.presentation.mapper.PetMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for the follow flows. All endpoints require a valid access token; the acting pet is
 * carried in the request body (follow) or a query parameter (unfollow) and re-validated by the
 * application layer.
 */
@RestController
@RequestMapping("/api")
public class FollowController {

    private final FollowUseCase followUseCase;

    public FollowController(FollowUseCase followUseCase) {
        this.followUseCase = followUseCase;
    }

    @PostMapping("/pets/{id}/follow")
    public FollowResponse follow(@PathVariable Long id, @RequestBody FollowRequest request) {
        return FollowMapper.toResponse(followUseCase.follow(currentUserId(), request.petId(), id));
    }

    @DeleteMapping("/pets/{id}/follow")
    public ApiResponse<Void> unfollow(@PathVariable Long id, @RequestParam Long petId) {
        followUseCase.unfollow(currentUserId(), petId, id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/pets/{id}/followers")
    public List<PetResponse> followers(@PathVariable Long id) {
        return followUseCase.listFollowers(currentUserId(), id).stream().map(PetMapper::toResponse).toList();
    }

    @GetMapping("/pets/{id}/following")
    public List<PetResponse> following(@PathVariable Long id) {
        return followUseCase.listFollowing(currentUserId(), id).stream().map(PetMapper::toResponse).toList();
    }

    @GetMapping("/pets/{id}/follow-status")
    public FollowStatusResponse followStatus(@PathVariable Long id, @RequestParam Long petId) {
        return FollowMapper.toStatusResponse(followUseCase.getFollowStatus(currentUserId(), petId, id));
    }

    @PostMapping("/follow-requests/{id}/approve")
    public FollowResponse approve(@PathVariable Long id) {
        return FollowMapper.toResponse(followUseCase.approve(currentUserId(), id));
    }

    @PostMapping("/follow-requests/{id}/reject")
    public FollowResponse reject(@PathVariable Long id) {
        return FollowMapper.toResponse(followUseCase.reject(currentUserId(), id));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
