# PetSalud – Backend de microservicios

Backend de la clínica veterinaria PetSalud, construido como un conjunto de microservicios Spring Boot con seguridad JWT por roles, pruebas automatizadas, documentación OpenAPI y respuestas HATEOAS.

Evaluación Final Transversal – Desarrollo Backend II (PBY2202) – Grupo 12.

## Arquitectura

![Arquitectura](docs/arquitectura.png)

```
                         Cliente (Postman, Swagger UI, app)
                                        |
                                        v
                         +-----------------------------+
                         |   api-gateway  :8080        |
                         |   rutas /api/** + Swagger   |
                         +-----------------------------+
                           |             |            |
              /api/auth    |  /api/mascotas, citas,   |  /api/productos, ventas,
              /api/usuarios|  expedientes,            |  recompensas, notificaciones,
                           |  recordatorios           |  pedidos, reportes
                           v             v            v
                  +-------------+  +-------------+  +-------------+
                  | ms-usuarios |  | ms-clinica  |  | ms-comercio |
                  |    :8081    |<-|    :8082    |->|    :8083    |
                  +-------------+  +-------------+  +-------------+
                         |               |                |
                  petsalud_usuarios  petsalud_clinica  petsalud_comercio   (MySQL)
```

| Módulo | Puerto | Responsabilidad |
|---|---|---|
| `api-gateway` | 8080 | Punto de entrada único. Enruta cada ruta al microservicio correcto y publica un Swagger UI unificado. |
| `ms-usuarios` | 8081 | Registro, login (emite el JWT), perfiles y gestión de roles. |
| `ms-clinica` | 8082 | Mascotas, agendamiento de citas con control de disponibilidad, historial médico y recordatorios automáticos. |
| `ms-comercio` | 8083 | Inventario en tiempo real por sucursal, ventas, pedidos automáticos a proveedores, puntos, notificaciones y reportes. |
| `petsalud-common` | – | Librería compartida: filtro JWT, configuración de seguridad, manejo de errores, validador anti-XSS, ayudas OpenAPI y HATEOAS. |

Cada microservicio tiene su propia base de datos y valida el token por su cuenta. Los servicios se comunican por HTTP con un token de servicio de corta duración (rol `SERVICIO`):

- `ms-clinica` consulta a `ms-usuarios` que el propietario sea cliente y que el veterinario tenga rol `EMPLEADO`.
- `ms-clinica` envía los recordatorios como notificaciones a `ms-comercio`.

## Requisitos

- Java 17 o superior
- MySQL 8 en `localhost:3306` (las bases se crean solas)
- No hace falta instalar Maven: se usa `mvnw`

## Configuración

1. Copiar `.env.example` como `.env` en la carpeta raíz.
2. Completar la clave de MySQL, un `JWT_SECRET` en Base64 de al menos 32 bytes y las claves iniciales del gerente y del empleado.

El archivo `.env` está en `.gitignore`: las credenciales nunca se suben al repositorio.

## Ejecución

En Windows, desde la carpeta del proyecto:

```powershell
powershell -ExecutionPolicy Bypass -File .\iniciar.ps1
```

El script compila e inicia los 4 servicios, cada uno en su ventana. También se pueden iniciar a mano:

```bash
./mvnw install -DskipTests
./mvnw -pl ms-usuarios spring-boot:run
./mvnw -pl ms-clinica spring-boot:run
./mvnw -pl ms-comercio spring-boot:run
./mvnw -pl api-gateway spring-boot:run
```

## Documentación de la API

- Swagger UI unificado: http://localhost:8080/swagger-ui.html (selector arriba a la derecha: Usuarios, Clínica, Comercio)
- Contratos OpenAPI 3: `http://localhost:8080/docs/{usuarios|clinica|comercio}/v3/api-docs`

Para probar en Swagger: ejecutar `POST /api/auth/login`, copiar el `token` y pegarlo en **Authorize**. La autorización se conserva al cambiar de microservicio en el selector.

Todas las respuestas usan HAL (`application/hal+json`). Los enlaces de `_links` cambian según el rol y el estado del recurso: por ejemplo, una cita cancelada ya no ofrece `cancelar`, y solo el personal ve `actualizar-estado`. Los enlaces entre microservicios (de una mascota a su propietario, de una venta al cliente) apuntan al gateway.

## Seguridad

| Medida | Implementación |
|---|---|
| Autenticación | JWT HS256 firmado (emisor `clinica-petsalud`, 1 hora), sin sesión en servidor |
| Contraseñas | BCrypt con factor 12; nunca se devuelven en las respuestas |
| Autorización | Roles `CLIENTE`, `EMPLEADO`, `GERENTE` con `@PreAuthorize` en cada endpoint, más reglas de propiedad (un cliente solo ve sus mascotas, citas, compras y mensajes) |
| Llamadas internas | Token de servicio de 5 minutos con rol `SERVICIO`, solo aceptado en los endpoints internos |
| XSS | Validador `@TextoSeguro` en todos los textos de entrada y cabecera Content-Security-Policy |
| SQL Injection | Spring Data JPA con consultas parametrizadas; no hay SQL concatenado |
| CSRF | Desactivado de forma justificada: la API no usa cookies, el token viaja en la cabecera `Authorization` |
| Integridad | Ventas y reservas en transacciones; una cita no se agenda si el veterinario ya tiene otra a menos de 30 minutos (409) |
| Monitoreo | Registro de login fallido, accesos denegados, entradas rechazadas y alerta de fuerza bruta en `logs/` |

## Pruebas

```bash
./mvnw clean verify
```

Ejecuta las pruebas unitarias (Mockito) y de integración (MockMvc con base H2 en memoria) de todos los módulos. El reporte de cobertura JaCoCo de cada módulo queda en `<modulo>/target/site/jacoco/index.html`.

La colección `postman/PetSalud-Microservicios.postman_collection.json` prueba el sistema completo a través del gateway: autenticación, flujo clínico, compras, recordatorios entre microservicios, seguridad y documentación. Antes de correrla se deben completar las variables `gerentePassword` y `empleadoPassword`.

## Estructura

```
petsalud-microservicios/
├── pom.xml                 POM padre (versiones y módulos)
├── petsalud-common/        librería compartida
├── ms-usuarios/
├── ms-clinica/
├── ms-comercio/
├── api-gateway/
├── postman/                colección de pruebas de integración
├── docs/                   diagrama y material del informe
├── iniciar.ps1             inicia los 4 servicios
└── .env.example            plantilla de configuración
```

## Equipo

Grupo 12: María Florencia Burgos y Matías Yañez.
