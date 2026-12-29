package com.fu.pets.social.identity.domain;

/**
 * Built-in three-level administrative division dictionary (province / city / district).
 * Linked by {@code parentId}; {@code level} is 1, 2 or 3.
 */
public class Region {

    private Long id;
    private Long parentId;
    private String code;
    private String name;
    private int level;

    public Region() {
    }

    public Region(Long parentId, String code, String name, int level) {
        this.parentId = parentId;
        this.code = code;
        this.name = name;
        this.level = level;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }
}
