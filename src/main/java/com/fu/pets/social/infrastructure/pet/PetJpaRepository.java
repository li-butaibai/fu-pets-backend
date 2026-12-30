package com.fu.pets.social.infrastructure.pet;

import com.fu.pets.social.domain.pet.PetStatus;
import com.fu.pets.social.domain.pet.Species;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PetJpaRepository extends JpaRepository<PetJpaEntity, Long> {

    List<PetJpaEntity> findAllByOrderByIdAsc();

    List<PetJpaEntity> findByOwnerIdOrderByIdAsc(Long ownerId);

    List<PetJpaEntity> findBySpeciesAndStatus(Species species, PetStatus status);

    List<PetJpaEntity> findByIdInAndStatus(Collection<Long> ids, PetStatus status);
}
