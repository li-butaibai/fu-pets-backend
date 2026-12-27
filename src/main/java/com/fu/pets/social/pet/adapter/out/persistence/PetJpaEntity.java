package com.fu.pets.social.pet.adapter.out.persistence;

import com.fu.pets.social.pet.domain.AgeUnit;
import com.fu.pets.social.pet.domain.Gender;
import com.fu.pets.social.pet.domain.PetStatus;
import com.fu.pets.social.pet.domain.Species;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * JPA mirror of the {@code pet} table. The JSON columns {@code album} / {@code hobbies} are held as
 * strings here and (de)serialized by the persistence adapter.
 */
@Entity
@Table(name = "pet")
public class PetJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Species species;

    @Column(nullable = false, length = 20)
    private String nickname;

    @Column(name = "avatar_url", nullable = false, length = 255)
    private String avatarUrl;

    @Column(length = 50)
    private String breed;

    @Column(name = "age_value")
    private Integer ageValue;

    @Enumerated(EnumType.STRING)
    @Column(name = "age_unit", length = 10)
    private AgeUnit ageUnit;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Gender gender;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "album")
    private List<String> album;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "hobbies")
    private List<String> hobbies;

    @Column(length = 200)
    private String intro;

    @Column(name = "neuter_vaccine", length = 255)
    private String neuterVaccine;

    @Column(precision = 6, scale = 2)
    private BigDecimal weight;

    @Column(length = 255)
    private String adoption;

    @Column(length = 100)
    private String city;

    @Column(name = "follow_requires_approval", nullable = false)
    private boolean followRequiresApproval;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PetStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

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
