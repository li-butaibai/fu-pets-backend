package com.fu.pets.social.breed.adapter.out.persistence;

import com.fu.pets.social.breed.application.port.out.BreedRepository;
import com.fu.pets.social.breed.domain.Breed;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outbound adapter: adapts the breed master-data port to Spring Data JPA, ordered by seed order
 * (id ascending so the group order from {@code V7__seed_breed.sql} is preserved).
 */
@Component
public class BreedPersistenceAdapter implements BreedRepository {

    private final BreedJpaRepository jpaRepository;

    public BreedPersistenceAdapter(BreedJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public List<Breed> findBySpecies(String species) {
        List<BreedJpaEntity> entities = (species == null || species.isBlank())
                ? jpaRepository.findAllByOrderByIdAsc()
                : jpaRepository.findBySpeciesOrderByIdAsc(species);
        return entities.stream().map(this::toDomain).toList();
    }

    private Breed toDomain(BreedJpaEntity entity) {
        Breed breed = new Breed();
        breed.setId(entity.getId());
        breed.setSpecies(entity.getSpecies());
        breed.setGroupName(entity.getGroupName());
        breed.setName(entity.getName());
        breed.setAlias(entity.getAlias());
        breed.setPopularity(entity.getPopularity());
        return breed;
    }
}
