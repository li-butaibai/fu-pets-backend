package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.domain.Region;

import java.util.List;

/**
 * Inbound query for the three-level region cascade. A {@code null} / blank {@code parentCode}
 * returns all provinces; otherwise the children of the region with that code.
 */
public interface RegionQuery {

    List<Region> listByParentCode(String parentCode);
}
