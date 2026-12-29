package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.walk.WalkMessageView;
import com.fu.pets.social.application.walk.WalkSignupView;
import com.fu.pets.social.application.walk.WalkView;
import com.fu.pets.social.application.walk.port.in.WalkUseCase;
import com.fu.pets.social.presentation.dto.request.CreateWalkRequest;
import com.fu.pets.social.presentation.dto.request.WalkCheckinRequest;
import com.fu.pets.social.presentation.dto.request.WalkMessageRequest;
import com.fu.pets.social.presentation.dto.request.WalkSignupRequest;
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
 * REST adapter for the walk flows. All endpoints require a valid access token; the acting pet is
 * carried in the request body and re-validated by the application layer.
 */
@RestController
@RequestMapping("/api/walks")
public class WalkController {

    private final WalkUseCase walkUseCase;

    public WalkController(WalkUseCase walkUseCase) {
        this.walkUseCase = walkUseCase;
    }

    @PostMapping
    public WalkView create(@RequestBody CreateWalkRequest request) {
        return walkUseCase.createWalk(currentUserId(), request.toCommand());
    }

    @GetMapping
    public List<WalkView> list() {
        return walkUseCase.listWalks();
    }

    @GetMapping("/{id}")
    public WalkView detail(@PathVariable Long id) {
        return walkUseCase.getWalk(id);
    }

    @PostMapping("/{id}/signups")
    public WalkSignupView signup(@PathVariable Long id, @RequestBody WalkSignupRequest request) {
        return walkUseCase.signup(currentUserId(), id, request.petId());
    }

    @PostMapping("/{id}/signups/{signupId}/confirm")
    public WalkView confirm(@PathVariable Long id, @PathVariable Long signupId) {
        return walkUseCase.confirmSignup(currentUserId(), id, signupId);
    }

    @DeleteMapping("/{id}/signups/{signupId}")
    public WalkView withdraw(@PathVariable Long id, @PathVariable Long signupId) {
        return walkUseCase.withdrawSignup(currentUserId(), id, signupId);
    }

    @PostMapping("/{id}/checkin")
    public WalkView checkin(@PathVariable Long id, @RequestBody WalkCheckinRequest request) {
        return walkUseCase.checkin(currentUserId(), id, request.petId());
    }

    @PostMapping("/{id}/cancel")
    public WalkView cancel(@PathVariable Long id) {
        return walkUseCase.cancel(currentUserId(), id);
    }

    @PostMapping("/{id}/messages")
    public WalkMessageView postMessage(@PathVariable Long id, @RequestBody WalkMessageRequest request) {
        return walkUseCase.postMessage(currentUserId(), id, request.petId(), request.content());
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
