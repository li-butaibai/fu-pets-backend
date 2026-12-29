package com.fu.pets.social.application.hall.service;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.follow.port.in.FollowQuery;
import com.fu.pets.social.application.hall.ChannelView;
import com.fu.pets.social.application.hall.port.in.HallUseCase;
import com.fu.pets.social.application.hall.port.out.ChannelSubscriptionRepository;
import com.fu.pets.social.domain.hall.ChannelSubscription;
import com.fu.pets.social.domain.hall.InterestProfile;
import com.fu.pets.social.domain.hall.RecommendationCandidate;
import com.fu.pets.social.domain.hall.RecommendationItem;
import com.fu.pets.social.domain.hall.RecommendationScorer;
import com.fu.pets.social.domain.hall.SubscriptionStatus;
import com.fu.pets.social.application.moderation.port.in.BlockGuard;
import com.fu.pets.social.application.pet.PetView;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.pet.port.in.PetUseCase;
import com.fu.pets.social.domain.pet.Species;
import com.fu.pets.social.application.post.PostView;
import com.fu.pets.social.application.post.port.in.PostQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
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
    private final BlockGuard blockGuard;
    private final RecommendationScorer recommendationScorer = new RecommendationScorer();

    public HallService(ChannelSubscriptionRepository channelSubscriptionRepository,
                       PetQuery petQuery,
                       PetUseCase petUseCase,
                       FollowQuery followQuery,
                       PostQuery postQuery,
                       BlockGuard blockGuard) {
        this.channelSubscriptionRepository = channelSubscriptionRepository;
        this.petQuery = petQuery;
        this.petUseCase = petUseCase;
        this.followQuery = followQuery;
        this.postQuery = postQuery;
        this.blockGuard = blockGuard;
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
        return enrich(postQuery.listFeedPosts(followingIds, List.of("PUBLIC", "FOLLOWERS")), petId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostView> speciesFeed(String species, Long petId) {
        String canonical = parseSpecies(species).name();
        List<Long> petIds = petQuery.findPetIdsBySpecies(canonical);
        return enrich(postQuery.listFeedPosts(petIds, List.of("PUBLIC")), petId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostView> recommendFeed(Long userId, Long petId) {
        // Account-level interest signals.
        List<PetView> myPets = petUseCase.listMyPets(userId);
        Set<String> ownedSpecies = myPets.stream().map(PetView::species).collect(Collectors.toSet());
        List<Long> ownedPetIds = myPets.stream().map(PetView::id).toList();
        Set<String> subscribedSpecies = channelSubscriptionRepository
                .findByUserIdAndStatus(userId, SubscriptionStatus.SUBSCRIBED).stream()
                .map(ChannelSubscription::getSpecies)
                .collect(Collectors.toSet());

        // Pets the user has followed across all owned pets (account-level "关注").
        Set<Long> followedPetIds = new LinkedHashSet<>();
        for (Long ownedPetId : ownedPetIds) {
            followedPetIds.addAll(followQuery.listFollowingPetIds(ownedPetId));
        }

        // All NORMAL pets per species; also used to resolve a pet id to its canonical species.
        Map<Long, String> speciesById = new HashMap<>();
        List<Long> allPetIds = new ArrayList<>();
        for (Species species : Species.values()) {
            List<Long> ids = petQuery.findPetIdsBySpecies(species.name());
            allPetIds.addAll(ids);
            for (Long id : ids) {
                speciesById.put(id, species.name());
            }
        }

        // Interaction history species = species of followed pets plus liked / commented post authors.
        Set<Long> interactedPetIds = new LinkedHashSet<>(followedPetIds);
        if (!ownedPetIds.isEmpty()) {
            interactedPetIds.addAll(postQuery.listInteractedAuthorPetIds(ownedPetIds));
        }
        Set<String> interactionSpecies = interactedPetIds.stream()
                .map(speciesById::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<PostView> posts = allPetIds.isEmpty()
                ? List.of()
                : postQuery.listFeedPosts(allPetIds, List.of("PUBLIC"));
        if (posts.isEmpty()) {
            return List.of();
        }

        Map<Long, Integer> commentCounts = postQuery.commentCounts(
                posts.stream().map(PostView::id).toList());

        List<RecommendationCandidate> candidates = new ArrayList<>();
        for (PostView post : posts) {
            if (blockGuard.isBlocked(userId, post.authorPetId())) {
                continue;
            }
            candidates.add(new RecommendationCandidate(
                    post.id(),
                    post.authorPetId(),
                    speciesById.get(post.authorPetId()),
                    post.likeCount(),
                    commentCounts.getOrDefault(post.id(), 0),
                    post.createdAt()));
        }

        InterestProfile profile = new InterestProfile(ownedSpecies, subscribedSpecies, interactionSpecies);
        Set<String> mainSpecies = mainInterestSpecies(ownedSpecies, subscribedSpecies, interactionSpecies);
        int explorePercent = profile.isEmpty()
                ? RecommendationScorer.EXPLORE_PERCENT_COLD_START
                : RecommendationScorer.EXPLORE_PERCENT_NORMAL;

        List<RecommendationItem> ranked = recommendationScorer.scoreAndRank(
                candidates, profile, mainSpecies, followedPetIds, LocalDateTime.now(), explorePercent);

        Map<Long, PostView> postById = posts.stream()
                .collect(Collectors.toMap(PostView::id, Function.identity()));
        List<PostView> result = new ArrayList<>(ranked.size());
        for (RecommendationItem item : ranked) {
            PostView view = postById.get(item.postId());
            if (view != null) {
                result.add(view);
            }
        }
        return enrich(result, petId);
    }

    private List<PostView> enrich(List<PostView> posts, Long petId) {
        if (petId == null || posts.isEmpty()) {
            return posts;
        }
        Set<Long> likedPostIds = new LinkedHashSet<>(postQuery.listLikedPostIds(petId));
        Set<Long> followedPetIds = new LinkedHashSet<>(followQuery.listFollowingPetIds(petId));
        return posts.stream()
                .map(post -> post.withInteraction(
                        likedPostIds.contains(post.id()),
                        followedPetIds.contains(post.authorPetId())))
                .toList();
    }

    private Set<String> mainInterestSpecies(Set<String> owned, Set<String> subscribed, Set<String> interaction) {
        if (!owned.isEmpty()) {
            return owned;
        }
        if (!subscribed.isEmpty()) {
            return subscribed;
        }
        return interaction;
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
            case BIRD -> "鸟类频道";
            case FISH -> "鱼类频道";
            case RABBIT -> "兔兔频道";
            case RODENT -> "鼠类频道";
            case TURTLE -> "乌龟频道";
            case REPTILE -> "爬宠频道";
            case AMPHIBIAN -> "两栖频道";
            case EXOTIC -> "异宠频道";
        };
    }
}
