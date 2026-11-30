# PetSalud — Backend REST API

Proyecto académico de **Desarrollo Backend II**, Duoc UC, Semana 6.

El sistema PetSalud centraliza la gestión de usuarios, mascotas, citas veterinarias, expedientes médicos, productos y ventas. El proyecto incorpora pruebas automatizadas y mejoras de seguridad e integridad de datos a partir de los defectos identificados durante su ejecución.

## 1. Objetivos

- Implementar y ejecutar pruebas automatizadas de servicios, controladores y seguridad.
- Validar los escenarios exitosos, errores y restricciones de las funcionalidades principales: Cita, ExpedienteMedico, Mascota y Venta.
- Medir la cobertura del código mediante JaCoCo.
- Identificar defectos, corregirlos y ejecutar pruebas de regresión.
- Reforzar la autenticación, la autorización por roles y el control de acceso a recursos individuales.

## 2. Tecnologías

| Tecnología | Propósito |
| --- | --- |
| Java 17 | Lenguaje de desarrollo |
| Spring Boot 3.3.6 | Aplicación backend REST |
| Spring Web | Controladores y endpoints HTTP |
| Spring Data JPA / Hibernate | Persistencia de entidades |
| Spring Security | Autenticación HTTP Basic, autorización y protección CSRF |
| BCrypt | Hash de contraseñas |
| MySQL | Base de datos de la aplicación |
| H2 | Base de datos en memoria para el perfil de pruebas |
| Maven / Maven Wrapper | Dependencias, compilación y ejecución de pruebas |
| JUnit 5 | Diseño y ejecución de pruebas |
| Mockito | Simulación de dependencias |
| MockMvc / Spring Security Test | Pruebas de endpoints y seguridad |
| JaCoCo 0.8.12 | Medición y reporte de cobertura |
| Lombok | Reducción de código repetitivo en entidades |

## 3. Arquitectura

La aplicación utiliza una arquitectura por capas, separando las responsabilidades de exposición HTTP, lógica de negocio y persistencia.

```mermaid
flowchart TD
    A[Cliente HTTP] --> B[Spring Security]
    B --> C[Controller]
    C --> D[Service / ServiceImpl]
    D --> E[Repository]
    E --> F[(MySQL)]
    E -. Perfil de pruebas .-> G[(H2 en memoria)]
```

### Estructura principal

```text
backendpetsalud/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── src/
│   ├── main/
│   │   ├── java/com/petsalud/backendpetsalud/
│   │   │   ├── controller/
│   │   │   ├── entity/
│   │   │   ├── repository/
│   │   │   ├── security/
│   │   │   ├── service/
│   │   │   └── BackendpetsaludApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       ├── java/com/petsalud/backendpetsalud/
│       │   ├── controller/
│       │   ├── security/
│       │   ├── service/
│       │   └── BackendpetsaludApplicationTests.java
│       └── resources/
│           └── application-test.properties
├── target/                     # Generado por Maven; no versionar
└── README.md
```

## 4. Instalación y ejecución

### Requisitos

- JDK 17.
- Git y una terminal (Git Bash, PowerShell o equivalente).
- MySQL para ejecutar la aplicación con su perfil habitual.
- Conexión a Internet para la primera descarga de dependencias de Maven.

Desde la raíz del repositorio:

```bash
java -version
./mvnw -version
```

En Windows PowerShell, sustituir `./mvnw` por `.\mvnw.cmd` en los comandos de Maven.

### Configuración de MySQL

Crear una base de datos local, si aún no existe:

```sql
CREATE DATABASE IF NOT EXISTS petsalud_db;
```

Revisar `src/main/resources/application.properties` y configurar las credenciales de la instalación local. Como alternativa, Spring Boot permite suministrarlas mediante variables de entorno. Ejemplo en Git Bash:

```bash
export SPRING_DATASOURCE_URL='jdbc:mysql://localhost:3306/petsalud_db'
export SPRING_DATASOURCE_USERNAME='tu_usuario'
export SPRING_DATASOURCE_PASSWORD='tu_password'
```

Los valores son ejemplos y deben reemplazarse por los correspondientes al entorno local. No publicar contraseñas reales ni otros secretos en GitHub.

### Iniciar la aplicación

```bash
./mvnw spring-boot:run
```

Si no se ha configurado otro puerto, la API estará disponible en `http://localhost:8080`.

## 5. Funcionalidades y endpoints principales

| Método | Endpoint | Descripción |
| --- | --- | --- |
| POST | `/api/usuarios/registro` | Registrar un cliente |
| GET | `/api/usuarios/{id}` | Consultar usuario (ADMIN) |
| GET | `/api/usuarios` | Listar usuarios (ADMIN) |
| POST | `/api/citas` | Agendar cita |
| GET | `/api/citas/{id}` | Consultar cita |
| PUT | `/api/citas/{id}/estado` | Actualizar estado |
| DELETE | `/api/citas/{id}` | Cancelar cita |
| GET | `/api/citas/mascota/{mascotaId}` | Listar citas de una mascota |
| GET | `/api/citas/veterinario/{veterinarioId}` | Consultar agenda veterinaria |
| GET | `/api/citas/entre-fechas` | Consultar citas por rango de fechas (ADMIN) |
| POST | `/api/expedientes` | Registrar atención médica |
| GET | `/api/expedientes/{id}` | Consultar registro médico |
| GET | `/api/expedientes/mascota/{mascotaId}` | Consultar historial clínico |
| DELETE | `/api/expedientes/{id}` | Eliminar registro (ADMIN) |
| GET | `/api/ventas` | Listar ventas (ADMIN) |

El listado anterior recoge endpoints principales y no pretende ser un inventario exhaustivo. Las operaciones de mascotas y ventas también incluyen controles de propiedad. Las solicitudes de modificación protegidas por CSRF requieren el token correspondiente; las pruebas MockMvc lo simulan mediante `csrf()`.

### Política de autorización implementada

| Recurso | CLIENTE | VETERINARIO | ADMIN |
| --- | --- | --- | --- |
| Usuarios | Registro público como cliente | Sin administración de usuarios | Administración |
| Mascotas | Gestión de mascotas propias | Sin gestión directa | Acceso administrativo |
| Citas | Agendar, consultar y cancelar citas propias | Consultar, actualizar y cancelar citas asignadas; consultar agenda propia | Acceso administrativo |
| Expedientes | Acceso directo denegado | Crear a su nombre y consultar pacientes asignados | Crear, consultar y eliminar |
| Ventas | Operaciones permitidas sobre ventas propias | Acceso comercial denegado | Acceso administrativo |

La asignación clínica se comprueba mediante citas asociadas al veterinario y a la mascota. Los estados Agendada, Confirmada, Atendida y Completada permiten establecer esta relación; una cita Cancelada no concede acceso por sí sola.

## 6. Metodología de pruebas

Se siguió un ciclo de identificación de escenarios, diseño de pruebas, ejecución, análisis de fallos, corrección del código y regresión.

- **Servicios:** JUnit 5 y Mockito, con repositorios simulados. Se comprueba la lógica de negocio, las excepciones y las interacciones con las dependencias.
- **Controladores:** `@WebMvcTest`, MockMvc y `@MockBean`. Se evalúan respuestas HTTP, parámetros, permisos y ejecución o rechazo de las operaciones.
- **Seguridad:** Spring Security Test, autenticación HTTP Basic, autoridades y verificación de contraseñas BCrypt.
- **Contexto:** `@SpringBootTest` con `@ActiveProfiles("test")` y H2 para comprobar la inicialización de Spring Boot sin depender de MySQL.

### Distribución de pruebas diseñadas

| Clase | Cantidad |
| --- | ---: |
| CitaServiceTest | 18 |
| ExpedienteMedicoServiceTest | 13 |
| MascotaServiceTest | 16 |
| VentaServiceTest | 16 |
| UsuarioServiceTest | 14 |
| CitaControllerTest | 11 |
| CitaAutorizacionTest | 11 |
| ExpedienteMedicoControllerTest | 19 |
| MascotaControllerTest | 14 |
| VentaControllerTest | 13 |
| UsuarioControllerTest | 8 |
| SecurityConfigTest | 5 |
| UsuarioDetailsServiceTest | 6 |
| BackendpetsaludApplicationTests | 1 |
| **Total** | **165** |

### Ejecutar todas las pruebas

```bash
./mvnw clean test
```

El proyecto utiliza `src/test/resources/application-test.properties` para configurar el perfil de pruebas con H2. De este modo, la prueba de inicialización del contexto no necesita una instancia MySQL externa.

### Ejecutar pruebas específicas

```bash
./mvnw test -Dtest=CitaServiceTest
./mvnw test -Dtest=CitaControllerTest,CitaAutorizacionTest
./mvnw test -Dtest=ExpedienteMedicoControllerTest
./mvnw test -Dtest=SecurityConfigTest
```

## 7. Resultados de cobertura

El último reporte de JaCoCo obtenido el **30 de noviembre de 2026** muestra los siguientes indicadores:

| Indicador | Total | Cubierto | Sin cubrir | Cobertura |
| --- | ---: | ---: | ---: | ---: |
| Instrucciones | 2.353 | 1.936 | 417 | 82% |
| Ramas | 252 | 189 | 63 | 75% |
| Líneas | 678 | 565 | 113 | 83,33% |
| Métodos | 177 | 132 | 45 | 74,58% |
| Clases contabilizadas | 21 | 21 | 0 | 100%* |

\* Todas las clases contabilizadas por el reporte tienen alguna instrucción cubierta; esto no significa que todos sus métodos o escenarios estén probados.

### Cobertura por paquete

| Paquete | Instrucciones | Ramas |
| --- | ---: | ---: |
| Service | 76% | 77% |
| Controller | 83% | 73% |
| Security | 96% | No aplica |
| Entity | 100% | No aplica |
| Aplicación principal | 37% | No aplica |
| **Total** | **82%** | **75%** |

### Evolución de los resultados

| Indicador | Antes del último refuerzo de autorización | Último reporte |
| --- | ---: | ---: |
| Cobertura global de instrucciones | 78% | 82% |
| Cobertura de instrucciones en controladores | 76% | 83% |
| Ramas cubiertas | 100 de 128 | 189 de 252 |
| Cobertura global de ramas | 78% | 75% |

La cobertura de instrucciones aumentó cuatro puntos porcentuales. Aunque la cobertura porcentual de ramas disminuyó, se cubrieron 89 ramas adicionales tras incorporar nuevas condiciones de autorización. El aumento de la complejidad explica la necesidad de considerar tanto los porcentajes como las cantidades absolutas.

Se obtuvo `BUILD SUCCESS` según la ejecución comunicada. El total diseñado es de 165 pruebas; el conteo exacto de pruebas ejecutadas, fallos, errores y omitidas debe contrastarse con el resumen final de Maven/Surefire antes de registrar la cifra como resultado definitivo.

### Consultar los reportes

Después de ejecutar `./mvnw clean test`:

- Reporte HTML JaCoCo: `target/site/jacoco/index.html`.
- Reporte XML JaCoCo: `target/site/jacoco/jacoco.xml`.
- Reportes de ejecución Surefire: `target/surefire-reports/`.

En Git Bash sobre Windows:

```bash
start target/site/jacoco/index.html
```

## 8. Defectos identificados y mejoras implementadas

| Componente | Defecto identificado | Corrección implementada |
| --- | --- | --- |
| Usuario | Almacenamiento de contraseña sin hash y posibilidad de registrar roles privilegiados | Hash BCrypt y asignación de rol CLIENTE en el registro público |
| Usuario | Exposición de contraseña en respuestas y acceso no autorizado a usuarios | Propiedad de solo escritura en JSON y protección de endpoints administrativos |
| Mascota | Datos obligatorios inválidos, cambio de relaciones y eliminación con antecedentes asociados | Validación de atributos, preservación del propietario y relaciones durante la actualización, protección de eliminación |
| Mascota | Acceso a recursos pertenecientes a otros propietarios | Comprobación del correo del propietario frente al usuario autenticado |
| Cita | Fechas pasadas, usuarios no veterinarios, conflictos de horario y estados inválidos | Validaciones de fecha futura, rol, disponibilidad por horario exacto y estados admitidos |
| Cita | Ocho escenarios de acceso no autorizado detectados mediante MockMvc | Verificación de propiedad, veterinario asignado y permisos administrativos |
| ExpedienteMedico | Registros clínicos incompletos o asociados a usuarios no veterinarios | Validación de descripción, diagnóstico, tratamiento y rol profesional |
| ExpedienteMedico | Seis escenarios de autorización clínica insuficiente | Verificación de asignación e identidad, exclusión de citas canceladas y eliminación reservada al administrador |
| ExpedienteMedico | Riesgo de aceptar identificadores y relaciones arbitrarios durante la creación | Construcción de un registro nuevo con los campos clínicos permitidos |
| Venta | Descuento parcial de stock ante productos inválidos o sin existencias | Validación previa de todos los productos y operación transaccional |
| Venta | Ventas vacías, precios inválidos y acceso a ventas ajenas | Validación de datos y autorización por propietario |
| Entorno de pruebas | Error de conexión MySQL durante `contextLoads` | Perfil de pruebas independiente con H2 |

Las pruebas de regresión permiten comprobar que las correcciones no alteran los escenarios funcionales previamente evaluados. La protección adicional de asignación masiva en expedientes no cuenta con una prueba específica en el conjunto actual.

## 9. Limitaciones y recomendaciones

- La cobertura global no equivale a una garantía de ausencia de defectos. Las funcionalidades de Producto, Notificacion y Recompensa no recibieron el mismo nivel de pruebas directas que las entidades principales.
- Las pruebas con Mockito no demuestran por sí solas el comportamiento de transacciones, concurrencia o restricciones en una base de datos MySQL real. Se recomienda complementar con pruebas de integración de persistencia.
- La disponibilidad de citas se comprueba por coincidencia exacta de horario; se recomienda incorporar duración, solapamiento y control de concurrencia.
- Una cita completada mantiene el acceso clínico según la política implementada. Para producción se recomienda gestionar asignaciones clínicas con vigencia, revocación y auditoría.
- Se recomienda extender el uso de DTOs y controles de asignación masiva a las demás entidades, revisar las eliminaciones en cascada y utilizar manejo centralizado de errores.
- Para un entorno productivo, se recomienda utilizar HTTPS, gestionar secretos fuera del repositorio y realizar una revisión integral de seguridad.

