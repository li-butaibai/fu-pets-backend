package com.fu.pets.social.pet.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetJpaRepository extends JpaRepository<PetJpaEntity, Long> {

    List<PetJpaEntity> findByOwnerIdOrderByIdAsc(Long ownerId);
}
