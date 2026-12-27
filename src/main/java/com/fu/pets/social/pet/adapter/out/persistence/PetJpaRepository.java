package com.fu.pets.social.pet.adapter.out.persistence;

import com.fu.pets.social.pet.domain.PetStatus;
import com.fu.pets.social.pet.domain.Species;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetJpaRepository extends JpaRepository<PetJpaEntity, Long> {

    List<PetJpaEntity> findAllByOrderByIdAsc();

    List<PetJpaEntity> findByOwnerIdOrderByIdAsc(Long ownerId);

    List<PetJpaEntity> findBySpeciesAndStatus(Species species, PetStatus status);
}
