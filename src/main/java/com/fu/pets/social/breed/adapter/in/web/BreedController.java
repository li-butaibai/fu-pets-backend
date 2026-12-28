package com.fu.pets.social.breed.adapter.in.web;

import com.fu.pets.social.breed.application.port.in.BreedQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Authenticated read endpoint for the breed master data. Without {@code species} it returns all
 * breeds; with a {@code species} it returns that species' breeds.
 */
@RestController
@RequestMapping("/api/breeds")
public class BreedController {

    private final BreedQuery breedQuery;

    public BreedController(BreedQuery breedQuery) {
        this.breedQuery = breedQuery;
    }

    @GetMapping
    public List<BreedResponse> breeds(@RequestParam(required = false) String species) {
        return breedQuery.listBySpecies(species).stream()
                .map(breed -> new BreedResponse(
                        breed.getId(),
                        breed.getSpecies(),
                        breed.getGroupName(),
                        breed.getName(),
                        breed.getAlias(),
                        breed.getPopularity()))
                .toList();
    }
}
