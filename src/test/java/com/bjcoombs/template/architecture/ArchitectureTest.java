package com.bjcoombs.template.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.repository.CrudRepository;
import org.springframework.web.bind.annotation.RestController;

/**
 * Executable architectural rules. Text in CLAUDE.md is a suggestion; an ArchUnit test is
 * enforcement. Future contributors (human or AI) cannot silently violate these rules without a
 * build failure.
 */
@AnalyzeClasses(
    packages = "com.bjcoombs.template",
    importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule no_jpa_or_hibernate_imports =
      noClasses()
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("javax.persistence..", "jakarta.persistence..", "org.hibernate..")
          .because("Spring Data JDBC only - no JPA/Hibernate.");

  @ArchTest
  static final ArchRule entities_must_be_records =
      classes()
          .that()
          .resideInAPackage("..entity..")
          .and()
          .areNotEnums()
          .should(beRecords())
          .because("Entity aggregates must be records (immutability rule).");

  @ArchTest
  static final ArchRule entities_do_not_depend_on_higher_layers =
      noClasses()
          .that()
          .resideInAPackage("..entity..")
          .should()
          .dependOnClassesThat()
          .resideInAnyPackage("..controller..", "..service..")
          .because("Entities are pure data; business logic belongs in the service layer.");

  @ArchTest
  static final ArchRule security_does_not_depend_on_controllers =
      noClasses()
          .that()
          .resideInAPackage("..security..")
          .should()
          .dependOnClassesThat()
          .resideInAPackage("..controller..")
          .because("Security config and filters must not reach into the controller layer.");

  @ArchTest
  static final ArchRule repositories_extend_crud_repository =
      classes()
          .that()
          .resideInAPackage("..repository..")
          .should()
          .beInterfaces()
          .andShould()
          .beAssignableTo(CrudRepository.class)
          .because("Repositories are CrudRepository interfaces.");

  @ArchTest
  static final ArchRule rest_controllers_live_in_controller_package =
      classes()
          .that()
          .areAnnotatedWith(RestController.class)
          .should()
          .resideInAPackage("..controller..")
          .because("HTTP entry points belong in the controller package.");

  @ArchTest
  static final ArchRule no_access_to_standard_streams = NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

  @ArchTest
  static final ArchRule no_java_util_logging =
      noClasses()
          .should()
          .dependOnClassesThat()
          .resideInAPackage("java.util.logging..")
          .because("Use SLF4J or Log4j, not java.util.logging.");

  /**
   * java.util.Date is permitted only inside the security package because JJWT 0.13's JwtBuilder
   * still requires Date on .issuedAt() and .expiration(). Everywhere else uses java.time.
   */
  @ArchTest
  static final ArchRule no_java_util_date_outside_security =
      noClasses()
          .that()
          .resideOutsideOfPackage("..security..")
          .should()
          .dependOnClassesThat()
          .haveFullyQualifiedName("java.util.Date")
          .because("Use java.time. java.util.Date only permitted in ..security.. for JJWT.");

  @ArchTest
  static final ArchRule no_field_level_autowired =
      fields()
          .should()
          .notBeAnnotatedWith(Autowired.class)
          .because("Constructor injection only - no @Autowired on fields.");

  @ArchTest
  static final ArchRule controller_dtos_must_be_records =
      classes()
          .that()
          .resideInAPackage("..controller..")
          .and()
          .haveSimpleNameEndingWith("Request")
          .or()
          .resideInAPackage("..controller..")
          .and()
          .haveSimpleNameEndingWith("Response")
          .should(beRecords())
          .because("All request and response bodies are records.");

  private static ArchCondition<JavaClass> beRecords() {
    return new ArchCondition<>("be Java records") {
      @Override
      public void check(final JavaClass javaClass, final ConditionEvents events) {
        if (!javaClass.isRecord()) {
          events.add(
              SimpleConditionEvent.violated(
                  javaClass, javaClass.getFullName() + " is not a record"));
        }
      }
    };
  }
}
