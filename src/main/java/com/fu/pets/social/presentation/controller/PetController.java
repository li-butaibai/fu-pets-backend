package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.pet.port.in.PetUseCase;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.presentation.dto.request.PetRequest;
import com.fu.pets.social.presentation.dto.response.PetResponse;
import com.fu.pets.social.presentation.mapper.PetMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for pet profile management. All endpoints require a valid access token; ownership
 * and the current-pet guard are enforced by the application layer.
 */
@RestController
@RequestMapping("/api/pets")
public class PetController {

    private final PetUseCase petUseCase;

    public PetController(PetUseCase petUseCase) {
        this.petUseCase = petUseCase;
    }

    @PostMapping
    public PetResponse create(@RequestBody PetRequest request) {
        return PetMapper.toResponse(petUseCase.createPet(currentUserId(), request.toDraft()));
    }

    @GetMapping("/mine")
    public List<PetResponse> mine() {
        return petUseCase.listMyPets(currentUserId()).stream().map(PetMapper::toResponse).toList();
    }

    @GetMapping("/{id}")
    public PetResponse get(@PathVariable Long id) {
        return PetMapper.toResponse(petUseCase.getPet(id, currentUserId()));
    }

    @PutMapping("/{id}")
    public PetResponse update(@PathVariable Long id, @RequestBody PetRequest request) {
        return PetMapper.toResponse(petUseCase.updatePet(currentUserId(), id, request.toDraft()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @RequestParam(defaultValue = "false") boolean current) {
        petUseCase.deletePet(currentUserId(), id, current);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/switch")
    public PetResponse switchPet(@PathVariable Long id) {
        return PetMapper.toResponse(petUseCase.switchPet(currentUserId(), id));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
