package com.fu.pets.social.infrastructure.pet;

import com.fu.pets.social.application.pet.port.out.PetRepository;
import com.fu.pets.social.domain.pet.Pet;
import com.fu.pets.social.domain.pet.PetStatus;
import com.fu.pets.social.domain.pet.Species;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the pet aggregate port to Spring Data JPA. The JSON collections
 * {@code album} / {@code hobbies} are mapped natively by Hibernate (via {@code SqlTypes.JSON}).
 */
@Component
public class PetPersistenceAdapter implements PetRepository {

    private final PetJpaRepository petJpaRepository;

    public PetPersistenceAdapter(PetJpaRepository petJpaRepository) {
        this.petJpaRepository = petJpaRepository;
    }

    @Override
    public Pet save(Pet pet) {
        PetJpaEntity saved = petJpaRepository.save(toEntity(pet));
        pet.setId(saved.getId());
        return pet;
    }

    @Override
    public Pet update(Pet pet) {
        return toDomain(petJpaRepository.save(toEntity(pet)));
    }

    @Override
    public Optional<Pet> findById(Long id) {
        return petJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Pet> findAll() {
        return petJpaRepository.findAllByOrderByIdAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public List<Pet> findByOwnerId(Long ownerId) {
        return petJpaRepository.findByOwnerIdOrderByIdAsc(ownerId).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Pet> findBySpeciesAndStatus(Species species, PetStatus status) {
        return petJpaRepository.findBySpeciesAndStatus(species, status).stream().map(this::toDomain).toList();
    }

    @Override
    public List<Pet> findByIdInAndStatus(Collection<Long> ids, PetStatus status) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return petJpaRepository.findByIdInAndStatus(ids, status).stream().map(this::toDomain).toList();
    }

    private Pet toDomain(PetJpaEntity entity) {
        Pet pet = new Pet();
        pet.setId(entity.getId());
        pet.setOwnerId(entity.getOwnerId());
        pet.setSpecies(entity.getSpecies());
        pet.setNickname(entity.getNickname());
        pet.setAvatarUrl(entity.getAvatarUrl());
        pet.setBreed(entity.getBreed());
        pet.setBirthday(entity.getBirthday());
        pet.setGender(entity.getGender());
        pet.setAlbum(entity.getAlbum());
        pet.setHobbies(entity.getHobbies());
        pet.setIntro(entity.getIntro());
        pet.setNeuterVaccine(entity.getNeuterVaccine());
        pet.setWeight(entity.getWeight());
        pet.setAdoption(entity.getAdoption());
        pet.setCity(entity.getCity());
        pet.setFollowRequiresApproval(entity.isFollowRequiresApproval());
        pet.setStatus(entity.getStatus());
        pet.setCreatedAt(entity.getCreatedAt());
        pet.setUpdatedAt(entity.getUpdatedAt());
        return pet;
    }

    private PetJpaEntity toEntity(Pet pet) {
        PetJpaEntity entity = new PetJpaEntity();
        entity.setId(pet.getId());
        entity.setOwnerId(pet.getOwnerId());
        entity.setSpecies(pet.getSpecies());
        entity.setNickname(pet.getNickname());
        entity.setAvatarUrl(pet.getAvatarUrl());
        entity.setBreed(pet.getBreed());
        entity.setBirthday(pet.getBirthday());
        entity.setGender(pet.getGender());
        entity.setAlbum(pet.getAlbum());
        entity.setHobbies(pet.getHobbies());
        entity.setIntro(pet.getIntro());
        entity.setNeuterVaccine(pet.getNeuterVaccine());
        entity.setWeight(pet.getWeight());
        entity.setAdoption(pet.getAdoption());
        entity.setCity(pet.getCity());
        entity.setFollowRequiresApproval(pet.isFollowRequiresApproval());
        entity.setStatus(pet.getStatus());
        entity.setCreatedAt(pet.getCreatedAt());
        entity.setUpdatedAt(pet.getUpdatedAt());
        return entity;
    }
}
