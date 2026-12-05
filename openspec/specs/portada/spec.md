# portada Specification

## Purpose

Fija qué muestra la portada pública de ThirdParent y cómo se comporta: el mensaje principal, las etapas de la crianza, el compromiso de privacidad y la acción para empezar. Quién puede entrar a cada ruta pertenece a la spec de acceso.

## Requirements

### Requirement: Portada en la raíz
La web SHALL servir la portada en `/` a cualquier visitante, sin iniciar sesión, en español. La primera pantalla MUST mostrar el titular, una frase que explica para qué sirve la web y la acción «Crear mi familia».

#### Scenario: Visitante sin sesión
- **WHEN** un visitante sin sesión abre `/`
- **THEN** ve la portada con el titular «Un tercer par de manos para criar.» y la acción «Crear mi familia»

### Requirement: Etapas de la crianza
La portada SHALL presentar las etapas de la crianza en orden, desde la espera hasta la adolescencia, cada una con los temas en los que ayuda la web. Con JavaScript, las etapas SHALL elegirse con pestañas accesibles por teclado; sin JavaScript, MUST verse todas como una lista.

#### Scenario: Sin JavaScript
- **GIVEN** un navegador sin JavaScript
- **WHEN** el visitante abre `/`
- **THEN** ve las cinco etapas, de «Preparar la llegada» a «Adolescencia», una detrás de otra

### Requirement: Compromiso de privacidad
La portada SHALL explicar que los datos de los hijos pertenecen a su familia: solo la familia los ve y los cambia, se piden los justos y no se ceden a terceros.

#### Scenario: Sección de privacidad
- **WHEN** un visitante abre `/`
- **THEN** ve la sección «Los datos de tus hijos son tuyos.»

### Requirement: Ejemplos de producto
Los ejemplos de producto de la portada MUST ser ilustrativos y no SHALL mostrar datos de ninguna familia real. La portada MUST NOT mostrar cifras, precios ni testimonios que no existan. El ejemplo de la primera pantalla SHALL reproducir la agenda de la familia: días con su comida del cole, lo que pasa como tarjeta con su hora y lo que hay que preparar como nota punteada, cada cosa con el nombre y el color de su hijo.

#### Scenario: Agenda de ejemplo
- **WHEN** un visitante abre `/`
- **THEN** junto al titular ve una agenda de ejemplo con los carriles «Lo que pasa» y «Lo que hay que preparar»

#### Scenario: Ejemplo con lector de pantalla
- **WHEN** un visitante con lector de pantalla llega a la agenda de ejemplo
- **THEN** se le indica que es un ejemplo con datos inventados
