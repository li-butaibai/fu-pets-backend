package com.fu.pets.social.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Locks the domain layer: it must not depend on inbound/outbound adapters, ORM or
 * framework classes. social is layer-first (presentation / application / domain /
 * infrastructure); identity / file / todo keep the feature-first hexagonal naming
 * (adapter.in / adapter.out). Both are covered here.
 */
class HexagonalArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter().importPackages("com.fu.pets.social");

    @Test
    void domain_does_not_depend_on_frameworks_or_adapters() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter..",
                        "..presentation..",
                        "..infrastructure..",
                        "org.springframework..",
                        "jakarta.persistence.."
                );
        rule.check(classes);
    }
}
