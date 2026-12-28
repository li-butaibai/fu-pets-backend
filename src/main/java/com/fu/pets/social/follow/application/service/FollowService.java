package com.fu.pets.social.follow.application.service;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.follow.application.FollowView;
import com.fu.pets.social.follow.application.port.in.FollowQuery;
import com.fu.pets.social.follow.application.port.in.FollowUseCase;
import com.fu.pets.social.follow.application.port.out.FollowRepository;
import com.fu.pets.social.follow.domain.Follow;
import com.fu.pets.social.follow.domain.FollowStatus;
import com.fu.pets.social.moderation.application.port.in.BlockGuard;
import com.fu.pets.social.notification.application.port.in.NotificationWriter;
import com.fu.pets.social.pet.application.PetView;
import com.fu.pets.social.pet.application.port.in.PetQuery;
import com.fu.pets.social.pet.application.port.in.PetUseCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Follow flows: direct follow (FOLLOWING) vs approval-gated follow (PENDING), approve / reject,
 * unfollow (or withdraw a pending request) and the following / followers lists keyed to the acting
 * pet. The acting pet is re-validated against the account, the block guard intercepts followers the
 * target owner blocked, and the decoupled notification writer notifies the target owner on
 * FOLLOWED / FOLLOW_REQUEST.
 */
@Service
public class FollowService implements FollowUseCase, FollowQuery {

    private static final String REF_TYPE_PET = "PET";
    private static final String REF_TYPE_FOLLOW_REQUEST = "FOLLOW_REQUEST";

    private final FollowRepository followRepository;
    private final PetQuery petQuery;
    private final PetUseCase petUseCase;
    private final BlockGuard blockGuard;
    private final NotificationWriter notificationWriter;

    public FollowService(FollowRepository followRepository,
                         PetQuery petQuery,
                         PetUseCase petUseCase,
                         BlockGuard blockGuard,
                         NotificationWriter notificationWriter) {
        this.followRepository = followRepository;
        this.petQuery = petQuery;
        this.petUseCase = petUseCase;
        this.blockGuard = blockGuard;
        this.notificationWriter = notificationWriter;
    }

    @Override
    @Transactional
    public FollowView follow(Long userId, Long followerPetId, Long targetPetId) {
        requireOwnedPet(userId, followerPetId);
        PetView target = petUseCase.getPet(targetPetId, userId);
        Long targetOwnerId = petQuery.findOwnerId(targetPetId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        blockGuard.requireNotBlocked(targetOwnerId, followerPetId);

        boolean requiresApproval = Boolean.TRUE.equals(target.followRequiresApproval());

        Follow follow;
        boolean notify;
        Optional<Follow> existing = followRepository.findByFollowerAndFollowing(followerPetId, targetPetId);
        if (existing.isPresent()) {
            Follow current = existing.get();
            if (current.isRejected()) {
                current.reapply(requiresApproval);
                follow = followRepository.update(current);
                notify = true;
            } else {
                follow = current;
                notify = false;
            }
        } else {
            follow = followRepository.save(Follow.create(followerPetId, targetPetId, requiresApproval));
            notify = true;
        }

        if (notify && !targetOwnerId.equals(userId)) {
            if (requiresApproval) {
                notificationWriter.write(targetOwnerId, NotificationType.FOLLOW_REQUEST,
                        REF_TYPE_FOLLOW_REQUEST, follow.getId());
            } else {
                notificationWriter.write(targetOwnerId, NotificationType.FOLLOWED,
                        REF_TYPE_PET, followerPetId);
            }
        }
        return toView(follow);
    }

    @Override
    @Transactional
    public void unfollow(Long userId, Long followerPetId, Long targetPetId) {
        requireOwnedPet(userId, followerPetId);
        Follow follow = followRepository.findByFollowerAndFollowing(followerPetId, targetPetId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        followRepository.deleteById(follow.getId());
    }

    @Override
    @Transactional
    public FollowView approve(Long userId, Long followRequestId) {
        Follow follow = requireRequest(followRequestId);
        requireFollowingOwner(userId, follow);
        follow.approve();
        return toView(followRepository.update(follow));
    }

    @Override
    @Transactional
    public FollowView reject(Long userId, Long followRequestId) {
        Follow follow = requireRequest(followRequestId);
        requireFollowingOwner(userId, follow);
        follow.reject();
        return toView(followRepository.update(follow));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetView> listFollowing(Long userId, Long petId) {
        requireOwnedPet(userId, petId);
        return followRepository.findByFollowerAndStatus(petId, FollowStatus.FOLLOWING).stream()
                .map(follow -> petUseCase.getPet(follow.getFollowingPetId(), userId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> listFollowingPetIds(Long petId) {
        return followRepository.findByFollowerAndStatus(petId, FollowStatus.FOLLOWING).stream()
                .map(Follow::getFollowingPetId)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PetView> listFollowers(Long userId, Long petId) {
        requireOwnedPet(userId, petId);
        return followRepository.findByFollowingAndStatus(petId, FollowStatus.FOLLOWING).stream()
                .map(follow -> petUseCase.getPet(follow.getFollowerPetId(), userId))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FollowStatus getFollowStatus(Long userId, Long currentPetId, Long targetPetId) {
        requireOwnedPet(userId, currentPetId);
        return followRepository.findByFollowerAndFollowing(currentPetId, targetPetId)
                .map(Follow::getStatus)
                .orElse(null);
    }

    private void requireOwnedPet(Long userId, Long petId) {
        if (petId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Long ownerId = petQuery.findOwnerId(petId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!ownerId.equals(userId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
    }

    private Follow requireRequest(Long followRequestId) {
        return followRepository.findById(followRequestId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
    }

    private void requireFollowingOwner(Long userId, Follow follow) {
        Long ownerId = petQuery.findOwnerId(follow.getFollowingPetId())
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!ownerId.equals(userId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
    }

    private FollowView toView(Follow follow) {
        return new FollowView(
                follow.getId(),
                follow.getFollowerPetId(),
                follow.getFollowingPetId(),
                follow.getStatus().name(),
                follow.getCreatedAt(),
                follow.getUpdatedAt());
    }
}
