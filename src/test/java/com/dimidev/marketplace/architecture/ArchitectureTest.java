package com.dimidev.marketplace.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RestController;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

@AnalyzeClasses(
        packages = "com.dimidev.marketplace",
        importOptions = {ImportOption.DoNotIncludeTests.class}
)
class ArchitectureTest {

    @ArchTest
    static final ArchRule layered_dependencies_should_be_respected = layeredArchitecture()
            .consideringAllDependencies()
            .layer("Controller").definedBy("..controller..")
            .layer("Config").definedBy("..config..")
            .layer("Service").definedBy("..service..")
            .layer("Repository").definedBy("..repository..")
            .layer("Notification").definedBy("..notification..")
            .whereLayer("Controller").mayNotBeAccessedByAnyLayer()
            .whereLayer("Config").mayOnlyBeAccessedByLayers("Service", "Config")
            .whereLayer("Service").mayOnlyBeAccessedByLayers("Controller", "Service", "Config", "Notification")
            .whereLayer("Repository").mayOnlyBeAccessedByLayers("Service")
            .whereLayer("Notification").mayNotBeAccessedByAnyLayer();

    @ArchTest
    static final ArchRule controllers_should_be_rest_controllers =
            classes().that().resideInAPackage("..controller")
                    .and().haveSimpleNameEndingWith("Controller")
                    .should().beAnnotatedWith(RestController.class);

    @ArchTest
    static final ArchRule services_should_be_annotated_with_service =
            classes().that().resideInAPackage("..service..")
                    .and().haveSimpleNameEndingWith("Service")
                    .should().beAnnotatedWith(Service.class);

    @ArchTest
    static final ArchRule dto_should_not_depend_on_service_repository_or_controller =
            noClasses().that().resideInAPackage("..dto..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..service..", "..repository..", "..controller..");

    @ArchTest
    static final ArchRule mappers_should_not_depend_on_service_repository_or_controller =
            noClasses().that().resideInAPackage("..mapper..")
                    .should().dependOnClassesThat()
                    .resideInAnyPackage("..service..", "..repository..", "..controller..");

    @ArchTest
    static final ArchRule top_level_packages_should_be_free_of_cycles =
            slices().matching("com.dimidev.marketplace.(controller|service|repository|mapper|dto|model|event|exception|advice)..")
                    .should().beFreeOfCycles();
}
