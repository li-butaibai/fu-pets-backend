package com.fu.pets.identity.adapter.in.web;

/**
 * A role reference embedded in a user view (id / code / name).
 */
public record RoleRef(Long id, String code, String name) {
}
