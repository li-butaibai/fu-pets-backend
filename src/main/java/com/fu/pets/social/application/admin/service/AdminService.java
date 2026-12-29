package com.fu.pets.social.application.admin.service;

import com.fu.pets.social.application.admin.port.in.AdminUseCase;
import com.fu.pets.social.application.moderation.port.in.AdminGuard;
import com.fu.pets.social.application.pet.PetAdminView;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.walk.WalkAdminView;
import com.fu.pets.social.application.walk.port.in.WalkQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin read flows: enforce the admin role once at the boundary, then assemble the pet / walk search
 * and filter results through the pet and walk read ports.
 */
@Service
public class AdminService implements AdminUseCase {

    private final AdminGuard adminGuard;
    private final PetQuery petQuery;
    private final WalkQuery walkQuery;

    public AdminService(AdminGuard adminGuard, PetQuery petQuery, WalkQuery walkQuery) {
        this.adminGuard = adminGuard;
        this.petQuery = petQuery;
        this.walkQuery = walkQuery;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetAdminView> listPets(Long adminId, String ownerKeyword, String region, String species,
                                       String breed) {
        adminGuard.requireAdmin(adminId);
        return petQuery.listAdminPets(ownerKeyword, region, species, breed);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WalkAdminView> listWalks(Long adminId, String keyword, String region, String initiatorKeyword,
                                         LocalDateTime from, LocalDateTime to, String status) {
        adminGuard.requireAdmin(adminId);
        return walkQuery.listAdminWalks(keyword, region, initiatorKeyword, from, to, status);
    }
}
