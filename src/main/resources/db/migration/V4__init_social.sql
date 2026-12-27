-- Social bounded context: pet profiles, posts, follows, hall channel subscriptions, walks,
-- moderation (report / block) and notifications. Aggregates own one table each; child entities
-- (post_comment / post_like / walk_signup / walk_message) reference their aggregate root.

CREATE TABLE pet (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    species VARCHAR(20) NOT NULL,
    nickname VARCHAR(20) NOT NULL,
    avatar_url VARCHAR(255) NOT NULL,
    breed VARCHAR(50) NULL,
    age_value INT NULL,
    age_unit VARCHAR(10) NULL,
    gender VARCHAR(10) NULL,
    album JSON NULL,
    hobbies JSON NULL,
    intro VARCHAR(200) NULL,
    neuter_vaccine VARCHAR(255) NULL,
    weight DECIMAL(6,2) NULL,
    adoption VARCHAR(255) NULL,
    city VARCHAR(100) NULL,
    follow_requires_approval BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_pet_owner FOREIGN KEY (owner_id) REFERENCES user_account (id)
);

CREATE INDEX idx_pet_owner ON pet (owner_id);
CREATE INDEX idx_pet_status ON pet (status);

CREATE TABLE post (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_pet_id BIGINT NOT NULL,
    text TEXT NULL,
    photos JSON NULL,
    visibility VARCHAR(20) NOT NULL DEFAULT 'PUBLIC',
    status VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    like_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_post_author FOREIGN KEY (author_pet_id) REFERENCES pet (id)
);

CREATE INDEX idx_post_author ON post (author_pet_id);
CREATE INDEX idx_post_status ON post (status);

CREATE TABLE post_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    author_pet_id BIGINT NOT NULL,
    parent_id BIGINT NULL,
    content VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_post_comment_post FOREIGN KEY (post_id) REFERENCES post (id),
    CONSTRAINT fk_post_comment_author FOREIGN KEY (author_pet_id) REFERENCES pet (id),
    CONSTRAINT fk_post_comment_parent FOREIGN KEY (parent_id) REFERENCES post_comment (id)
);

CREATE INDEX idx_post_comment_post ON post_comment (post_id);
CREATE INDEX idx_post_comment_parent ON post_comment (parent_id);

CREATE TABLE post_like (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    pet_id BIGINT NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_post_like_post FOREIGN KEY (post_id) REFERENCES post (id),
    CONSTRAINT fk_post_like_pet FOREIGN KEY (pet_id) REFERENCES pet (id),
    CONSTRAINT uk_post_like UNIQUE (post_id, pet_id)
);

CREATE TABLE follow (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    follower_pet_id BIGINT NOT NULL,
    following_pet_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_follow_follower FOREIGN KEY (follower_pet_id) REFERENCES pet (id),
    CONSTRAINT fk_follow_following FOREIGN KEY (following_pet_id) REFERENCES pet (id),
    CONSTRAINT uk_follow UNIQUE (follower_pet_id, following_pet_id)
);

CREATE INDEX idx_follow_following ON follow (following_pet_id);

CREATE TABLE channel_subscription (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    species VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SUBSCRIBED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_channel_subscription_user FOREIGN KEY (user_id) REFERENCES user_account (id),
    CONSTRAINT uk_channel_subscription UNIQUE (user_id, species)
);

CREATE TABLE walk_invitation (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    initiator_pet_id BIGINT NOT NULL,
    date_time TIMESTAMP(6) NOT NULL,
    city VARCHAR(100) NOT NULL,
    district VARCHAR(100) NOT NULL,
    location VARCHAR(255) NOT NULL,
    note VARCHAR(500) NULL,
    max_pets INT NOT NULL DEFAULT 2,
    status VARCHAR(20) NOT NULL DEFAULT 'RECRUITING',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_walk_invitation_initiator FOREIGN KEY (initiator_pet_id) REFERENCES pet (id)
);

CREATE INDEX idx_walk_invitation_initiator ON walk_invitation (initiator_pet_id);
CREATE INDEX idx_walk_invitation_status ON walk_invitation (status);

CREATE TABLE walk_signup (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invitation_id BIGINT NOT NULL,
    pet_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SIGNED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_walk_signup_invitation FOREIGN KEY (invitation_id) REFERENCES walk_invitation (id),
    CONSTRAINT fk_walk_signup_pet FOREIGN KEY (pet_id) REFERENCES pet (id),
    CONSTRAINT uk_walk_signup UNIQUE (invitation_id, pet_id)
);

CREATE TABLE walk_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invitation_id BIGINT NOT NULL,
    pet_id BIGINT NOT NULL,
    content VARCHAR(500) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_walk_message_invitation FOREIGN KEY (invitation_id) REFERENCES walk_invitation (id),
    CONSTRAINT fk_walk_message_pet FOREIGN KEY (pet_id) REFERENCES pet (id)
);

CREATE INDEX idx_walk_message_invitation ON walk_message (invitation_id);

CREATE TABLE report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    target_type VARCHAR(20) NOT NULL,
    target_id BIGINT NOT NULL,
    reporter_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    resolution VARCHAR(20) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id) REFERENCES user_account (id)
);

CREATE INDEX idx_report_target ON report (target_type, target_id);
CREATE INDEX idx_report_status ON report (status);

CREATE TABLE block (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    blocker_id BIGINT NOT NULL,
    level VARCHAR(20) NOT NULL,
    target_pet_id BIGINT NULL,
    target_account_id BIGINT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_block_blocker FOREIGN KEY (blocker_id) REFERENCES user_account (id),
    CONSTRAINT fk_block_target_pet FOREIGN KEY (target_pet_id) REFERENCES pet (id),
    CONSTRAINT fk_block_target_account FOREIGN KEY (target_account_id) REFERENCES user_account (id)
);

CREATE INDEX idx_block_blocker ON block (blocker_id);
CREATE INDEX idx_block_target_pet ON block (target_pet_id);
CREATE INDEX idx_block_target_account ON block (target_account_id);

CREATE TABLE notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    recipient_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    ref_type VARCHAR(20) NULL,
    ref_id BIGINT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_id) REFERENCES user_account (id)
);

CREATE INDEX idx_notification_recipient ON notification (recipient_id);
