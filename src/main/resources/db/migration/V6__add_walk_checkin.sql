-- Walk check-in: one row per pet (initiator + confirmed signups) that checked in within the
-- window. Idempotent via the unique (invitation_id, pet_id). Append-only; does not touch V4.

CREATE TABLE walk_checkin (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invitation_id BIGINT NOT NULL,
    pet_id BIGINT NOT NULL,
    checked_in_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_walk_checkin_invitation FOREIGN KEY (invitation_id) REFERENCES walk_invitation (id),
    CONSTRAINT fk_walk_checkin_pet FOREIGN KEY (pet_id) REFERENCES pet (id),
    CONSTRAINT uk_walk_checkin UNIQUE (invitation_id, pet_id)
);

CREATE INDEX idx_walk_checkin_invitation ON walk_checkin (invitation_id);
