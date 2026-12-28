package com.fu.pets.social.hall;

import com.fu.pets.social.domain.hall.InterestProfile;
import com.fu.pets.social.domain.hall.RecommendationCandidate;
import com.fu.pets.social.domain.hall.RecommendationItem;
import com.fu.pets.social.domain.hall.RecommendationScorer;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit coverage for the pure recommendation scorer: the three interest tiers (owned +30, subscribed
 * +15, interaction +5, capped at 50), the 24h-halving freshness, the CES heat with time decay and the
 * log normalization, and the diversity reorder invariants (one exploration item per five, >=20%
 * exploration in the top twenty, cold-start no-op).
 */
class RecommendationScorerTest {

    private final RecommendationScorer scorer = new RecommendationScorer();
    private final LocalDateTime now = LocalDateTime.of(2026, 12, 28, 12, 0, 0);

    private static InterestProfile profile(String owned, String subscribed, String interaction) {
        return new InterestProfile(Set.of(owned), Set.of(subscribed), Set.of(interaction));
    }

    // ---- interest score ----

    @Test
    void interestOwnedSpeciesScoresThirty() {
        InterestProfile p = new InterestProfile(Set.of("DOG"), Set.of(), Set.of());
        assertEquals(30.0, scorer.interestScore("DOG", p));
        assertEquals(0.0, scorer.interestScore("CAT", p));
    }

    @Test
    void interestSubscribedAndInteractionStackAndCapAtFifty() {
        InterestProfile p = new InterestProfile(Set.of("DOG"), Set.of("CAT"), Set.of("CAT"));
        assertEquals(30.0, scorer.interestScore("DOG", p));
        assertEquals(20.0, scorer.interestScore("CAT", p));
        assertEquals(0.0, scorer.interestScore("OTHER", p));

        InterestProfile all = new InterestProfile(Set.of("DOG"), Set.of("DOG"), Set.of("DOG"));
        assertEquals(50.0, scorer.interestScore("DOG", all));
    }

    @Test
    void interestUnknownSpeciesScoresZero() {
        InterestProfile p = new InterestProfile(Set.of("DOG"), Set.of("CAT"), Set.of("OTHER"));
        assertEquals(0.0, scorer.interestScore(null, p));
    }

    // ---- freshness score ----

    @Test
    void freshnessIsThirtyWithinTwentyFourHoursAndHalvesEachDay() {
        assertEquals(30.0, scorer.freshnessScore(now, now));
        assertEquals(30.0, scorer.freshnessScore(now.minusHours(23), now));
        assertEquals(15.0, scorer.freshnessScore(now.minusHours(24), now));
        assertEquals(15.0, scorer.freshnessScore(now.minusHours(25), now));
        assertEquals(7.5, scorer.freshnessScore(now.minusHours(48), now));
        assertEquals(3.75, scorer.freshnessScore(now.minusHours(72), now));
    }

    // ---- heat score ----

    @Test
    void heatIsZeroWithoutEngagement() {
        assertEquals(0.0, scorer.heatScore(0, 0, now, now));
    }

    @Test
    void heatUsesLikeAndCommentWeightsWithLogNormalization() {
        assertEquals(4.0 * Math.log(2.0), scorer.heatScore(1, 0, now, now), 1e-9);
        assertEquals(4.0 * Math.log(5.0), scorer.heatScore(0, 1, now, now), 1e-9);
    }

    @Test
    void heatCapsAtTwenty() {
        assertEquals(20.0, scorer.heatScore(10_000_000, 0, now, now));
    }

    @Test
    void heatDecaysOverTime() {
        double fresh = scorer.heatScore(1, 0, now, now);
        double oneDay = scorer.heatScore(1, 0, now.minusHours(24), now);
        assertTrue(oneDay < fresh);
        assertTrue(oneDay > 0);
    }

    // ---- score composition ----

    @Test
    void scoreAndRankOrdersByScoreDescending() {
        RecommendationCandidate owned = new RecommendationCandidate(1L, 11L, "DOG", 0, 0, now);
        RecommendationCandidate other = new RecommendationCandidate(2L, 12L, "CAT", 0, 0, now);
        InterestProfile p = new InterestProfile(Set.of("DOG"), Set.of(), Set.of());

        List<RecommendationItem> result = scorer.scoreAndRank(
                List.of(other, owned), p, Set.of("DOG"), Set.of(), now, 20);

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).postId());
        assertEquals(2L, result.get(1).postId());
        assertTrue(result.get(0).score() > result.get(1).score());
    }

    // ---- diversity reorder ----

    private RecommendationItem item(long postId, long authorPetId, String species, double score) {
        return new RecommendationItem(postId, authorPetId, species, score);
    }

    @Test
    void reorderForcesExplorationEveryFive() {
        List<RecommendationItem> scored = List.of(
                item(1, 101, "DOG", 100), item(2, 102, "DOG", 99),
                item(3, 103, "DOG", 98), item(4, 104, "DOG", 97),
                item(5, 105, "DOG", 96), item(6, 106, "DOG", 95),
                item(201, 201, "CAT", 90), item(202, 202, "CAT", 89));

        List<RecommendationItem> result = scorer.reorder(scored, Set.of("DOG"), Set.of(), 20);

        assertEquals(List.of(1L, 2L, 3L, 4L, 201L, 5L, 6L, 202L),
                result.stream().map(RecommendationItem::postId).toList());
    }

    @Test
    void reorderKeepsTwentyPercentExplorationInTopTwenty() {
        List<RecommendationItem> scored = new java.util.ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            scored.add(item(i, 100L + i, "DOG", 1000 - i));
        }
        for (int i = 1; i <= 5; i++) {
            scored.add(item(200L + i, 200L + i, "CAT", 500 - i));
        }

        List<RecommendationItem> result = scorer.reorder(scored, Set.of("DOG"), Set.of(), 20);

        long exploreInTop20 = result.stream()
                .limit(20)
                .filter(it -> "CAT".equals(it.authorSpecies()))
                .count();
        assertEquals(4, exploreInTop20);
    }

    @Test
    void followedPetIsNotExplorationEvenIfSpeciesIsDifferent() {
        List<RecommendationItem> scored = List.of(
                item(1, 101, "DOG", 100), item(2, 102, "DOG", 99),
                item(3, 103, "DOG", 98), item(4, 104, "DOG", 97),
                item(5, 105, "CAT", 96),   // followed -> exploit
                item(6, 106, "CAT", 95));  // not followed -> explore

        List<RecommendationItem> result = scorer.reorder(scored, Set.of("DOG"), Set.of(105L), 20);

        // The only exploration item is author 106; it is forced into the fifth slot, while the
        // followed CAT post (author 105) stays in the exploit stream.
        assertEquals(106L, result.get(4).authorPetId());
        assertEquals(105L, result.get(5).authorPetId());
    }

    @Test
    void coldStartReorderIsANoOp() {
        List<RecommendationItem> scored = List.of(
                item(1, 101, "DOG", 80), item(2, 102, "CAT", 70), item(3, 103, "OTHER", 60));

        List<RecommendationItem> result = scorer.reorder(scored, Set.of(), Set.of(), 30);

        assertEquals(List.of(1L, 2L, 3L), result.stream().map(RecommendationItem::postId).toList());
    }
}
