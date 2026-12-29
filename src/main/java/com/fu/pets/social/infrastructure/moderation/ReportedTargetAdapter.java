package com.fu.pets.social.infrastructure.moderation;

import com.fu.pets.social.application.moderation.port.out.ReportedTargetPort;
import com.fu.pets.social.domain.moderation.ReportTargetType;
import com.fu.pets.social.application.pet.port.in.PetModeration;
import com.fu.pets.social.application.pet.port.in.PetQuery;
import com.fu.pets.social.application.post.port.in.PostModeration;
import com.fu.pets.social.application.walk.port.in.WalkModeration;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Outbound adapter for operating on reported targets. It delegates to the pet / post / walk
 * application ports rather than reaching into their persistence, keeping subdomain interaction on
 * application ports per the modular design.
 */
@Component
public class ReportedTargetAdapter implements ReportedTargetPort {

    private final PetQuery petQuery;
    private final PetModeration petModeration;
    private final PostModeration postModeration;
    private final WalkModeration walkModeration;

    public ReportedTargetAdapter(PetQuery petQuery,
                                 PetModeration petModeration,
                                 PostModeration postModeration,
                                 WalkModeration walkModeration) {
        this.petQuery = petQuery;
        this.petModeration = petModeration;
        this.postModeration = postModeration;
        this.walkModeration = walkModeration;
    }

    @Override
    public Optional<Long> findOwnerAccountId(ReportTargetType type, Long targetId) {
        return switch (type) {
            case PET -> petQuery.findOwnerId(targetId);
            case POST -> postModeration.findOwnerAccountId(targetId);
            case WALK -> walkModeration.findOwnerAccountId(targetId);
        };
    }

    @Override
    public void takeOffline(ReportTargetType type, Long targetId) {
        switch (type) {
            case PET -> petModeration.takeOffline(targetId);
            case POST -> postModeration.takeOffline(targetId);
            case WALK -> walkModeration.takeOffline(targetId);
        }
    }
}
