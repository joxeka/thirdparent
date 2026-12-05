package es.thirdparent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Reglas del proyecto que antes solo estaban escritas en AGENTS.md y ahora comprueba la batería de pruebas.
 * Si una falla, no la relajes para que pase: corrige el código o acuerda antes el cambio de la regla.
 */
@AnalyzeClasses(packages = "es.thirdparent", importOptions = ImportOption.DoNotIncludeTests.class)
class ReglasArquitecturaTest {

    /** Se usan jakarta.persistence, jakarta.validation y jakarta.servlet, nunca sus equivalentes javax.*. */
    @ArchTest
    static final ArchRule sinApisJavax = noClasses()
            .should().dependOnClassesThat()
            .resideInAnyPackage("javax.persistence..", "javax.validation..", "javax.servlet..")
            .because("el proyecto usa las APIs jakarta.* de Spring Boot");

    /** El proyecto no usa MapStruct. */
    @ArchTest
    static final ArchRule sinMapStruct = noClasses()
            .should().dependOnClassesThat().resideInAPackage("org.mapstruct..")
            .because("el proyecto no usa MapStruct");

    /**
     * Las dependencias se inyectan por constructor. Mientras ninguna clase tenga campos, la regla no tiene nada que
     * comprobar y no debe fallar por ello.
     */
    @ArchTest
    static final ArchRule sinInyeccionDeDependenciasEnCampos = noFields()
            .should().beAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
            .orShould().beAnnotatedWith("jakarta.inject.Inject")
            .orShould().beAnnotatedWith("jakarta.annotation.Resource")
            .because("las dependencias se inyectan por constructor")
            .allowEmptyShould(true);

    /**
     * La web habla con servicios: ni los controladores ni sus @ControllerAdvice usan repositorios. La lógica y
     * las transacciones viven en los servicios de cada funcionalidad.
     */
    @ArchTest
    static final ArchRule controladoresSinRepositorios = noClasses()
            .that().resideInAPackage("..controller..")
            .or().areAnnotatedWith("org.springframework.stereotype.Controller")
            .or().areAnnotatedWith("org.springframework.web.bind.annotation.RestController")
            .or().areAnnotatedWith("org.springframework.web.bind.annotation.ControllerAdvice")
            .or().areAnnotatedWith("org.springframework.web.bind.annotation.RestControllerAdvice")
            .should().dependOnClassesThat().resideInAPackage("..repository..")
            .because("los controladores acceden a los datos a través de un servicio");
}
