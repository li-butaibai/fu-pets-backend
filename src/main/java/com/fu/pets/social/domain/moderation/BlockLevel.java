package com.fu.pets.social.domain.moderation;

/**
 * The two block levels: a pet-level block shields a single pet, an account-level block shields every
 * pet owned by the target account (连坐).
 */
public enum BlockLevel {
    PET,
    ACCOUNT
}
