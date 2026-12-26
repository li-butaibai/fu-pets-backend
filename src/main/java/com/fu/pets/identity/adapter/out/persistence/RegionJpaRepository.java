package com.fu.pets.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegionJpaRepository extends JpaRepository<RegionJpaEntity, Long> {

    boolean existsByCode(String code);

    Optional<RegionJpaEntity> findByCode(String code);

    List<RegionJpaEntity> findByParentIdIsNullOrderByIdAsc();

    List<RegionJpaEntity> findByParentIdOrderByIdAsc(Long parentId);
}
