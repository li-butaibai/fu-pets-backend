package com.fu.pets.social.infrastructure.breed;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BreedJpaRepository extends JpaRepository<BreedJpaEntity, Long> {

    List<BreedJpaEntity> findBySpeciesOrderByIdAsc(String species);

    List<BreedJpaEntity> findAllByOrderByIdAsc();
}
