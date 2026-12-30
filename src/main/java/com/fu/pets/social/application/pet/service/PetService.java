package com.fu.pets.social.application.pet.service;

import com.fu.pets.social.identity.application.port.out.RegionRepository;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.User;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.pet.PetAdminView;
import com.fu.pets.social.application.pet.PetView;
import com.fu.pets.social.application.pet.port.in.PetModeration;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.pet.port.in.PetUseCase;
import com.fu.pets.social.application.pet.port.out.PetRepository;
import com.fu.pets.social.domain.pet.Pet;
import com.fu.pets.social.domain.pet.PetDraft;
import com.fu.pets.social.domain.pet.PetStatus;
import com.fu.pets.social.domain.pet.Species;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.StringJoiner;

/**
 * Pet profile flows: create, list, view, edit, delete and switch. Ownership and the current-pet
 * guard are enforced here; the city coordinate falls back to the owner's region when not overridden.
 */
@Service
public class PetService implements PetUseCase, PetQuery, PetModeration {

    private final PetRepository petRepository;
    private final UserRepository userRepository;
    private final RegionRepository regionRepository;

    public PetService(PetRepository petRepository, UserRepository userRepository,
                      RegionRepository regionRepository) {
        this.petRepository = petRepository;
        this.userRepository = userRepository;
        this.regionRepository = regionRepository;
    }

    @Override
    @Transactional
    public PetView createPet(Long ownerId, PetDraft draft) {
        Pet pet = Pet.create(ownerId, draft);
        return toView(petRepository.save(pet), ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetView> listMyPets(Long ownerId) {
        return petRepository.findByOwnerId(ownerId).stream()
                .filter(pet -> !pet.isDeleted())
                .map(pet -> toView(pet, ownerId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PetView getPet(Long petId, Long viewerId) {
        Pet pet = requireVisible(petId, viewerId);
        return toView(pet, viewerId);
    }

    @Override
    @Transactional
    public PetView updatePet(Long ownerId, Long petId, PetDraft draft) {
        Pet pet = requireOwned(petId, ownerId);
        pet.edit(draft);
        return toView(petRepository.update(pet), ownerId);
    }

    @Override
    @Transactional
    public void deletePet(Long ownerId, Long petId, boolean current) {
        Pet pet = requireOwned(petId, ownerId);
        if (current) {
            throw new SocialException(SocialErrorCode.CURRENT_PET_IN_USE);
        }
        pet.markDeleted();
        petRepository.update(pet);
    }

    @Override
    @Transactional(readOnly = true)
    public PetView switchPet(Long ownerId, Long petId) {
        Pet pet = requireOwned(petId, ownerId);
        return toView(pet, ownerId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findOwnerId(Long petId) {
        return petRepository.findById(petId)
                .filter(pet -> !pet.isDeleted())
                .map(Pet::getOwnerId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findPetIdsBySpecies(String species) {
        Species parsed = parseSpecies(species);
        return petRepository.findBySpeciesAndStatus(parsed, PetStatus.NORMAL).stream()
                .map(Pet::getId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> filterNormalPetIds(Collection<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return List.of();
        }
        return petRepository.findByIdInAndStatus(petIds, PetStatus.NORMAL).stream()
                .map(Pet::getId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetAdminView> listAdminPets(String ownerKeyword, String region, String species, String breed) {
        Species speciesFilter = species == null ? null : parseSpecies(species);
        List<Pet> candidates = ownerKeyword == null || ownerKeyword.isBlank()
                ? petRepository.findAll()
                : petsOfOwnerKeyword(ownerKeyword);
        return candidates.stream()
                .filter(pet -> !pet.isDeleted())
                .filter(pet -> speciesFilter == null || pet.getSpecies() == speciesFilter)
                .filter(pet -> containsIgnoreCase(pet.getBreed(), breed))
                .filter(pet -> containsIgnoreCase(resolveCity(pet), region))
                .map(this::toAdminView)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> findPetIdsByOwnerKeyword(String keyword) {
        return petsOfOwnerKeyword(keyword).stream().map(Pet::getId).toList();
    }

    private List<Pet> petsOfOwnerKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        String trimmed = keyword.trim();
        return userRepository.findByUsername(trimmed)
                .or(() -> userRepository.findByPhone(trimmed))
                .map(user -> petRepository.findByOwnerId(user.getId()))
                .orElseGet(List::of);
    }

    private PetAdminView toAdminView(Pet pet) {
        User owner = userRepository.findById(pet.getOwnerId()).orElse(null);
        return new PetAdminView(
                pet.getId(),
                pet.getSpecies().name(),
                pet.getNickname(),
                pet.getAvatarUrl(),
                pet.getBreed(),
                pet.getBirthday(),
                pet.getGender() == null ? null : pet.getGender().name(),
                pet.getAlbum(),
                pet.getHobbies(),
                pet.getIntro(),
                pet.getNeuterVaccine(),
                pet.getWeight(),
                pet.getAdoption(),
                resolveCity(pet),
                pet.isFollowRequiresApproval(),
                pet.getStatus().name(),
                pet.getOwnerId(),
                owner == null ? null : owner.getUsername(),
                owner == null ? null : owner.getPhone(),
                pet.getCreatedAt(),
                pet.getUpdatedAt());
    }

    private boolean containsIgnoreCase(String value, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        if (value == null) {
            return false;
        }
        return value.toLowerCase(Locale.ROOT).contains(keyword.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    @Transactional
    public void takeOffline(Long petId) {
        Pet pet = petRepository.findById(petId)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        pet.markOffline();
        petRepository.update(pet);
    }

    private Species parseSpecies(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        try {
            return Species.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    private Pet requireOwned(Long petId, Long ownerId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (pet.isDeleted()) {
            throw new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND);
        }
        if (!pet.isOwnedBy(ownerId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
        return pet;
    }

    private Pet requireVisible(Long petId, Long viewerId) {
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (pet.isDeleted()) {
            throw new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND);
        }
        if (pet.getStatus() == PetStatus.OFFLINE && !pet.isOwnedBy(viewerId)) {
            throw new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND);
        }
        return pet;
    }

    private PetView toView(Pet pet, Long viewerId) {
        boolean owner = pet.isOwnedBy(viewerId);
        return new PetView(
                pet.getId(),
                pet.getSpecies().name(),
                pet.getNickname(),
                pet.getAvatarUrl(),
                pet.getBreed(),
                pet.getBirthday(),
                pet.getGender() == null ? null : pet.getGender().name(),
                pet.getAlbum(),
                pet.getHobbies(),
                pet.getIntro(),
                owner ? pet.getNeuterVaccine() : null,
                owner ? pet.getWeight() : null,
                owner ? pet.getAdoption() : null,
                resolveCity(pet),
                pet.isFollowRequiresApproval(),
                pet.getStatus().name(),
                pet.getCreatedAt(),
                pet.getUpdatedAt());
    }

    private String resolveCity(Pet pet) {
        if (pet.getCity() != null && !pet.getCity().isBlank()) {
            return pet.getCity();
        }
        User owner = userRepository.findById(pet.getOwnerId()).orElse(null);
        if (owner == null) {
            return null;
        }
        return joinRegionNames(owner.getProvinceCode(), owner.getCityCode(), owner.getDistrictCode());
    }

    private String joinRegionNames(String provinceCode, String cityCode, String districtCode) {
        List<String> codes = new ArrayList<>(3);
        addIfNotBlank(codes, provinceCode);
        addIfNotBlank(codes, cityCode);
        addIfNotBlank(codes, districtCode);
        if (codes.isEmpty()) {
            return null;
        }
        Map<String, String> names = regionRepository.findNamesByCodes(new HashSet<>(codes));
        StringJoiner joiner = new StringJoiner(" ");
        for (String code : codes) {
            String name = names.get(code);
            if (name != null) {
                joiner.add(name);
            }
        }
        return joiner.length() == 0 ? null : joiner.toString();
    }

    private void addIfNotBlank(List<String> codes, String code) {
        if (code != null && !code.isBlank()) {
            codes.add(code);
        }
    }
}
