package com.fu.pets.social.application.admin.port.in;

import com.fu.pets.social.application.pet.PetAdminView;
import com.fu.pets.social.application.walk.WalkAdminView;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only admin query port: search / filter pets and walks. Every call is guarded by the admin
 * role (via {@code AdminGuard}), so a non-admin caller receives {@code 70001}.
 */
public interface AdminUseCase {

    List<PetAdminView> listPets(Long adminId, String ownerKeyword, String region, String species, String breed);

    List<WalkAdminView> listWalks(Long adminId, String keyword, String region, String initiatorKeyword,
                                  LocalDateTime from, LocalDateTime to, String status);
}
