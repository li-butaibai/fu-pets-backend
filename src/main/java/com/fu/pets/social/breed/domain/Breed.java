package com.fu.pets.social.breed.domain;

/**
 * Read-only breed master-data entry, seeded by {@code V7__seed_breed.sql}. Pure reference data with
 * no invariants; consumed by the pet profile form's species → breed cascade.
 */
public class Breed {

    private Long id;
    private String species;
    private String groupName;
    private String name;
    private String alias;
    private String popularity;

    public Breed() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public String getGroupName() {
        return groupName;
    }

    public void setGroupName(String groupName) {
        this.groupName = groupName;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public String getPopularity() {
        return popularity;
    }

    public void setPopularity(String popularity) {
        this.popularity = popularity;
    }
}
