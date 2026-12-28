package com.fu.pets.social.pet;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.pet.domain.Pet;
import com.fu.pets.social.pet.domain.PetDraft;
import com.fu.pets.social.pet.domain.PetStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Pet aggregate: required fields, length limits, album size and image
 * format. Each failure branch maps to a stable social error code.
 */
class PetDomainTest {

    private static final long OWNER_ID = 2L;

    private PetDraft validDraft() {
        return new PetDraft(
                "DOG", "旺财", "/uploads/202612/a.png", "金毛",
                LocalDate.of(2023, 6, 15), "MALE",
                List.of("/uploads/202612/b.jpg"), List.of("游泳"),
                "乖巧", "已绝育", new BigDecimal("12.5"), "领养", null, false);
    }

    // T1 / AC2
    @Test
    void createRejectsMissingRequiredFields() {
        assertErrorCode(SocialErrorCode.PET_PROFILE_REQUIRED, () ->
                Pet.create(OWNER_ID, with(validDraft(), "species", null)));
        assertErrorCode(SocialErrorCode.PET_PROFILE_REQUIRED, () ->
                Pet.create(OWNER_ID, with(validDraft(), "nickname", "  ")));
        assertErrorCode(SocialErrorCode.PET_PROFILE_REQUIRED, () ->
                Pet.create(OWNER_ID, with(validDraft(), "avatarUrl", null)));
    }

    // T2 / AC3
    @Test
    void createRejectsInvalidFieldValues() {
        assertErrorCode(SocialErrorCode.NICKNAME_TOO_LONG, () ->
                Pet.create(OWNER_ID, with(validDraft(), "nickname", "旺".repeat(21))));
        assertErrorCode(SocialErrorCode.INTRO_TOO_LONG, () ->
                Pet.create(OWNER_ID, with(validDraft(), "intro", "介".repeat(201))));
        assertErrorCode(SocialErrorCode.ALBUM_TOO_MANY, () ->
                Pet.create(OWNER_ID, with(validDraft(), "album", albumOf(31))));
        assertErrorCode(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE, () ->
                Pet.create(OWNER_ID, with(validDraft(), "avatarUrl", "/uploads/202612/a.gif")));
        assertErrorCode(SocialErrorCode.UNSUPPORTED_IMAGE_TYPE, () ->
                Pet.create(OWNER_ID, with(validDraft(), "album", List.of("/uploads/202612/a.exe"))));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Pet.create(OWNER_ID, with(validDraft(), "species", "HORSE")));
    }

    // T3 / AC1
    @Test
    void createBuildsNormalPetWithNormalizedFields() {
        Pet pet = Pet.create(OWNER_ID, validDraft());

        assertThat(pet.getStatus()).isEqualTo(PetStatus.NORMAL);
        assertThat(pet.getOwnerId()).isEqualTo(OWNER_ID);
        assertThat(pet.getNickname()).isEqualTo("旺财");
        assertThat(pet.getSpecies().name()).isEqualTo("DOG");
        assertThat(pet.getAlbum()).containsExactly("/uploads/202612/b.jpg");
        assertThat(pet.getHobbies()).containsExactly("游泳");
        assertThat(pet.getBirthday()).isEqualTo(LocalDate.of(2023, 6, 15));
        assertThat(pet.getWeight()).isEqualByComparingTo(new BigDecimal("12.5"));
        assertThat(pet.getNeuterVaccine()).isEqualTo("已绝育");
        assertThat(pet.getAdoption()).isEqualTo("领养");
        assertThat(pet.getCity()).isNull();
        assertThat(pet.isFollowRequiresApproval()).isFalse();
        assertThat(pet.isOwnedBy(OWNER_ID)).isTrue();
        assertThat(pet.isOwnedBy(99L)).isFalse();
        assertThat(pet.isDeleted()).isFalse();
    }

    // 生日可选：未知时不填，领域接受 null
    @Test
    void createAllowsUnknownBirthday() {
        Pet pet = Pet.create(OWNER_ID, with(validDraft(), "birthday", null));
        assertThat(pet.getBirthday()).isNull();
    }

    @Test
    void editUpdatesFieldsAndRevalidates() {
        Pet pet = Pet.create(OWNER_ID, validDraft());
        pet.edit(with(validDraft(), "nickname", " 皮皮 "));

        assertThat(pet.getNickname()).isEqualTo("皮皮");

        assertErrorCode(SocialErrorCode.NICKNAME_TOO_LONG, () ->
                pet.edit(with(validDraft(), "nickname", "旺".repeat(21))));
    }

    // T4 / AC5
    @Test
    void markDeletedSetsTerminalStatus() {
        Pet pet = Pet.create(OWNER_ID, validDraft());
        pet.markDeleted();
        assertThat(pet.getStatus()).isEqualTo(PetStatus.DELETED);
        assertThat(pet.isDeleted()).isTrue();
    }

    // S10 / 举报下架 — moderation sets OFFLINE without deleting
    @Test
    void markOfflineSetsOfflineStatus() {
        Pet pet = Pet.create(OWNER_ID, validDraft());
        pet.markOffline();
        assertThat(pet.getStatus()).isEqualTo(PetStatus.OFFLINE);
        assertThat(pet.isDeleted()).isFalse();
    }

    private void assertErrorCode(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }

    private List<String> albumOf(int size) {
        return java.util.stream.IntStream.range(0, size)
                .mapToObj(i -> "/uploads/202612/photo" + i + ".png")
                .toList();
    }

    private PetDraft with(PetDraft base, String field, Object value) {
        return new PetDraft(
                field.equals("species") ? (String) value : base.species(),
                field.equals("nickname") ? (String) value : base.nickname(),
                field.equals("avatarUrl") ? (String) value : base.avatarUrl(),
                base.breed(),
                field.equals("birthday") ? (LocalDate) value : base.birthday(),
                base.gender(),
                field.equals("album") ? castList(value) : base.album(),
                base.hobbies(),
                field.equals("intro") ? (String) value : base.intro(),
                base.neuterVaccine(),
                base.weight(),
                base.adoption(),
                base.city(),
                base.followRequiresApproval());
    }

    @SuppressWarnings("unchecked")
    private List<String> castList(Object value) {
        return (List<String>) value;
    }
}
