package com.fu.pets.social.domain.pet;

/**
 * Pet species, expanded to the ten categories of the breed master data
 * (国内宠物类型与品种清单). Every species may carry a breed; the legacy {@code OTHER}
 * category is dropped because no seed or test data depends on it and keeping it would leak an
 * eleventh value into the species channel list and the front-end picker.
 */
public enum Species {
    DOG,
    CAT,
    BIRD,
    FISH,
    RABBIT,
    RODENT,
    TURTLE,
    REPTILE,
    AMPHIBIAN,
    EXOTIC
}
