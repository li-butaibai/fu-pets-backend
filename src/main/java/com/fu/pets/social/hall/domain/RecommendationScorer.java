package com.fu.pets.social.hall.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Set;

/**
 * Pure domain service for the recommend feed: the interest / freshness / heat scoring and the
 * diversity reorder. Holds no framework or persistence dependencies, and {@code now} is supplied by
 * the caller so the rules stay deterministic under test.
 *
 * <p>Scoring (approved, do not change): Score = interest(0–50) + freshness(0–30) + heat(0–20).
 * Interest tiers are owned +30 / subscribed +15 / interaction +5, capped at 50. Freshness is 30
 * within 24h and halves every subsequent 24h bucket. Heat is {@code min(20, 4*ln(1+H))} with
 * {@code H = (likes + 4*comments) * e^(-0.15*days)}.</p>
 */
public final class RecommendationScorer {

    public static final int EXPLORE_PERCENT_NORMAL = 20;
    public static final int EXPLORE_PERCENT_COLD_START = 30;

    private static final int INTEREST_OWNED = 30;
    private static final int INTEREST_SUBSCRIBED = 15;
    private static final int INTEREST_INTERACTION = 5;
    private static final int INTEREST_MAX = 50;
    private static final double FRESHNESS_FULL = 30.0;
    private static final double HEAT_MAX = 20.0;
    private static final double HEAT_DECAY_PER_DAY = 0.15;
    private static final double HEAT_LOG_SCALE = 4.0;

    /**
     * Scores every candidate and returns them sorted by score descending (ties broken by ascending
     * post id), then applies the diversity reorder.
     */
    public List<RecommendationItem> scoreAndRank(
            List<RecommendationCandidate> candidates,
            InterestProfile profile,
            Set<String> mainSpecies,
            Set<Long> followedPetIds,
            LocalDateTime now,
            int explorePercent) {
        List<RecommendationItem> scored = candidates.stream()
                .map(candidate -> new RecommendationItem(
                        candidate.postId(),
                        candidate.authorPetId(),
                        candidate.authorSpecies(),
                        score(candidate, profile, now)))
                .sorted(Comparator.comparingDouble(RecommendationItem::score).reversed()
                        .thenComparing(RecommendationItem::postId))
                .toList();
        return reorder(scored, mainSpecies, followedPetIds, explorePercent);
    }

    public double score(RecommendationCandidate candidate, InterestProfile profile, LocalDateTime now) {
        return interestScore(candidate.authorSpecies(), profile)
                + freshnessScore(candidate.createdAt(), now)
                + heatScore(candidate.likeCount(), candidate.commentCount(), candidate.createdAt(), now);
    }

    public double interestScore(String authorSpecies, InterestProfile profile) {
        if (authorSpecies == null) {
            return 0;
        }
        int total = 0;
        if (profile.ownedSpecies().contains(authorSpecies)) {
            total += INTEREST_OWNED;
        }
        if (profile.subscribedSpecies().contains(authorSpecies)) {
            total += INTEREST_SUBSCRIBED;
        }
        if (profile.interactionSpecies().contains(authorSpecies)) {
            total += INTEREST_INTERACTION;
        }
        return Math.min(INTEREST_MAX, total);
    }

    public double freshnessScore(LocalDateTime createdAt, LocalDateTime now) {
        long hours = hoursSince(createdAt, now);
        long days = hours / 24;
        return FRESHNESS_FULL / Math.pow(2.0, days);
    }

    public double heatScore(int likeCount, int commentCount, LocalDateTime createdAt, LocalDateTime now) {
        double days = hoursSince(createdAt, now) / 24.0;
        double engagement = likeCount * 1.0 + commentCount * 4.0;
        double h = engagement * Math.exp(-HEAT_DECAY_PER_DAY * days);
        return Math.min(HEAT_MAX, HEAT_LOG_SCALE * Math.log(1.0 + h));
    }

    /**
     * Diversity reorder: keep the score ordering within the exploitation and exploration streams, but
     * force one exploration item every five items and keep at least {@code explorePercent} of the top
     * twenty as exploration. An item is exploration when its species is outside the main interest set
     * and its author is not followed. With an empty main interest (cold start) every item is
     * exploration and the reorder is a no-op.
     */
    public List<RecommendationItem> reorder(
            List<RecommendationItem> scored,
            Set<String> mainSpecies,
            Set<Long> followedPetIds,
            int explorePercent) {
        Deque<RecommendationItem> exploit = new ArrayDeque<>();
        Deque<RecommendationItem> explore = new ArrayDeque<>();
        for (RecommendationItem item : scored) {
            if (isExploration(item, mainSpecies, followedPetIds)) {
                explore.addLast(item);
            } else {
                exploit.addLast(item);
            }
        }

        int minExploreTop20 = (int) Math.ceil(20 * explorePercent / 100.0);
        List<RecommendationItem> result = new ArrayList<>(scored.size());
        int explorePlaced = 0;
        int sinceExplore = 0;
        int total = scored.size();

        for (int i = 0; i < total; i++) {
            boolean forceExplore = sinceExplore == 4;
            if (i < 20 && (20 - i) <= (minExploreTop20 - explorePlaced)) {
                forceExplore = true;
            }
            boolean takeExplore;
            if (explore.isEmpty()) {
                takeExplore = false;
            } else if (exploit.isEmpty()) {
                takeExplore = true;
            } else {
                takeExplore = forceExplore;
            }

            if (takeExplore) {
                result.add(explore.pollFirst());
                explorePlaced++;
                sinceExplore = 0;
            } else {
                result.add(exploit.pollFirst());
                sinceExplore++;
            }
        }
        return result;
    }

    private boolean isExploration(RecommendationItem item, Set<String> mainSpecies, Set<Long> followedPetIds) {
        boolean nonMainSpecies = !mainSpecies.contains(item.authorSpecies());
        boolean notFollowed = !followedPetIds.contains(item.authorPetId());
        return nonMainSpecies && notFollowed;
    }

    private static long hoursSince(LocalDateTime createdAt, LocalDateTime now) {
        if (createdAt == null) {
            return 0;
        }
        return Math.max(0, Duration.between(createdAt, now).toHours());
    }
}
