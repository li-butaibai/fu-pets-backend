package com.fu.pets.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Locks the domain layer: it must not depend on the web layer, ORM or adapter implementations.
 */
class HexagonalArchitectureTest {

    private final JavaClasses classes = new ClassFileImporter().importPackages("com.fu.pets");

    @Test
    void domain_does_not_depend_on_frameworks_or_adapters() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..adapter..",
                        "org.springframework..",
                        "jakarta.persistence.."
                );
        rule.check(classes);
    }
}
