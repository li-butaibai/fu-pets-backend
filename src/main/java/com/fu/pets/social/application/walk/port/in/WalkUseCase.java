package com.fu.pets.social.application.walk.port.in;

import com.fu.pets.social.application.walk.CreateWalkCommand;
import com.fu.pets.social.application.walk.WalkMessageView;
import com.fu.pets.social.application.walk.WalkSignupView;
import com.fu.pets.social.application.walk.WalkView;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Inbound port for the walk flows: create / list / detail, signup, initiator confirm, participant
 * withdraw, check-in, initiator cancel, message, plus the scheduled expiry / no-show advance driven
 * by the minute-level timer.
 */
public interface WalkUseCase {

    WalkView createWalk(Long userId, CreateWalkCommand command);

    List<WalkView> listWalks();

    WalkView getWalk(Long walkId);

    WalkSignupView signup(Long userId, Long walkId, Long petId);

    WalkView confirmSignup(Long userId, Long walkId, Long signupId);

    WalkView withdrawSignup(Long userId, Long walkId, Long signupId);

    WalkView checkin(Long userId, Long walkId, Long petId);

    WalkView cancel(Long userId, Long walkId);

    WalkMessageView postMessage(Long userId, Long walkId, Long petId, String content);

    /**
     * Scheduled advance: moves overdue RECRUITING / PENDING_CONFIRM to EXPIRED and SUCCESS walks
     * whose window closed to NO_SHOW.
     *
     * @return number of walks changed
     */
    int advanceTimedStates(LocalDateTime now);
}
