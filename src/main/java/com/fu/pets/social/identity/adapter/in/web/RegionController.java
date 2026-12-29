package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.port.in.RegionQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public endpoint for the three-level region cascade. Without {@code parentCode} it returns all
 * provinces; with a {@code parentCode} it returns that region's children.
 */
@RestController
@RequestMapping("/api/regions")
public class RegionController {

    private final RegionQuery regionQuery;

    public RegionController(RegionQuery regionQuery) {
        this.regionQuery = regionQuery;
    }

    @GetMapping
    public List<RegionResponse> regions(@RequestParam(required = false) String parentCode) {
        return regionQuery.listByParentCode(parentCode).stream()
                .map(region -> new RegionResponse(region.getCode(), region.getName()))
                .toList();
    }
}
