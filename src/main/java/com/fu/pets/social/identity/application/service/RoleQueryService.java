package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.port.in.RoleQuery;
import com.fu.pets.social.identity.application.port.out.RoleRepository;
import com.fu.pets.social.identity.domain.Role;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Thin query service for the role catalog, delegating to the role repository.
 */
@Service
public class RoleQueryService implements RoleQuery {

    private final RoleRepository roleRepository;

    public RoleQueryService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> listAll() {
        return roleRepository.findAll();
    }
}
