package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.hall.port.in.HallUseCase;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.presentation.dto.response.ChannelResponse;
import com.fu.pets.social.presentation.dto.response.PostResponse;
import com.fu.pets.social.presentation.mapper.ChannelMapper;
import com.fu.pets.social.presentation.mapper.PostMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for the hall flows. All endpoints require a valid access token (enforced by the
 * shared security config); the follow feed re-validates that the acting pet belongs to the current
 * account, and the account-level subscribe / unsubscribe uses the authenticated user id.
 */
@RestController
@RequestMapping("/api")
public class HallController {

    private final HallUseCase hallUseCase;

    public HallController(HallUseCase hallUseCase) {
        this.hallUseCase = hallUseCase;
    }

    @GetMapping("/channels")
    public List<ChannelResponse> channels() {
        return hallUseCase.listChannels(currentUserId()).stream().map(ChannelMapper::toResponse).toList();
    }

    @GetMapping("/feed/follow")
    public List<PostResponse> followFeed(@RequestParam Long petId) {
        return hallUseCase.followFeed(currentUserId(), petId).stream().map(PostMapper::toResponse).toList();
    }

    @GetMapping("/feed/channel/{species}")
    public List<PostResponse> speciesFeed(@PathVariable String species,
                                          @RequestParam(required = false) Long petId) {
        return hallUseCase.speciesFeed(species, petId).stream().map(PostMapper::toResponse).toList();
    }

    @GetMapping("/feed/recommend")
    public List<PostResponse> recommendFeed(@RequestParam(required = false) Long petId) {
        return hallUseCase.recommendFeed(currentUserId(), petId).stream().map(PostMapper::toResponse).toList();
    }

    @PostMapping("/channel-subscriptions/{species}")
    public ApiResponse<Void> subscribe(@PathVariable String species) {
        hallUseCase.subscribe(currentUserId(), species);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/channel-subscriptions/{species}")
    public ApiResponse<Void> unsubscribe(@PathVariable String species) {
        hallUseCase.unsubscribe(currentUserId(), species);
        return ApiResponse.ok(null);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
