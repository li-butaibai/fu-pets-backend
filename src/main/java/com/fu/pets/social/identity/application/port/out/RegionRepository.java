package com.fu.pets.social.identity.application.port.out;

import com.fu.pets.social.identity.domain.Region;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Outbound port for the built-in region dictionary.
 */
public interface RegionRepository {

    boolean existsByCode(String code);

    /**
     * Children of the region with {@code parentCode}; a {@code null} / blank value returns all
     * provinces. An unknown {@code parentCode} yields an empty list.
     */
    List<Region> findByParentCode(String parentCode);

    /**
     * Region names keyed by their code, for a set of codes. Unknown codes are simply absent.
     */
    Map<String, String> findNamesByCodes(Set<String> codes);
}
