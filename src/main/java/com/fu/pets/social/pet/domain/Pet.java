package com.fu.pets.social.pet.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Pet aggregate root. Holds the profile invariants: species / nickname / avatar are required, the
 * nickname and intro length limits, the album size limit and the image-format rule for avatar and
 * album URLs.
 */
public class Pet {

    private static final int NICKNAME_MAX = 20;
    private static final int INTRO_MAX = 200;
    private static final int ALBUM_MAX = 30;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "png", "webp");

    private Long id;
    private Long ownerId;
    private Species species;
    private String nickname;
    private String avatarUrl;
    private String breed;
    private Integer ageValue;
    private AgeUnit ageUnit;
    private Gender gender;
    private List<String> album = new ArrayList<>();
    private List<String> hobbies = new ArrayList<>();
    private String intro;
    private String neuterVaccine;
    private BigDecimal weight;
    private String adoption;
    private String city;
    private boolean followRequiresApproval;
    private PetStatus status = PetStatus.NORMAL;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Pet() {
    }

    public static Pet create(Long ownerId, PetDraft draft) {
        Pet pet = new Pet();
        pet.ownerId = ownerId;
        pet.apply(draft);
        pet.status = PetStatus.NORMAL;
        pet.createdAt = LocalDateTime.now();
        pet.updatedAt = pet.createdAt;
        return pet;
    }

    public void edit(PetDraft draft) {
        apply(draft);
        this.updatedAt = LocalDateTime.now();
    }

    public void markDeleted() {
        this.status = PetStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markOffline() {
        this.status = PetStatus.OFFLINE;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isDeleted() {
        return status == PetStatus.DELETED;
    }

    public boolean isOwnedBy(Long ownerId) {
        return ownerId != null && ownerId.equals(this.ownerId);
    }

    private void apply(PetDraft draft) {
        this.species = parseSpecies(draft.species());
        this.nickname = validateNickname(draft.nickname());
        this.avatarUrl = validateImageUrl(draft.avatarUrl(), true);
        this.breed = blankToNull(draft.breed());
        this.ageValue = draft.ageValue();
        this.ageUnit = parseEnum(draft.ageUnit(), AgeUnit.class);
        this.gender = parseEnum(draft.gender(), Gender.class);
        this.album = validateAlbum(draft.album());
        this.hobbies = draft.hobbies() == null ? List.of() : draft.hobbies();
        this.intro = validateIntro(draft.intro());
        this.neuterVaccine = blankToNull(draft.neuterVaccine());
        this.weight = draft.weight();
        this.adoption = blankToNull(draft.adoption());
        this.city = blankToNull(draft.city());
        this.followRequiresApproval = Boolean.TRUE.equals(draft.followRequiresApproval());
    }

    private Species parseSpecies(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.PET_PROFILE_REQUIRED);
        }
        return parseEnum(raw, Species.class);
    }

    private String validateNickname(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.PET_PROFILE_REQUIRED);
        }
        String nickname = raw.trim();
        if (nickname.length() > NICKNAME_MAX) {
            throw new SocialException(SocialErrorCode.NICKNAME_TOO_LONG);
        }
        return nickname;
    }

    private String validateIntro(String raw) {
        if (raw == null) {
            return null;
        }
        String intro = raw.trim();
        if (intro.isEmpty()) {
            return null;
        }
        if (intro.length() > INTRO_MAX) {
            throw new SocialException(SocialErrorCode.INTRO_TOO_LONG);
        }
        return intro;
    }

    private String validateImageUrl(String raw, boolean required) {
        if (raw == null || raw.isBlank()) {
            if (required) {
                throw new SocialException(SocialErrorCode.PET_PROFILE_REQUIRED);
            }
            return null;
        }
        String url = raw.trim();
        if (!IMAGE_EXTENSIONS.contains(extensionOf(url))) {
            throw new SocialException(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE);
        }
        return url;
    }

    private List<String> validateAlbum(List<String> album) {
        if (album == null) {
            return List.of();
        }
        List<String> cleaned = album.stream()
                .filter(url -> url != null && !url.isBlank())
                .toList();
        if (cleaned.size() > ALBUM_MAX) {
            throw new SocialException(SocialErrorCode.ALBUM_TOO_MANY);
        }
        List<String> result = new ArrayList<>(cleaned.size());
        for (String url : cleaned) {
            result.add(validateImageUrl(url, false));
        }
        return result;
    }

    private String extensionOf(String url) {
        int dot = url.lastIndexOf('.');
        if (dot < 0 || dot == url.length() - 1) {
            return null;
        }
        String afterDot = url.substring(dot + 1);
        int query = afterDot.indexOf('?');
        if (query >= 0) {
            afterDot = afterDot.substring(0, query);
        }
        return afterDot.toLowerCase(Locale.ROOT);
    }

    private <E extends Enum<E>> E parseEnum(String raw, Class<E> type) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public Species getSpecies() {
        return species;
    }

    public void setSpecies(Species species) {
        this.species = species;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getBreed() {
        return breed;
    }

    public void setBreed(String breed) {
        this.breed = breed;
    }

    public Integer getAgeValue() {
        return ageValue;
    }

    public void setAgeValue(Integer ageValue) {
        this.ageValue = ageValue;
    }

    public AgeUnit getAgeUnit() {
        return ageUnit;
    }

    public void setAgeUnit(AgeUnit ageUnit) {
        this.ageUnit = ageUnit;
    }

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public List<String> getAlbum() {
        return album;
    }

    public void setAlbum(List<String> album) {
        this.album = album;
    }

    public List<String> getHobbies() {
        return hobbies;
    }

    public void setHobbies(List<String> hobbies) {
        this.hobbies = hobbies;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getNeuterVaccine() {
        return neuterVaccine;
    }

    public void setNeuterVaccine(String neuterVaccine) {
        this.neuterVaccine = neuterVaccine;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public String getAdoption() {
        return adoption;
    }

    public void setAdoption(String adoption) {
        this.adoption = adoption;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public boolean isFollowRequiresApproval() {
        return followRequiresApproval;
    }

    public void setFollowRequiresApproval(boolean followRequiresApproval) {
        this.followRequiresApproval = followRequiresApproval;
    }

    public PetStatus getStatus() {
        return status;
    }

    public void setStatus(PetStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
