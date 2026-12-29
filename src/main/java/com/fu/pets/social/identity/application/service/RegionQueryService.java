package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.port.in.RegionQuery;
import com.fu.pets.social.identity.application.port.out.RegionRepository;
import com.fu.pets.social.identity.domain.Region;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Thin query service for the region cascade, delegating to the region repository.
 */
@Service
public class RegionQueryService implements RegionQuery {

    private final RegionRepository regionRepository;

    public RegionQueryService(RegionRepository regionRepository) {
        this.regionRepository = regionRepository;
    }

    @Override
    public List<Region> listByParentCode(String parentCode) {
        return regionRepository.findByParentCode(parentCode);
    }
}
