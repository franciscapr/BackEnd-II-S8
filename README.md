# PetSalud · Desarrollo Backend II · EFT semana 9

La rama de entrega es `semana-9-eft`. El [documento de la semana 6](docs/README-semana6.md) conserva la evolución del proyecto. Para conocer los resultados actuales, ejecuta las dos verificaciones siguientes.

## Verificación en Git Bash

Usa JDK 17 y Maven Wrapper desde la raíz del repositorio. Detén los JAR en ejecución antes de usar clean en Windows. Las pruebas de integración del backend usan H2.

```bash
./mvnw clean verify && ./mvnw -f ms-reportes/pom.xml clean verify
```

Cada aplicación guarda los resultados en su propia carpeta target. Consulta surefire-reports para los conteos y site/jacoco/index.html para la cobertura. Conserva la salida de ambas ejecuciones.

## Inicio local

Crea la base MySQL `petsalud_db` y usa una cuenta con permisos para el esquema de demostración. Define DB_USER y DB_PASSWORD para el backend. Las dos aplicaciones deben compartir la misma JWT_SECRET, generada una sola vez por sesión. Usa datos ficticios y excluye credenciales y tokens de las evidencias.

```bash
read -rp "Usuario MySQL: " DB_USER
read -rsp "Contraseña MySQL: " DB_PASSWORD
echo
export DB_USER DB_PASSWORD
export JWT_SECRET="$(openssl rand -base64 32)"
java -jar target/backendpetsalud-0.0.1-SNAPSHOT.jar > /tmp/petsalud.log 2>&1 &
env -u DB_PASSWORD -u DB_USER java -jar ms-reportes/target/ms-reportes-1.0.0.jar > /tmp/reportes.log 2>&1 &
```

Comprueba el inicio de ambos servidores en sus registros. El principal usa [Swagger en 8080](http://localhost:8080/swagger-ui/index.html). Reportes usa [Swagger en 8081](http://localhost:8081/swagger-ui/index.html) y consulta las ventas del principal mediante HTTP con el JWT recibido.

## Demostración

1. En 8080 envía POST /api/login con email y password de una cuenta de prueba. El registro público asigna CLIENTE. Para administrar inventario y ver reportes se necesita una cuenta ADMIN previamente configurada.
2. En 8081 consulta GET /api/reportes/comercial sin credenciales, luego con el JWT de CLIENTE y finalmente con ADMIN. Se esperan 401, 403 y 200. Compara ingresos y cantidades con GET /api/ventas en 8080. El reporte devuelve un enlace HAL a su propio recurso.
3. En 8080 usa ADMIN para crear un producto con 30 unidades y registrar 5 en POST /api/admin/inventario. Envía productoId, sucursal VINA_DEL_MAR, stock 5, stockMinimo 5, cantidadReposicion 15 y proveedor de prueba. La asignación distribuye unidades existentes.
4. Registra una venta en POST /api/ventas?usuarioId=ID_CLIENTE&sucursal=VINA_DEL_MAR con una lista JSON de identificadores de productos. Si se vende una unidad del producto anterior, se esperan 29 unidades globales y 4 en la sucursal. Para un precio de $14.990 se esperan 14 puntos.
5. Consulta GET /api/admin/inventario/pedidos/pendientes y confirma el pedido con PUT /api/admin/inventario/pedidos/ID/recibir. Se esperan 44 unidades globales y 19 en la sucursal. Una segunda recepción debe rechazarse.
6. Para los recordatorios, registra una cita agendada o confirmada dentro de las próximas 24 horas y revisa las notificaciones del propietario tras un ciclo de un minuto.

## Actualizar la documentación

Con ambos servidores en ejecución, exporta las especificaciones desde las aplicaciones actuales. El archivo histórico petsalud-openapi.json debe regenerarse antes de la entrega.

```bash
curl -fsS http://localhost:8080/v3/api-docs -o petsalud-openapi.json
curl -fsS http://localhost:8081/v3/api-docs -o ms-reportes/openapi.json
```

El informe debe separar los resultados observados de los esperados. El reporte comercial actual agrupa productos e ingresos. Los pedidos se registran internamente y los avisos dependen de citas existentes.
