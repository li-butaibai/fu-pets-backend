package com.fu.pets.social.domain.walk;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Walk invitation aggregate root. Owns the 7-state lifecycle plus its child entities (signups,
 * messages, check-ins). State invariants live here: dog-only is enforced by the application layer
 * (species lives in the pet subdomain); capacity, the check-in window and the legal transitions are
 * domain facts. Time-sensitive decisions (future-time validation, check-in window, expiry, no-show)
 * take an explicit {@code now} so unit tests can control the clock.
 */
public class WalkInvitation {

    public static final int MAX_PETS = 100;
    private static final int DEFAULT_MAX_PETS = 2;

    private Long id;
    private Long initiatorPetId;
    private LocalDateTime dateTime;
    private String city;
    private String district;
    private String location;
    private String note;
    private Integer maxPets;
    private WalkStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<WalkSignup> signups = new ArrayList<>();
    private List<WalkMessage> messages = new ArrayList<>();
    private List<WalkCheckin> checkins = new ArrayList<>();

    public WalkInvitation() {
    }

    public static WalkInvitation create(Long initiatorPetId, LocalDateTime dateTime, String city,
                                        String district, String location, String note, Integer maxPets,
                                        LocalDateTime now) {
        if (initiatorPetId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        if (dateTime == null || isBlank(city) || isBlank(district) || isBlank(location)) {
            throw new SocialException(SocialErrorCode.WALK_REQUIRED_MISSING);
        }
        if (!dateTime.isAfter(now)) {
            throw new SocialException(SocialErrorCode.WALK_TIME_NOT_FUTURE);
        }
        int max = maxPets == null ? DEFAULT_MAX_PETS : maxPets;
        if (max > MAX_PETS) {
            throw new SocialException(SocialErrorCode.WALK_SCALE_LIMIT);
        }
        if (max < 1) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        WalkInvitation walk = new WalkInvitation();
        walk.initiatorPetId = initiatorPetId;
        walk.dateTime = dateTime;
        walk.city = city.trim();
        walk.district = district.trim();
        walk.location = location.trim();
        walk.note = blankToNull(note);
        walk.maxPets = max;
        walk.status = WalkStatus.RECRUITING;
        walk.createdAt = now;
        walk.updatedAt = now;
        return walk;
    }

    /**
     * A pet applies to join. Allowed while RECRUITING or PENDING_CONFIRM (multiple pets may apply
     * before the initiator confirms); idempotent for an already-active signup, reactivates a
     * WITHDRAWN signup, otherwise inserts a new SIGNED signup. Moves the walk to PENDING_CONFIRM.
     */
    public WalkSignup signup(Long petId) {
        requireStateIn(WalkStatus.RECRUITING, WalkStatus.PENDING_CONFIRM);
        Optional<WalkSignup> active = findActiveSignup(petId);
        if (active.isPresent()) {
            return active.get();
        }
        if (activeSignupCount() >= maxPets) {
            throw new SocialException(SocialErrorCode.WALK_FULL);
        }
        Optional<WalkSignup> withdrawn = signups.stream()
                .filter(s -> petId.equals(s.getPetId()) && s.getStatus() == WalkSignupStatus.WITHDRAWN)
                .findFirst();
        if (withdrawn.isPresent()) {
            WalkSignup signup = withdrawn.get();
            signup.reactivate();
            this.status = WalkStatus.PENDING_CONFIRM;
            this.updatedAt = LocalDateTime.now();
            return signup;
        }
        WalkSignup signup = WalkSignup.create(this.id, petId);
        signups.add(signup);
        this.status = WalkStatus.PENDING_CONFIRM;
        this.updatedAt = LocalDateTime.now();
        return signup;
    }

    public Optional<WalkSignup> findActiveSignup(Long petId) {
        return signups.stream()
                .filter(s -> petId.equals(s.getPetId()) && s.isActive())
                .findFirst();
    }

    /**
     * The initiator confirms one signup; the confirmed pet becomes a participant and the walk enters
     * SUCCESS (confirming further signups keeps it SUCCESS).
     */
    public void confirmSignup(Long signupId) {
        requireStateIn(WalkStatus.PENDING_CONFIRM, WalkStatus.SUCCESS);
        WalkSignup signup = requireSignup(signupId);
        signup.confirm();
        if (this.status == WalkStatus.PENDING_CONFIRM) {
            this.status = WalkStatus.SUCCESS;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * A participant withdraws before check-in. From PENDING_CONFIRM the walk returns to RECRUITING
     * only when no active signup remains; from SUCCESS any withdrawal breaks the group back to
     * RECRUITING.
     */
    public void withdrawSignup(Long signupId) {
        requireStateIn(WalkStatus.PENDING_CONFIRM, WalkStatus.SUCCESS);
        WalkSignup signup = requireSignup(signupId);
        if (isCheckedIn(signup.getPetId())) {
            throw new SocialException(SocialErrorCode.WALK_STATE_INVALID);
        }
        signup.withdraw();
        if (this.status == WalkStatus.SUCCESS || !hasActiveSignups()) {
            this.status = WalkStatus.RECRUITING;
        }
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * A participant (initiator or confirmed signup) checks in within the window. Once the initiator
     * and every confirmed signup have checked in, the walk is FULFILLED.
     */
    public void checkin(Long petId, LocalDateTime now) {
        requireState(WalkStatus.SUCCESS);
        if (!isParticipant(petId)) {
            throw new SocialException(SocialErrorCode.WALK_NOT_PARTICIPANT);
        }
        if (!isWithinWindow(now)) {
            throw new SocialException(SocialErrorCode.WALK_CHECKIN_WINDOW);
        }
        if (isCheckedIn(petId)) {
            return;
        }
        checkins.add(WalkCheckin.create(this.id, petId, now));
        if (allParticipantsCheckedIn()) {
            this.status = WalkStatus.FULFILLED;
        }
        this.updatedAt = now;
    }

    /** The initiator cancels at any time while the group is still open. */
    public void cancel() {
        requireStateIn(WalkStatus.RECRUITING, WalkStatus.PENDING_CONFIRM, WalkStatus.SUCCESS);
        this.status = WalkStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * RECRUITING / PENDING_CONFIRM expire once the activity time is reached without a formed group.
     *
     * @return true if the walk changed
     */
    public boolean expireIfTimedOut(LocalDateTime now) {
        if ((status == WalkStatus.RECRUITING || status == WalkStatus.PENDING_CONFIRM)
                && !now.isBefore(dateTime)) {
            this.status = WalkStatus.EXPIRED;
            this.updatedAt = now;
            return true;
        }
        return false;
    }

    /**
     * A SUCCESS group becomes NO_SHOW when the window closes without everyone having checked in.
     *
     * @return true if the walk changed
     */
    public boolean markNoShowIfWindowClosed(LocalDateTime now) {
        if (status == WalkStatus.SUCCESS && now.isAfter(dateTime.plusHours(1))) {
            this.status = WalkStatus.NO_SHOW;
            this.updatedAt = now;
            return true;
        }
        return false;
    }

    /** Any logged-in user may post under the walk; does not change state. */
    public void postMessage(Long petId, String content) {
        messages.add(WalkMessage.create(this.id, petId, content));
    }

    /** Moderation takes the walk OFFLINE (outside the 7-state lifecycle). */
    public void markOffline() {
        this.status = WalkStatus.OFFLINE;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isParticipant(Long petId) {
        if (petId.equals(initiatorPetId)) {
            return true;
        }
        return signups.stream().anyMatch(s -> s.isConfirmed() && petId.equals(s.getPetId()));
    }

    public boolean hasActiveSignups() {
        return signups.stream().anyMatch(WalkSignup::isActive);
    }

    public int activeSignupCount() {
        return (int) signups.stream().filter(WalkSignup::isActive).count();
    }

    public boolean isCheckedIn(Long petId) {
        return checkins.stream().anyMatch(c -> petId.equals(c.getPetId()));
    }

    private boolean allParticipantsCheckedIn() {
        if (!isCheckedIn(initiatorPetId)) {
            return false;
        }
        return signups.stream().filter(WalkSignup::isConfirmed)
                .allMatch(s -> isCheckedIn(s.getPetId()));
    }

    private boolean isWithinWindow(LocalDateTime now) {
        return !now.isBefore(dateTime.minusHours(1)) && !now.isAfter(dateTime.plusHours(1));
    }

    private WalkSignup requireSignup(Long signupId) {
        return signups.stream()
                .filter(s -> signupId.equals(s.getId()))
                .findFirst()
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private void requireState(WalkStatus expected) {
        if (this.status != expected) {
            throw new SocialException(SocialErrorCode.WALK_STATE_INVALID);
        }
    }

    private void requireStateIn(WalkStatus... allowed) {
        for (WalkStatus s : allowed) {
            if (this.status == s) {
                return;
            }
        }
        throw new SocialException(SocialErrorCode.WALK_STATE_INVALID);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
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

    public Long getInitiatorPetId() {
        return initiatorPetId;
    }

    public void setInitiatorPetId(Long initiatorPetId) {
        this.initiatorPetId = initiatorPetId;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Integer getMaxPets() {
        return maxPets;
    }

    public void setMaxPets(Integer maxPets) {
        this.maxPets = maxPets;
    }

    public WalkStatus getStatus() {
        return status;
    }

    public void setStatus(WalkStatus status) {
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

    public List<WalkSignup> getSignups() {
        return signups;
    }

    public void setSignups(List<WalkSignup> signups) {
        this.signups = signups == null ? new ArrayList<>() : new ArrayList<>(signups);
    }

    public List<WalkMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<WalkMessage> messages) {
        this.messages = messages == null ? new ArrayList<>() : new ArrayList<>(messages);
    }

    public List<WalkCheckin> getCheckins() {
        return checkins;
    }

    public void setCheckins(List<WalkCheckin> checkins) {
        this.checkins = checkins == null ? new ArrayList<>() : new ArrayList<>(checkins);
    }
}
