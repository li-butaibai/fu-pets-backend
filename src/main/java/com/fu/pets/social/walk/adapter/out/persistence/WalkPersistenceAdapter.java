package com.fu.pets.social.walk.adapter.out.persistence;

import com.fu.pets.social.walk.application.port.out.WalkRepository;
import com.fu.pets.social.walk.domain.WalkCheckin;
import com.fu.pets.social.walk.domain.WalkInvitation;
import com.fu.pets.social.walk.domain.WalkMessage;
import com.fu.pets.social.walk.domain.WalkSignup;
import com.fu.pets.social.walk.domain.WalkSignupStatus;
import com.fu.pets.social.walk.domain.WalkStatus;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Outbound adapter: adapts the walk aggregate port to Spring Data JPA. {@link #findById} hydrates
 * the full aggregate (signups / messages / check-ins); the list and status-scoped scans return
 * invitation-level aggregates only.
 */
@Component
public class WalkPersistenceAdapter implements WalkRepository {

    private final WalkJpaRepository invitationRepository;
    private final WalkSignupJpaRepository signupRepository;
    private final WalkMessageJpaRepository messageRepository;
    private final WalkCheckinJpaRepository checkinRepository;

    public WalkPersistenceAdapter(WalkJpaRepository invitationRepository,
                                  WalkSignupJpaRepository signupRepository,
                                  WalkMessageJpaRepository messageRepository,
                                  WalkCheckinJpaRepository checkinRepository) {
        this.invitationRepository = invitationRepository;
        this.signupRepository = signupRepository;
        this.messageRepository = messageRepository;
        this.checkinRepository = checkinRepository;
    }

    @Override
    public WalkInvitation save(WalkInvitation walk) {
        return persist(walk);
    }

    @Override
    public WalkInvitation update(WalkInvitation walk) {
        return persist(walk);
    }

    @Override
    public Optional<WalkInvitation> findById(Long id) {
        Optional<WalkJpaEntity> entity = invitationRepository.findById(id);
        if (entity.isEmpty()) {
            return Optional.empty();
        }
        WalkInvitation walk = toDomain(entity.get());
        walk.setSignups(signupRepository.findByInvitationIdOrderByIdAsc(id).stream()
                .map(this::toSignupDomain).toList());
        walk.setMessages(messageRepository.findByInvitationIdOrderByIdAsc(id).stream()
                .map(this::toMessageDomain).toList());
        walk.setCheckins(checkinRepository.findByInvitationIdOrderByIdAsc(id).stream()
                .map(this::toCheckinDomain).toList());
        return Optional.of(walk);
    }

    @Override
    public List<WalkInvitation> findAll() {
        return invitationRepository.findAllByOrderByDateTimeAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<WalkInvitation> findByStatusIn(Collection<WalkStatus> statuses) {
        return invitationRepository.findByStatusIn(statuses).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<WalkInvitation> findByInitiatorPetIdIn(Collection<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return List.of();
        }
        return invitationRepository.findByInitiatorPetIdIn(petIds).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<WalkInvitation> findBySignupPetIdIn(Collection<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return List.of();
        }
        Set<Long> invitationIds = signupRepository.findByPetIdInAndStatusIn(petIds,
                        Set.of(WalkSignupStatus.SIGNED, WalkSignupStatus.CONFIRMED)).stream()
                .map(WalkSignupJpaEntity::getInvitationId)
                .collect(Collectors.toSet());
        if (invitationIds.isEmpty()) {
            return List.of();
        }
        return invitationRepository.findByIdIn(invitationIds).stream()
                .map(this::toDomain)
                .toList();
    }

    private WalkInvitation persist(WalkInvitation walk) {
        WalkJpaEntity saved = invitationRepository.save(toEntity(walk));
        walk.setId(saved.getId());
        Long invitationId = saved.getId();
        for (WalkSignup signup : walk.getSignups()) {
            signup.setInvitationId(invitationId);
            WalkSignupJpaEntity child = signupRepository.save(toSignupEntity(signup));
            signup.setId(child.getId());
        }
        for (WalkMessage message : walk.getMessages()) {
            message.setInvitationId(invitationId);
            WalkMessageJpaEntity child = messageRepository.save(toMessageEntity(message));
            message.setId(child.getId());
        }
        for (WalkCheckin checkin : walk.getCheckins()) {
            checkin.setInvitationId(invitationId);
            WalkCheckinJpaEntity child = checkinRepository.save(toCheckinEntity(checkin));
            checkin.setId(child.getId());
        }
        return walk;
    }

    private WalkInvitation toDomain(WalkJpaEntity entity) {
        WalkInvitation walk = new WalkInvitation();
        walk.setId(entity.getId());
        walk.setInitiatorPetId(entity.getInitiatorPetId());
        walk.setDateTime(entity.getDateTime());
        walk.setCity(entity.getCity());
        walk.setDistrict(entity.getDistrict());
        walk.setLocation(entity.getLocation());
        walk.setNote(entity.getNote());
        walk.setMaxPets(entity.getMaxPets());
        walk.setStatus(entity.getStatus());
        walk.setCreatedAt(entity.getCreatedAt());
        walk.setUpdatedAt(entity.getUpdatedAt());
        return walk;
    }

    private WalkSignup toSignupDomain(WalkSignupJpaEntity entity) {
        WalkSignup signup = new WalkSignup();
        signup.setId(entity.getId());
        signup.setInvitationId(entity.getInvitationId());
        signup.setPetId(entity.getPetId());
        signup.setStatus(entity.getStatus());
        signup.setCreatedAt(entity.getCreatedAt());
        signup.setUpdatedAt(entity.getUpdatedAt());
        return signup;
    }

    private WalkMessage toMessageDomain(WalkMessageJpaEntity entity) {
        WalkMessage message = new WalkMessage();
        message.setId(entity.getId());
        message.setInvitationId(entity.getInvitationId());
        message.setPetId(entity.getPetId());
        message.setContent(entity.getContent());
        message.setCreatedAt(entity.getCreatedAt());
        message.setUpdatedAt(entity.getUpdatedAt());
        return message;
    }

    private WalkCheckin toCheckinDomain(WalkCheckinJpaEntity entity) {
        WalkCheckin checkin = new WalkCheckin();
        checkin.setId(entity.getId());
        checkin.setInvitationId(entity.getInvitationId());
        checkin.setPetId(entity.getPetId());
        checkin.setCheckedInAt(entity.getCheckedInAt());
        return checkin;
    }

    private WalkJpaEntity toEntity(WalkInvitation walk) {
        WalkJpaEntity entity = new WalkJpaEntity();
        entity.setId(walk.getId());
        entity.setInitiatorPetId(walk.getInitiatorPetId());
        entity.setDateTime(walk.getDateTime());
        entity.setCity(walk.getCity());
        entity.setDistrict(walk.getDistrict());
        entity.setLocation(walk.getLocation());
        entity.setNote(walk.getNote());
        entity.setMaxPets(walk.getMaxPets());
        entity.setStatus(walk.getStatus());
        entity.setCreatedAt(walk.getCreatedAt());
        entity.setUpdatedAt(walk.getUpdatedAt());
        return entity;
    }

    private WalkSignupJpaEntity toSignupEntity(WalkSignup signup) {
        WalkSignupJpaEntity entity = new WalkSignupJpaEntity();
        entity.setId(signup.getId());
        entity.setInvitationId(signup.getInvitationId());
        entity.setPetId(signup.getPetId());
        entity.setStatus(signup.getStatus());
        entity.setCreatedAt(signup.getCreatedAt());
        entity.setUpdatedAt(signup.getUpdatedAt());
        return entity;
    }

    private WalkMessageJpaEntity toMessageEntity(WalkMessage message) {
        WalkMessageJpaEntity entity = new WalkMessageJpaEntity();
        entity.setId(message.getId());
        entity.setInvitationId(message.getInvitationId());
        entity.setPetId(message.getPetId());
        entity.setContent(message.getContent());
        entity.setCreatedAt(message.getCreatedAt());
        entity.setUpdatedAt(message.getUpdatedAt());
        return entity;
    }

    private WalkCheckinJpaEntity toCheckinEntity(WalkCheckin checkin) {
        WalkCheckinJpaEntity entity = new WalkCheckinJpaEntity();
        entity.setId(checkin.getId());
        entity.setInvitationId(checkin.getInvitationId());
        entity.setPetId(checkin.getPetId());
        entity.setCheckedInAt(checkin.getCheckedInAt());
        entity.setCreatedAt(checkin.getCheckedInAt());
        return entity;
    }
}
