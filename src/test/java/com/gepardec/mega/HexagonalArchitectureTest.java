package com.gepardec.mega;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.Entity;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mapstruct.Mapper;

import java.util.List;
import java.util.Set;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

/**
 * ArchUnit tests to enforce structural rules for the hexagonal backend.
 */
class HexagonalArchitectureTest {

    /*
     * adapter.inbound --> application --> domain
     * adapter.outbound -------------> domain
     *
     * Dependencies point inward only:
     * - domain must not depend on application or adapters
     * - application must not depend on adapters
     * - inbound and outbound adapters must not depend on each other
     */
    private static final DescribedPredicate<JavaClass> IMPLEMENTS_USE_CASE_INTERFACE =
            new DescribedPredicate<>("implement a *UseCase interface") {
                @Override
                public boolean test(JavaClass input) {
                    return !input.isInterface() && input.getAllRawInterfaces().stream()
                            .anyMatch(javaInterface -> javaInterface.getSimpleName().endsWith("UseCase"));
                }
            };
    private static final DescribedPredicate<JavaAnnotation<?>> JAKARTA_PERSISTENCE_ANNOTATION =
            new DescribedPredicate<>("a jakarta.persistence annotation") {
                @Override
                public boolean test(JavaAnnotation<?> input) {
                    return input.getRawType().getPackageName().startsWith("jakarta.persistence");
                }
            };
    private static final ArchCondition<JavaClass> RESIDE_IN_SAME_PACKAGE_AS_TESTED_CLASS =
            new ArchCondition<>("reside in the same package as the class under test") {
                @Override
                public void check(JavaClass testClass, ConditionEvents events) {
                    String testedClassName = testClass.getSimpleName().replaceAll("Test$", "");
                    String expectedFqn = testClass.getPackageName() + "." + testedClassName;

                    boolean foundInSamePackage = allClasses.stream().anyMatch(c -> c.getFullName().equals(expectedFqn));
                    if (foundInSamePackage) {
                        return;
                    }

                    allClasses.stream()
                            .filter(c -> c.getSimpleName().equals(testedClassName))
                            .findFirst()
                            .ifPresent(misplacedClass -> events.add(SimpleConditionEvent.violated(testClass,
                                    String.format("<%s> is in package [%s] but the tested class <%s> is in package [%s]",
                                            testClass.getName(), testClass.getPackageName(),
                                            misplacedClass.getName(), misplacedClass.getPackageName()))));
                }
            };

    private static final ArchCondition<JavaClass> ONLY_BE_USED_FROM_OWN_PACKAGE =
            new ArchCondition<>("only be used by classes in their own package") {
                @Override
                public void check(JavaClass persistenceClass, ConditionEvents events) {
                    persistenceClass.getDirectDependenciesToSelf().stream()
                            .filter(dependency -> !dependency.getOriginClass().getPackageName()
                                    .equals(persistenceClass.getPackageName()))
                            .forEach(dependency -> events.add(
                                    SimpleConditionEvent.violated(dependency, dependency.getDescription())));
                }
            };

    private static final ArchCondition<JavaClass> DECLARE_ONLY_EXECUTE_METHOD =
            new ArchCondition<>("declare exactly one method, named execute") {
                @Override
                public void check(JavaClass port, ConditionEvents events) {
                    Set<JavaMethod> methods = port.getMethods();
                    if (methods.size() != 1 || !"execute".equals(methods.iterator().next().getName())) {
                        events.add(SimpleConditionEvent.violated(port, String.format(
                                "<%s> declares %s instead of a single execute method",
                                port.getName(), methods.stream().map(JavaMethod::getName).sorted().toList())));
                    }
                }
            };

    private static final ArchCondition<JavaClass> TAKE_NOTHING_OR_OWN_COMMAND_OR_QUERY =
            new ArchCondition<>("take no parameter or exactly their own <Name>Command or <Name>Query") {
                @Override
                public void check(JavaClass useCase, ConditionEvents events) {
                    String prefix = useCase.getName().replaceAll("UseCase$", "");
                    Set<String> allowed = Set.of(prefix + "Command", prefix + "Query");
                    useCase.getMethods().forEach(method -> {
                        List<JavaClass> parameters = method.getRawParameterTypes();
                        if (parameters.isEmpty()) {
                            return;
                        }
                        if (parameters.size() > 1 || !allowed.contains(parameters.getFirst().getName())) {
                            events.add(SimpleConditionEvent.violated(method, String.format(
                                    "<%s> takes %s instead of nothing or one of %s",
                                    method.getFullName(),
                                    parameters.stream().map(JavaClass::getSimpleName).toList(),
                                    allowed.stream().map(name -> name.substring(name.lastIndexOf('.') + 1)).sorted().toList())));
                        }
                    });
                }
            };

    private static final ArchCondition<JavaClass> BE_EXECUTE_PARAMETER_OF_MATCHING_USE_CASE =
            new ArchCondition<>("be the execute parameter of the matching <Name>UseCase") {
                @Override
                public void check(JavaClass input, ConditionEvents events) {
                    String useCaseName = input.getName().replaceAll("(Command|Query)$", "UseCase");
                    boolean isParameterOfUseCase = allClasses.contain(useCaseName)
                            && allClasses.get(useCaseName).getMethods().stream()
                            .anyMatch(method -> "execute".equals(method.getName())
                                    && method.getRawParameterTypes().equals(List.of(input)));
                    if (!isParameterOfUseCase) {
                        events.add(SimpleConditionEvent.violated(input, String.format(
                                "<%s> is not the execute parameter of <%s>", input.getName(), useCaseName)));
                    }
                }
            };

    private static JavaClasses allClasses;

    @BeforeAll
    static void setup() {
        allClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_ARCHIVES)
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_JARS)
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.gepardec.mega");
    }

    @Test
    void domainMustNotDependOnApplicationLayer() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..domain..")
                .should().dependOnClassesThat().resideInAPackage("com.gepardec.mega..application..")
                .because("the domain layer is the innermost ring and must not depend on the application layer")
                .check(allClasses);
    }

    @Test
    void domainAndApplicationMustNotDependOnHttpTransportTypes() {
        noClasses()
                .that().resideInAnyPackage("com.gepardec.mega..domain..", "com.gepardec.mega..application..")
                .should().dependOnClassesThat().resideInAnyPackage("jakarta.ws.rs..", "io.quarkiverse.httpproblem..")
                .because("HTTP statuses, responses and problem documents are inbound-adapter concerns")
                .check(allClasses);
    }

    @Test
    void domainMustNotDependOnAdapterLayer() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..domain..")
                .should().dependOnClassesThat().resideInAPackage("com.gepardec.mega..adapter..")
                .because("the domain layer must stay free of adapter concerns")
                .check(allClasses);
    }

    @Test
    void applicationMustNotDependOnAdapterLayer() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..application..")
                .should().dependOnClassesThat().resideInAPackage("com.gepardec.mega..adapter..")
                .because("application services should orchestrate ports instead of depending on adapters directly")
                .check(allClasses);
    }

    @Test
    void inboundAdaptersMustNotDependOnOutboundAdapters() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..adapter..inbound..")
                .should().dependOnClassesThat().resideInAPackage("com.gepardec.mega..adapter..outbound..")
                .because("inbound adapters must communicate through ports instead of reaching into outbound adapters")
                .check(allClasses);
    }

    @Test
    void outboundAdaptersMustNotDependOnInboundAdapters() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..adapter..outbound..")
                .should().dependOnClassesThat().resideInAPackage("com.gepardec.mega..adapter..inbound..")
                .because("outbound adapters must not depend on inbound adapter implementation details")
                .check(allClasses);
    }

    @Test
    void domainModelsMustBeRecordsEnumsOrInterfaces() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..domain..model..")
                .and().areNotEnums()
                .and().areNotInterfaces()
                .and().areNotAnonymousClasses()
                .should().beAssignableTo(Record.class)
                .because("hexagon domain models should be immutable records unless they are enums or closed interfaces")
                .check(allClasses);
    }

    @Test
    void domainModelsMustNotHaveJpaAnnotations() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..domain..model..")
                .should().notBeAnnotatedWith(JAKARTA_PERSISTENCE_ANNOTATION)
                .because("jakarta.persistence annotations are adapter concerns and must not leak into hexagon domain models")
                .check(allClasses);
    }

    @Test
    void inboundPortInterfacesMustEndWithUseCase() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..port..inbound..")
                .and().areInterfaces()
                .should().haveSimpleNameEndingWith("UseCase")
                .because("inbound port interfaces represent use case contracts and should end with UseCase")
                .check(allClasses);
    }

    @Test
    void inboundPortNonInterfacesMustBeRecords() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..port..inbound..")
                .and().areNotInterfaces()
                .should().beAssignableTo(Record.class)
                .because("supporting types in inbound port packages should be immutable records")
                .check(allClasses);
    }

    @Test
    void inboundPortInterfacesMustDeclareOnlyExecute() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..port..inbound..")
                .and().areInterfaces()
                .should(DECLARE_ONLY_EXECUTE_METHOD)
                .because("a use case represents one intent; a second intent becomes its own use case")
                .check(allClasses);
    }

    @Test
    void useCasesMustTakeNothingOrTheirOwnCommandOrQuery() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..port..inbound..")
                .and().areInterfaces()
                .should(TAKE_NOTHING_OR_OWN_COMMAND_OR_QUERY)
                .because("a use case receives its input as one named record next to it: XUseCase takes an XQuery when it only reads, an XCommand when it changes state")
                .check(allClasses);
    }

    @Test
    void commandsAndQueriesMustBelongToTheirUseCase() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..port..inbound..")
                .and(simpleNameEndingWith("Command").or(simpleNameEndingWith("Query")))
                .should(BE_EXECUTE_PARAMETER_OF_MATCHING_USE_CASE)
                .because("the Command and Query suffixes mark the input of exactly one use case; other inbound port records go without them")
                .check(allClasses);
    }

    @Test
    void useCaseImplementationsMustExposeOnlyExecute() {
        methods()
                .that().areDeclaredInClassesThat(IMPLEMENTS_USE_CASE_INTERFACE)
                .and().arePublic()
                .should().haveName("execute")
                .because("a use case implementation exposes its single intent through execute")
                .check(allClasses);
    }

    @Test
    void outboundPortsMustBeInterfaces() {
        classes()
                .that().resideInAnyPackage(
                        "com.gepardec.mega..domain..port..outbound..",
                        "com.gepardec.mega..application..port..outbound..")
                .should().beInterfaces()
                .because("outbound ports define contracts that adapters implement")
                .check(allClasses);
    }

    @Test
    void applicationServicesMustEndWithService() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..")
                .and(IMPLEMENTS_USE_CASE_INTERFACE)
                .should().haveSimpleNameEndingWith("Service")
                .because("hexagon use case implementations should follow the Service naming convention")
                .check(allClasses);
    }

    @Test
    void applicationServicesMustBeApplicationScoped() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..")
                .and(IMPLEMENTS_USE_CASE_INTERFACE)
                .should().beAnnotatedWith(ApplicationScoped.class)
                .because("hexagon use case implementations should be exposed as application-scoped beans")
                .check(allClasses);
    }

    @Test
    void jpaEntitiesInHexagonMustResideInOutboundAdapter() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..")
                .and().areAnnotatedWith(Entity.class)
                .should().resideInAPackage("com.gepardec.mega..adapter..outbound..")
                .because("hexagon JPA entities must be confined to outbound adapters")
                .check(allClasses);
    }

    @Test
    void jpaEntitiesInHexagonMustEndWithEntity() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..adapter..outbound..")
                .and().areAnnotatedWith(Entity.class)
                .should().haveSimpleNameEndingWith("Entity")
                .because("hexagon JPA entities should follow the Entity suffix naming convention")
                .check(allClasses);
    }

    @Test
    void panacheRepositoriesMustResideInOutboundAdapter() {
        classes()
                .that().areAssignableTo(PanacheRepository.class)
                .should().resideInAPackage("com.gepardec.mega..adapter..outbound..")
                .because("Panache repositories are outbound persistence adapters and should stay in that layer")
                .check(allClasses);
    }

    @Test
    void persistenceClassesMustOnlyBeUsedFromTheirOwnPackage() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..")
                .and(simpleNameEndingWith("Entity").or(simpleNameEndingWith("PanacheRepository")))
                .should(ONLY_BE_USED_FROM_OWN_PACKAGE)
                .because("an aggregate's persistence model is private; other modules go through its repository port")
                .check(allClasses);
    }

    @Test
    void mapStructMappersMustResideInAdapterLayer() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..")
                .and().areAnnotatedWith(Mapper.class)
                .should().resideInAPackage("com.gepardec.mega..adapter..")
                .because("MapStruct mappers are infrastructure adapters and should only live in adapter packages")
                .check(allClasses);
    }

    @Test
    void hexagonClassesOutsideApplicationMustNotBeTransactional() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..")
                .and().resideOutsideOfPackage("..application..")
                .should().beAnnotatedWith(Transactional.class)
                .because("hexagon transaction boundaries belong to application services, not adapters or domain code")
                .check(allClasses);

        noMethods()
                .that().areDeclaredInClassesThat().resideInAPackage("com.gepardec.mega..")
                .and().areDeclaredInClassesThat().resideOutsideOfPackage("..application..")
                .should().beAnnotatedWith(Transactional.class)
                .because("hexagon transaction boundaries should not be declared on non-application methods")
                .check(allClasses);
    }

    @Test
    void hexagonUseCaseImplementationsMustBeTransactional() {
        classes()
                .that().resideInAPackage("com.gepardec.mega..application..")
                .and(IMPLEMENTS_USE_CASE_INTERFACE)
                .should().beAnnotatedWith(Transactional.class)
                .because("use case implementations define the unit of work in the hexagonal application layer")
                .check(allClasses);
    }

    @Test
    void thirdPartyIntegrationsOnlyInSharedOutboundAdapter() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..")
                .and().resideOutsideOfPackage("com.gepardec.mega.shared.adapter.outbound..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "de.provantis.zep..",
                        "jakarta.mail..",
                        "io.quarkus.mailer..",
                        "com.google.api.services.gmail..",
                        "com.google.api.client..",
                        "com.google.auth..")
                .because("ZEP, Personio, Gmail and mail servers are reached only from the shared outbound adapter")
                .check(allClasses);
    }

    @Test
    void applicationServicesMustNotCallUseCases() {
        noClasses()
                .that().resideInAPackage("com.gepardec.mega..application..")
                .and().resideOutsideOfPackage("..application.port..")
                .should().accessClassesThat(simpleNameEndingWith("UseCase").and(JavaClass.Predicates.INTERFACES))
                .because("only inbound adapters drive use cases; services reuse repositories, outbound ports and domain logic")
                .check(allClasses);
    }

    @Test
    void classesMustResideInSamePackageAsTestedClass() {
        JavaClasses testClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_ARCHIVES)
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_JARS)
                .withImportOption(ImportOption.Predefined.ONLY_INCLUDE_TESTS)
                .importPackages("com.gepardec.mega");

        classes()
                .that().haveSimpleNameEndingWith("Test")
                .should(RESIDE_IN_SAME_PACKAGE_AS_TESTED_CLASS)
                .because("test classes must be co-located with the class they test")
                .check(testClasses);
    }
}
