package com.fu.pets.social.walk.adapter.in.scheduler;

import com.fu.pets.social.walk.application.port.in.WalkUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Minute-level timer driving the walk state machine's automatic advance: overdue RECRUITING /
 * PENDING_CONFIRM walks expire and SUCCESS walks whose check-in window closed become NO_SHOW. The
 * initial delay keeps this from firing during the short-lived test context.
 */
@Component
public class WalkExpiryScheduler {

    private final WalkUseCase walkUseCase;

    public WalkExpiryScheduler(WalkUseCase walkUseCase) {
        this.walkUseCase = walkUseCase;
    }

    @Scheduled(fixedDelayString = "60000", initialDelayString = "60000")
    public void scan() {
        walkUseCase.advanceTimedStates(LocalDateTime.now());
    }
}
