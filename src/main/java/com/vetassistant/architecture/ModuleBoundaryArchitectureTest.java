package com.vetassistant.architecture;

import static com.tngtech.archunit.library.modules.syntax.ModuleDependencyScope.consideringOnlyDependenciesBetweenModules;
import static com.tngtech.archunit.library.modules.syntax.ModuleRuleDefinition.modules;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.vetassistant.AppModule;

@AnalyzeClasses(packages = "com.vetassistant")
class ModuleBoundaryArchitectureTest {
    // AC-2: module dependencies must match the declared module contract.
    @ArchTest
    static final ArchRule moduleBoundaries =
            modules()
                    .definedByAnnotation(AppModule.class)
                    .should()
                    .respectTheirAllowedDependenciesDeclaredIn(
                            "allowedDependencies", consideringOnlyDependenciesBetweenModules())
                    .andShould()
                    .onlyDependOnEachOtherThroughPackagesDeclaredIn("exposedPackages");

    // AC-2/AC-3: the module dependency graph must be acyclic and the rules must pass.
    @ArchTest
    static final ArchRule noModuleCycles =
            modules().definedByAnnotation(AppModule.class).should().beFreeOfCycles();
}
