package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.admin.port.in.AdminUseCase;
import com.fu.pets.social.application.pet.PetAdminView;
import com.fu.pets.social.application.walk.WalkAdminView;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST adapter for the admin read-only endpoints. The admin role check happens in the application
 * layer, so a non-admin caller receives {@code 70001}.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminUseCase adminUseCase;

    public AdminController(AdminUseCase adminUseCase) {
        this.adminUseCase = adminUseCase;
    }

    @GetMapping("/pets")
    public List<PetAdminView> listPets(@RequestParam(required = false) String ownerKeyword,
                                       @RequestParam(required = false) String region,
                                       @RequestParam(required = false) String species,
                                       @RequestParam(required = false) String breed) {
        return adminUseCase.listPets(currentUserId(), ownerKeyword, region, species, breed);
    }

    @GetMapping("/walks")
    public List<WalkAdminView> listWalks(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String region,
                                         @RequestParam(required = false) String initiator,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(required = false)
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                         @RequestParam(required = false)
                                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return adminUseCase.listWalks(currentUserId(), keyword, region, initiator, from, to, status);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
