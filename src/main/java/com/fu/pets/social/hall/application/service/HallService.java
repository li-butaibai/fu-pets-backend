package com.fu.pets.social.hall.application.service;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.follow.application.port.in.FollowQuery;
import com.fu.pets.social.hall.application.ChannelView;
import com.fu.pets.social.hall.application.port.in.HallUseCase;
import com.fu.pets.social.hall.application.port.out.ChannelSubscriptionRepository;
import com.fu.pets.social.hall.domain.ChannelSubscription;
import com.fu.pets.social.hall.domain.SubscriptionStatus;
import com.fu.pets.social.pet.application.PetView;
import com.fu.pets.social.pet.application.port.in.PetQuery;
import com.fu.pets.social.pet.application.port.in.PetUseCase;
import com.fu.pets.social.pet.domain.Species;
import com.fu.pets.social.post.application.PostView;
import com.fu.pets.social.post.application.port.in.PostQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Hall flows: the channel list (fixed RECOMMEND / FOLLOW plus the species channels derived from the
 * pet species, annotated with defaultVisible / subscribed), the follow feed (PUBLIC + FOLLOWERS posts
 * of the pets the current pet follows), the species feed (PUBLIC posts of that species) and the
 * account-level subscribe / unsubscribe. Distribution filtering lives here: PRIVATE posts and
 * non-NORMAL posts never enter a feed.
 */
@Service
public class HallService implements HallUseCase {

    private static final String TYPE_RECOMMEND = "RECOMMEND";
    private static final String TYPE_FOLLOW = "FOLLOW";
    private static final String TYPE_SPECIES = "SPECIES";

    private final ChannelSubscriptionRepository channelSubscriptionRepository;
    private final PetQuery petQuery;
    private final PetUseCase petUseCase;
    private final FollowQuery followQuery;
    private final PostQuery postQuery;

    public HallService(ChannelSubscriptionRepository channelSubscriptionRepository,
                       PetQuery petQuery,
                       PetUseCase petUseCase,
                       FollowQuery followQuery,
                       PostQuery postQuery) {
        this.channelSubscriptionRepository = channelSubscriptionRepository;
        this.petQuery = petQuery;
        this.petUseCase = petUseCase;
        this.followQuery = followQuery;
        this.postQuery = postQuery;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelView> listChannels(Long userId) {
        List<ChannelView> channels = new ArrayList<>();
        channels.add(new ChannelView(TYPE_RECOMMEND, null, "推荐", true, false));
        channels.add(new ChannelView(TYPE_FOLLOW, null, "关注", true, false));

        Set<String> defaultSpecies = petUseCase.listMyPets(userId).stream()
                .map(PetView::species)
                .collect(Collectors.toSet());
        Set<String> subscribed = channelSubscriptionRepository
                .findByUserIdAndStatus(userId, SubscriptionStatus.SUBSCRIBED).stream()
                .map(ChannelSubscription::getSpecies)
                .collect(Collectors.toSet());

        for (Species species : Species.values()) {
            String name = species.name();
            channels.add(new ChannelView(TYPE_SPECIES, name, speciesName(species),
                    defaultSpecies.contains(name), subscribed.contains(name)));
        }
        return channels;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostView> followFeed(Long userId, Long petId) {
        requireOwnedPet(userId, petId);
        List<Long> followingIds = followQuery.listFollowingPetIds(petId);
        return postQuery.listFeedPosts(followingIds, List.of("PUBLIC", "FOLLOWERS"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostView> speciesFeed(String species) {
        String canonical = parseSpecies(species).name();
        List<Long> petIds = petQuery.findPetIdsBySpecies(canonical);
        return postQuery.listFeedPosts(petIds, List.of("PUBLIC"));
    }

    @Override
    @Transactional
    public void subscribe(Long userId, String species) {
        String canonical = parseSpecies(species).name();
        channelSubscriptionRepository.findByUserIdAndSpecies(userId, canonical)
                .ifPresentOrElse(
                        subscription -> {
                            subscription.subscribe();
                            channelSubscriptionRepository.save(subscription);
                        },
                        () -> channelSubscriptionRepository.save(ChannelSubscription.create(userId, canonical)));
    }

    @Override
    @Transactional
    public void unsubscribe(Long userId, String species) {
        String canonical = parseSpecies(species).name();
        channelSubscriptionRepository.findByUserIdAndSpecies(userId, canonical)
                .ifPresent(subscription -> {
                    subscription.unsubscribe();
                    channelSubscriptionRepository.save(subscription);
                });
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

    private String speciesName(Species species) {
        return switch (species) {
            case DOG -> "狗狗频道";
            case CAT -> "猫猫频道";
            case OTHER -> "其他宠物频道";
        };
    }
}
