package com.fu.pets.social.moderation.adapter.in.web;

import com.fu.pets.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.moderation.application.port.in.BlockUseCase;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for the two-level block flows. Both endpoints require a valid access token; the
 * blocker is the current account.
 */
@RestController
@RequestMapping("/api/blocks")
public class BlockController {

    private final BlockUseCase blockUseCase;

    public BlockController(BlockUseCase blockUseCase) {
        this.blockUseCase = blockUseCase;
    }

    @PostMapping
    public BlockResponse create(@RequestBody BlockRequest request) {
        return BlockResponse.from(blockUseCase.createBlock(currentUserId(), request.toCommand()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> revoke(@PathVariable Long id) {
        blockUseCase.revokeBlock(currentUserId(), id);
        return ApiResponse.ok(null);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
