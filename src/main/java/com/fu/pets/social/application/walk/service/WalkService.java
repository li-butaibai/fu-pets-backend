package com.fu.pets.social.application.walk.service;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.port.in.BlockGuard;
import com.fu.pets.social.application.notification.port.in.NotificationWriter;
import com.fu.pets.social.application.pet.PetView;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.pet.port.in.PetUseCase;
import com.fu.pets.social.application.walk.CreateWalkCommand;
import com.fu.pets.social.application.walk.WalkMessageView;
import com.fu.pets.social.application.walk.WalkSignupView;
import com.fu.pets.social.application.walk.WalkAdminView;
import com.fu.pets.social.application.walk.WalkView;
import com.fu.pets.social.application.walk.port.in.WalkModeration;
import com.fu.pets.social.application.walk.port.in.WalkQuery;
import com.fu.pets.social.application.walk.port.in.WalkUseCase;
import com.fu.pets.social.application.walk.port.out.WalkRepository;
import com.fu.pets.social.domain.walk.WalkCheckin;
import com.fu.pets.social.domain.walk.WalkInvitation;
import com.fu.pets.social.domain.walk.WalkMessage;
import com.fu.pets.social.domain.walk.WalkSignup;
import com.fu.pets.social.domain.walk.WalkStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Walk flows: create (dog-only), list / detail, signup, initiator confirm, participant withdraw,
 * window check-in, initiator cancel, message, and the scheduled expiry / no-show advance. The acting
 * pet is re-validated against the account; the block guard intercepts signups from pets the
 * initiator blocked; the decoupled notification writer notifies on signup / confirm / cancel /
 * withdraw.
 */
@Service
public class WalkService implements WalkUseCase, WalkModeration, WalkQuery {

    private static final String REF_TYPE_WALK = "WALK";

    private final WalkRepository walkRepository;
    private final PetQuery petQuery;
    private final PetUseCase petUseCase;
    private final BlockGuard blockGuard;
    private final NotificationWriter notificationWriter;

    public WalkService(WalkRepository walkRepository,
                       PetQuery petQuery,
                       PetUseCase petUseCase,
                       BlockGuard blockGuard,
                       NotificationWriter notificationWriter) {
        this.walkRepository = walkRepository;
        this.petQuery = petQuery;
        this.petUseCase = petUseCase;
        this.blockGuard = blockGuard;
        this.notificationWriter = notificationWriter;
    }

    @Override
    @Transactional
    public WalkView createWalk(Long userId, CreateWalkCommand command) {
        requireOwnedPet(userId, command.initiatorPetId());
        requireDog(command.initiatorPetId(), userId);
        WalkInvitation walk = WalkInvitation.create(
                command.initiatorPetId(),
                command.dateTime(),
                command.city(),
                command.district(),
                command.location(),
                command.note(),
                command.maxPets(),
                LocalDateTime.now());
        walkRepository.save(walk);
        return toSummary(walk);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WalkView> listWalks() {
        return walkRepository.findAll().stream()
                .filter(walk -> walk.getStatus() != WalkStatus.OFFLINE)
                .map(this::toSummary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WalkView getWalk(Long walkId) {
        return toDetail(requireVisibleWalk(walkId));
    }

    @Override
    @Transactional
    public WalkSignupView signup(Long userId, Long walkId, Long petId) {
        requireOwnedPet(userId, petId);
        WalkInvitation walk = requireWalk(walkId);
        Long initiatorOwnerId = requireOwner(walk.getInitiatorPetId());
        blockGuard.requireNotBlocked(initiatorOwnerId, petId);

        boolean alreadyActive = walk.findActiveSignup(petId).isPresent();
        WalkSignup signup = walk.signup(petId);
        walkRepository.update(walk);

        if (!alreadyActive) {
            notificationWriter.write(initiatorOwnerId, NotificationType.WALK_SIGNUP, REF_TYPE_WALK, walkId);
        }
        return toSignupView(signup);
    }

    @Override
    @Transactional
    public WalkView confirmSignup(Long userId, Long walkId, Long signupId) {
        WalkInvitation walk = requireWalk(walkId);
        requireInitiator(userId, walk);
        WalkSignup signup = requireSignup(walk, signupId);

        walk.confirmSignup(signupId);
        walkRepository.update(walk);

        Long signupOwnerId = requireOwner(signup.getPetId());
        notificationWriter.write(signupOwnerId, NotificationType.WALK_CONFIRM, REF_TYPE_WALK, walkId);
        return toSummary(walk);
    }

    @Override
    @Transactional
    public WalkView withdrawSignup(Long userId, Long walkId, Long signupId) {
        WalkInvitation walk = requireWalk(walkId);
        WalkSignup signup = requireSignup(walk, signupId);
        requireOwnerIs(userId, signup.getPetId(), SocialErrorCode.WALK_NOT_PARTICIPANT);

        walk.withdrawSignup(signupId);
        walkRepository.update(walk);

        Long initiatorOwnerId = requireOwner(walk.getInitiatorPetId());
        notificationWriter.write(initiatorOwnerId, NotificationType.WALK_WITHDRAW, REF_TYPE_WALK, walkId);
        return toSummary(walk);
    }

    @Override
    @Transactional
    public WalkView checkin(Long userId, Long walkId, Long petId) {
        requireOwnedPet(userId, petId);
        WalkInvitation walk = requireWalk(walkId);
        walk.checkin(petId, LocalDateTime.now());
        walkRepository.update(walk);
        return toSummary(walk);
    }

    @Override
    @Transactional
    public WalkView cancel(Long userId, Long walkId) {
        WalkInvitation walk = requireWalk(walkId);
        requireInitiator(userId, walk);
        walk.cancel();
        walkRepository.update(walk);
        notifyActiveSignupOwners(walk);
        return toSummary(walk);
    }

    @Override
    @Transactional
    public WalkMessageView postMessage(Long userId, Long walkId, Long petId, String content) {
        requireOwnedPet(userId, petId);
        WalkInvitation walk = requireWalk(walkId);
        walk.postMessage(petId, content);
        walkRepository.update(walk);
        WalkMessage message = walk.getMessages().get(walk.getMessages().size() - 1);
        return toMessageView(message);
    }

    @Override
    @Transactional
    public int advanceTimedStates(LocalDateTime now) {
        List<WalkInvitation> candidates = walkRepository.findByStatusIn(
                EnumSet.of(WalkStatus.RECRUITING, WalkStatus.PENDING_CONFIRM, WalkStatus.SUCCESS));
        int changed = 0;
        for (WalkInvitation walk : candidates) {
            boolean advanced = walk.expireIfTimedOut(now) || walk.markNoShowIfWindowClosed(now);
            if (advanced) {
                walkRepository.update(walk);
                changed++;
            }
        }
        return changed;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findOwnerAccountId(Long walkId) {
        return walkRepository.findById(walkId)
                .flatMap(walk -> petQuery.findOwnerId(walk.getInitiatorPetId()));
    }

    @Override
    @Transactional
    public void takeOffline(Long walkId) {
        WalkInvitation walk = requireWalk(walkId);
        walk.markOffline();
        walkRepository.update(walk);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WalkAdminView> listAdminWalks(String keyword, String region, String initiatorKeyword,
                                              LocalDateTime from, LocalDateTime to, String statusRaw) {
        WalkStatus statusFilter = parseWalkStatus(statusRaw);
        List<WalkInvitation> candidates;
        if (keyword != null && !keyword.isBlank()) {
            List<Long> petIds = petQuery.findPetIdsByOwnerKeyword(keyword);
            if (petIds.isEmpty()) {
                return List.of();
            }
            Map<Long, WalkInvitation> byId = new LinkedHashMap<>();
            walkRepository.findByInitiatorPetIdIn(petIds).forEach(w -> byId.putIfAbsent(w.getId(), w));
            walkRepository.findBySignupPetIdIn(petIds).forEach(w -> byId.putIfAbsent(w.getId(), w));
            candidates = new ArrayList<>(byId.values());
        } else {
            candidates = walkRepository.findAll();
        }
        Set<Long> initiatorPetIds = initiatorKeyword == null || initiatorKeyword.isBlank()
                ? Set.of()
                : new LinkedHashSet<>(petQuery.findPetIdsByOwnerKeyword(initiatorKeyword));
        return candidates.stream()
                .filter(w -> initiatorPetIds.isEmpty() || initiatorPetIds.contains(w.getInitiatorPetId()))
                .filter(w -> statusFilter == null || w.getStatus() == statusFilter)
                .filter(w -> matchesRegion(w.getCity(), w.getDistrict(), region))
                .filter(w -> (from == null || !w.getDateTime().isBefore(from))
                        && (to == null || !w.getDateTime().isAfter(to)))
                .map(this::toAdminView)
                .toList();
    }

    private WalkStatus parseWalkStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return WalkStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    private boolean matchesRegion(String city, String district, String region) {
        if (region == null || region.isBlank()) {
            return true;
        }
        String needle = region.trim().toLowerCase(Locale.ROOT);
        return (city != null && city.toLowerCase(Locale.ROOT).contains(needle))
                || (district != null && district.toLowerCase(Locale.ROOT).contains(needle));
    }

    private WalkAdminView toAdminView(WalkInvitation walk) {
        Long ownerId = petQuery.findOwnerId(walk.getInitiatorPetId()).orElse(null);
        return new WalkAdminView(
                walk.getId(),
                walk.getInitiatorPetId(),
                ownerId,
                walk.getDateTime(),
                walk.getCity(),
                walk.getDistrict(),
                walk.getLocation(),
                walk.getNote(),
                walk.getMaxPets(),
                walk.getStatus().name(),
                walk.getCreatedAt(),
                walk.getUpdatedAt());
    }

    private void notifyActiveSignupOwners(WalkInvitation walk) {
        Set<Long> ownerIds = new LinkedHashSet<>();
        for (WalkSignup signup : walk.getSignups()) {
            if (signup.isActive()) {
                petQuery.findOwnerId(signup.getPetId()).ifPresent(ownerIds::add);
            }
        }
        for (Long ownerId : ownerIds) {
            notificationWriter.write(ownerId, NotificationType.WALK_CANCEL, REF_TYPE_WALK, walk.getId());
        }
    }

    private WalkInvitation requireWalk(Long walkId) {
        return walkRepository.findById(walkId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private WalkInvitation requireVisibleWalk(Long walkId) {
        WalkInvitation walk = requireWalk(walkId);
        if (walk.getStatus() == WalkStatus.OFFLINE) {
            throw new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND);
        }
        return walk;
    }

    private WalkSignup requireSignup(WalkInvitation walk, Long signupId) {
        return walk.getSignups().stream()
                .filter(s -> signupId.equals(s.getId()))
                .findFirst()
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private void requireOwnedPet(Long userId, Long petId) {
        if (petId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        requireOwnerIs(userId, petId, SocialErrorCode.FORBIDDEN);
    }

    private void requireOwnerIs(Long userId, Long petId, SocialErrorCode errorCode) {
        Long ownerId = petQuery.findOwnerId(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!ownerId.equals(userId)) {
            throw new SocialException(errorCode);
        }
    }

    private Long requireOwner(Long petId) {
        return petQuery.findOwnerId(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private void requireDog(Long petId, Long userId) {
        PetView pet = petUseCase.getPet(petId, userId);
        if (!"DOG".equals(pet.species())) {
            throw new SocialException(SocialErrorCode.WALK_DOG_ONLY);
        }
    }

    private void requireInitiator(Long userId, WalkInvitation walk) {
        Long ownerId = requireOwner(walk.getInitiatorPetId());
        if (!ownerId.equals(userId)) {
            throw new SocialException(SocialErrorCode.WALK_NOT_INITIATOR);
        }
    }

    private WalkView toSummary(WalkInvitation walk) {
        return new WalkView(
                walk.getId(),
                walk.getInitiatorPetId(),
                walk.getDateTime(),
                walk.getCity(),
                walk.getDistrict(),
                walk.getLocation(),
                walk.getNote(),
                walk.getMaxPets(),
                walk.getStatus().name(),
                walk.activeSignupCount(),
                walk.getCreatedAt(),
                walk.getUpdatedAt(),
                null,
                null,
                null);
    }

    private WalkView toDetail(WalkInvitation walk) {
        return new WalkView(
                walk.getId(),
                walk.getInitiatorPetId(),
                walk.getDateTime(),
                walk.getCity(),
                walk.getDistrict(),
                walk.getLocation(),
                walk.getNote(),
                walk.getMaxPets(),
                walk.getStatus().name(),
                walk.activeSignupCount(),
                walk.getCreatedAt(),
                walk.getUpdatedAt(),
                walk.getSignups().stream().map(this::toSignupView).toList(),
                walk.getMessages().stream().map(this::toMessageView).toList(),
                walk.getCheckins().stream().map(WalkCheckin::getPetId).toList());
    }

    private WalkSignupView toSignupView(WalkSignup signup) {
        return new WalkSignupView(
                signup.getId(),
                signup.getPetId(),
                signup.getStatus().name(),
                signup.getCreatedAt());
    }

    private WalkMessageView toMessageView(WalkMessage message) {
        return new WalkMessageView(
                message.getId(),
                message.getPetId(),
                message.getContent(),
                message.getCreatedAt());
    }
}
