package com.fu.pets.identity.adapter.out.persistence;

import com.fu.pets.identity.application.port.out.RegionRepository;
import com.fu.pets.identity.domain.Region;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outbound adapter: adapts the region dictionary port to Spring Data JPA.
 */
@Component
public class RegionPersistenceAdapter implements RegionRepository {

    private final RegionJpaRepository regionJpaRepository;

    public RegionPersistenceAdapter(RegionJpaRepository regionJpaRepository) {
        this.regionJpaRepository = regionJpaRepository;
    }

    @Override
    public boolean existsByCode(String code) {
        return regionJpaRepository.existsByCode(code);
    }

    @Override
    public List<Region> findByParentCode(String parentCode) {
        if (parentCode == null || parentCode.isBlank()) {
            return toDomains(regionJpaRepository.findByParentIdIsNullOrderByIdAsc());
        }
        return regionJpaRepository.findByCode(parentCode)
                .map(parent -> regionJpaRepository.findByParentIdOrderByIdAsc(parent.getId()))
                .map(this::toDomains)
                .orElseGet(List::of);
    }

    private List<Region> toDomains(List<RegionJpaEntity> entities) {
        return entities.stream().map(this::toDomain).toList();
    }

    private Region toDomain(RegionJpaEntity entity) {
        Region region = new Region();
        region.setId(entity.getId());
        region.setParentId(entity.getParentId());
        region.setCode(entity.getCode());
        region.setName(entity.getName());
        region.setLevel(entity.getLevel());
        return region;
    }
}
