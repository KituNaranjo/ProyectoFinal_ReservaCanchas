# E1 · DOCUMENTO DE ARQUITECTURA

## Sistema de Reserva de Canchas Deportivas — Pádel · Tenis · Básquet

**Maestría en Ingeniería de Software** · Desarrollo de Aplicaciones Empresariales
**Proyecto integrador** · 2026

---

## Tabla de contenido

1. [Resumen de la solución](#1-resumen-de-la-solución)
2. [Vista general de la arquitectura](#2-vista-general-de-la-arquitectura)
3. [Arquitectura de frontend — microfrontends](#3-arquitectura-de-frontend--microfrontends)
4. [Arquitectura de backend — microservicios](#4-arquitectura-de-backend--microservicios)
5. [Modelo de datos](#5-modelo-de-datos)
6. [Seguridad y autenticación](#6-seguridad-y-autenticación)
7. [Trazabilidad de las reglas de negocio](#7-trazabilidad-de-las-reglas-de-negocio)
8. [Flujos principales](#8-flujos-principales)
9. [Decisiones de arquitectura y sus alternativas](#9-decisiones-de-arquitectura-y-sus-alternativas)
10. [Mapa de código](#10-mapa-de-código)

---

## 1. Resumen de la solución

El sistema permite a un **usuario final** consultar la disponibilidad de las canchas del complejo, crear reservas sobre bloques horarios y cancelar las propias; y a un **administrador** gestionar el catálogo de canchas, los bloqueos de mantenimiento, las reservas de todo el sistema, los usuarios y los reportes de uso.

La solución se construyó sobre dos patrones arquitectónicos:

| Capa | Patrón | Tecnología |
|---|---|---|
| Frontend | Microfrontends con Module Federation | React 18 + Rsbuild 2 + `@module-federation/rsbuild-plugin` |
| Backend | Microservicios con API REST | Java 21 + Spring Boot 3.3.5 |
| Entrada | API Gateway | Spring Cloud Gateway 2023.0.3 |
| Persistencia | Database per Service | PostgreSQL 16 (tres bases independientes) |
| Empaquetado | Contenedores | Docker + Docker Compose |

---

## 2. Vista general de la arquitectura

```mermaid
flowchart TB
    subgraph Navegador["Navegador del usuario"]
        SHELL["shell (host)<br/>:3000<br/>layout · sesión · enrutado"]
        MFR["mf-reservas<br/>:3001"]
        MFA["mf-administracion<br/>:3002"]
        MFP["mf-reportes<br/>:3003"]
        SHELL -. "Module Federation<br/>(carga en tiempo de ejecución)" .-> MFR
        SHELL -. "Module Federation" .-> MFA
        SHELL -. "Module Federation" .-> MFP
    end

    GW["API Gateway<br/>Spring Cloud Gateway :8080"]

    subgraph Servicios["Microservicios Spring Boot"]
        USU["ms-usuarios :8081<br/>autenticación · roles"]
        CAN["ms-canchas :8082<br/>catálogo · horarios"]
        RES["ms-reservas :8083<br/>disponibilidad · RN-01..RN-08"]
        REP["ms-reportes :8084<br/>indicadores (sin BD)"]
    end

    subgraph Datos["PostgreSQL 16"]
        DBU[("usuarios_db")]
        DBC[("canchas_db")]
        DBR[("reservas_db")]
    end

    SHELL -->|REST + JWT| GW
    MFR -->|REST + JWT| GW
    MFA -->|REST + JWT| GW
    MFP -->|REST + JWT| GW

    GW --> USU
    GW --> CAN
    GW --> RES
    GW --> REP

    USU --> DBU
    CAN --> DBC
    RES --> DBR

    RES -->|"HTTP/REST<br/>horarios y bloqueos"| CAN
    REP -->|"HTTP/REST<br/>agregados"| RES
    REP -->|"HTTP/REST<br/>catálogo"| CAN
```

Puntos clave que se leen en el diagrama:

- **Ningún microservicio accede a la base de datos de otro.** Las flechas hacia PostgreSQL son exclusivas: `ms-reservas` es el único que toca `reservas_db`.
- **`ms-reportes` no tiene base de datos.** Compone sus indicadores llamando por REST a `ms-reservas` y `ms-canchas`. Es el ejemplo más claro de independencia de datos del proyecto.
- **El shell es el único que autentica.** Los remotes reciben un cliente HTTP ya configurado y nunca ven el token.

---

## 3. Arquitectura de frontend — microfrontends

### 3.1 Composición

| Microfrontend | Tipo | Puerto | Responsabilidad | Módulo expuesto |
|---|---|---|---|---|
| `shell` | **Host** | 3000 | Layout, cabecera, navegación, autenticación, enrutado y carga de remotes | — |
| `mf-reservas` | Remote | 3001 | Consulta de disponibilidad, creación y cancelación de reservas propias | `./App` |
| `mf-administracion` | Remote | 3002 | ABM de canchas, bloqueos de mantenimiento, reservas globales y usuarios | `./App` |
| `mf-reportes` | Remote | 3003 | Tablero de ocupación, reservas por periodo, cancelaciones y demanda | `./App` |

### 3.2 Configuración de Module Federation

El host declara los remotes por URL, no por dependencia de compilación:

```ts
// frontend/shell/rsbuild.config.ts
pluginModuleFederation({
  name: 'shell',
  remotes: {
    mf_reservas:       `mf_reservas@${MF_RESERVAS_URL}/remoteEntry.js`,
    mf_administracion: `mf_administracion@${MF_ADMINISTRACION_URL}/remoteEntry.js`,
    mf_reportes:       `mf_reportes@${MF_REPORTES_URL}/remoteEntry.js`,
  },
  shared: {
    react:       { singleton: true, requiredVersion: '^18.3.1' },
    'react-dom': { singleton: true, requiredVersion: '^18.3.1' },
  },
})
```

Cada remote solo publica su fachada:

```ts
// frontend/mf-reservas/rsbuild.config.ts
pluginModuleFederation({
  name: 'mf_reservas',
  filename: 'remoteEntry.js',
  exposes: { './App': './src/App.tsx' },
  shared: { react: { singleton: true }, 'react-dom': { singleton: true } },
})
```

`react` y `react-dom` se comparten como **singleton**: si cada remote cargara su propia copia de React, los hooks fallarían al montarse dentro del host.

### 3.3 Contrato entre el host y los remotes

El acoplamiento entre módulos se reduce deliberadamente a **una sola interfaz de tipos**, sin código ejecutable:

```ts
export interface Sesion {
  usuario: Usuario;
  esAdministrador: boolean;
  api: ClienteApi;          // cliente HTTP ya autenticado que entrega el host
  cerrarSesion: () => void;
}
```

El host monta cada remote pasándole esa sesión:

```tsx
<RemotoMF nombre="mf-reservas" cargar={() => import('mf_reservas/App')} sesion={sesion} />
```

Consecuencias de este diseño:

- Los remotes **no conocen la URL del gateway** ni gestionan el token JWT.
- El contrato se replica como archivo de tipos en cada remote, de modo que **ningún remote necesita compilar contra el shell** para desplegarse.
- Un fallo de carga de un remote queda contenido por un *error boundary* (`RemotoMF`): el shell sigue operativo y muestra qué módulo falló.

### 3.4 Independencia real de cada microfrontend

Cada remote incluye `src/ModoAutonomo.tsx`, un envoltorio que **no se expone por Module Federation**. Al levantar el módulo en su propio puerto (`npm run dev` en `frontend/mf-reservas`), este envoltorio pide credenciales, construye la misma `Sesion` que le daría el shell y monta exactamente el mismo componente `App`.

Es la demostración práctica del requisito de que cada microfrontend se desarrolle y despliegue de forma independiente.

### 3.5 Carga bajo demanda

Las rutas del host usan `React.lazy` sobre el import dinámico del remote. El bundle de `mf-reportes` no se descarga hasta que el administrador entra en `/reportes`.

---

## 4. Arquitectura de backend — microservicios

### 4.1 Responsabilidades

| Microservicio | Puerto | Responsabilidad | Base de datos | Depende de |
|---|---|---|---|---|
| `ms-usuarios` | 8081 | Registro, login, emisión de JWT, gestión de usuarios y roles | `usuarios_db` | — |
| `ms-canchas` | 8082 | Deportes, canchas, horarios de atención, bloqueos de mantenimiento | `canchas_db` | — |
| `ms-reservas` | 8083 | Grilla de disponibilidad, creación y cancelación de reservas, RN-01 a RN-08 | `reservas_db` | `ms-canchas` |
| `ms-reportes` | 8084 | Ocupación, reservas por periodo, cancelaciones y demanda | *ninguna* | `ms-reservas`, `ms-canchas` |
| `gateway` | 8080 | Enrutado por prefijo y CORS centralizado | — | los cuatro |

### 4.2 Rutas del gateway

| Prefijo | Destino |
|---|---|
| `/api/auth/**`, `/api/usuarios/**` | `ms-usuarios` |
| `/api/canchas/**`, `/api/deportes/**` | `ms-canchas` |
| `/api/reservas/**`, `/api/disponibilidad/**` | `ms-reservas` |
| `/api/reportes/**` | `ms-reportes` |

El gateway **no valida el token**: cada microservicio sigue siendo seguro aunque se lo invoque directamente en su puerto. Esto evita el antipatrón de un gateway que se convierte en el único punto donde vive la seguridad.

### 4.3 Comunicación entre microservicios

Es **síncrona sobre HTTP/REST** mediante `RestClient` (Spring 6.1), con dos reglas:

1. **Propagación de identidad.** Cada llamada reenvía la cabecera `Authorization` de la petición original, de modo que el servicio destino aplica sus propias reglas de autorización con la identidad del usuario real, en lugar de una credencial técnica compartida.
2. **Degradación explícita.** Si el servicio destino no responde, se traduce a **HTTP 503** con un mensaje accionable, y no a un 500 genérico.

```mermaid
sequenceDiagram
    actor U as Usuario final
    participant S as shell + mf-reservas
    participant G as gateway
    participant R as ms-reservas
    participant C as ms-canchas
    participant DB as reservas_db

    U->>S: Selecciona cancha y fecha
    S->>G: GET /api/disponibilidad?canchaId=1&fecha=...
    G->>R: (enruta)
    R->>C: GET /api/canchas/1  (horario de atención)
    R->>C: GET /api/canchas/1/bloqueos?fecha=...
    R->>DB: SELECT reservas CONFIRMADAS de la fecha
    R-->>S: Grilla de bloques con estado
    U->>S: Pulsa un bloque DISPONIBLE
    S->>G: POST /api/reservas
    G->>R: (enruta)
    R->>R: Valida RN-01, RN-02, RN-06, mantenimiento
    R->>DB: INSERT (índice único parcial garantiza RN-02)
    R-->>S: 201 Reserva confirmada
```

### 4.4 Documentación de la API

Los cuatro microservicios exponen OpenAPI 3 con springdoc:

| Microservicio | Swagger UI |
|---|---|
| ms-usuarios | http://localhost:8081/swagger-ui.html |
| ms-canchas | http://localhost:8082/swagger-ui.html |
| ms-reservas | http://localhost:8083/swagger-ui.html |
| ms-reportes | http://localhost:8084/swagger-ui.html |

---

## 5. Modelo de datos

Se aplica **Database per Service**: tres bases independientes dentro de la misma instancia de PostgreSQL, cada una propiedad exclusiva de un microservicio.

```mermaid
erDiagram
    ROL ||--o{ USUARIO : "clasifica"
    DEPORTE ||--o{ CANCHA : "clasifica"
    CANCHA ||--o{ BLOQUEO_MANTENIMIENTO : "tiene"
    ESTADO_RESERVA ||--o{ RESERVA : "clasifica"

    ROL {
        bigint id PK
        varchar codigo UK "ADMINISTRADOR | USUARIO_FINAL"
        varchar descripcion
    }
    USUARIO {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar password_hash "BCrypt"
        varchar telefono
        boolean activo
        bigint rol_id FK
        timestamp fecha_creacion
    }
    DEPORTE {
        bigint id PK
        varchar codigo UK "PADEL | TENIS | BASQUET"
        varchar nombre
    }
    CANCHA {
        bigint id PK
        varchar nombre UK
        bigint deporte_id FK
        time hora_apertura
        time hora_cierre
        int duracion_bloque_minutos
        varchar ubicacion
        boolean activa
    }
    BLOQUEO_MANTENIMIENTO {
        bigint id PK
        bigint cancha_id FK
        date fecha
        time hora_inicio
        time hora_fin
        varchar motivo
    }
    ESTADO_RESERVA {
        bigint id PK "1=CONFIRMADA 2=CANCELADA 3=FINALIZADA"
        varchar codigo UK
        varchar descripcion
    }
    RESERVA {
        bigint id PK
        bigint cancha_id "ref. lógica a canchas_db"
        varchar cancha_nombre "copia al reservar"
        varchar deporte_codigo "copia al reservar"
        bigint usuario_id "ref. lógica a usuarios_db"
        varchar usuario_email "copia al reservar"
        date fecha
        time hora_inicio
        time hora_fin
        bigint estado_id FK
        timestamp fecha_creacion
        timestamp fecha_cancelacion
        varchar cancelada_por
        varchar motivo_cancelacion
    }
```

> El diagrama muestra las tres bases juntas por legibilidad. En ejecución están separadas: **no existe ninguna clave foránea entre bases**. `reserva.cancha_id` y `reserva.usuario_id` son referencias lógicas cuya integridad valida `ms-reservas` vía API REST antes de insertar.

### 5.1 Normalización y la desnormalización deliberada

Las tres bases están en 3FN: los enumerados (`rol`, `deporte`, `estado_reserva`) son tablas de catálogo, no literales repetidos.

La única desnormalización es intencional: `reserva` **copia** `cancha_nombre`, `deporte_codigo` y `usuario_email` en el momento de reservar. Es el patrón de *data locality* propio de microservicios, y aquí aporta tres cosas:

1. Listar 500 reservas no dispara 500 llamadas remotas a `ms-canchas`.
2. El histórico sigue siendo legible aunque después se renombre la cancha.
3. `ms-reportes` puede agrupar por cancha sin cruzar bases de datos.

### 5.2 La garantía de RN-02 vive en el motor

```sql
CREATE UNIQUE INDEX ux_reserva_bloque_confirmado
    ON reserva (cancha_id, fecha, hora_inicio)
    WHERE estado_id = 1;   -- solo CONFIRMADA
```

Un índice único **parcial** resuelve dos reglas a la vez:

- **RN-02:** dos peticiones simultáneas sobre el mismo bloque no pueden confirmarse ambas; la segunda recibe una violación de integridad que el servicio traduce a HTTP 409. La validación previa en Java da un mensaje claro, pero la garantía real es del motor.
- **RN-05:** al cancelar, la fila pasa a `estado_id = 2`, **sale del índice** y el bloque queda libre de inmediato, sin ninguna lógica adicional de liberación.

### 5.3 Origen del esquema

`spring.jpa.hibernate.ddl-auto` está en **`validate`**, no en `update`. El esquema lo crean los scripts DDL del entregable E4 y Hibernate solo comprueba que el mapeo coincide. Así los scripts son la fuente de verdad y no una documentación que se desactualiza.

---

## 6. Seguridad y autenticación

```mermaid
sequenceDiagram
    actor U as Usuario
    participant S as shell
    participant USU as ms-usuarios
    participant OTRO as ms-canchas / ms-reservas / ms-reportes

    U->>S: email + contraseña
    S->>USU: POST /api/auth/login
    USU->>USU: BCrypt.matches(...) + usuario activo
    USU-->>S: JWT (HS256) { sub, uid, nombre, rol, exp }
    S->>S: Guarda el token y construye el ClienteApi
    S->>OTRO: Authorization: Bearer <token>
    OTRO->>OTRO: Verifica la firma con la clave compartida
    OTRO-->>S: Respuesta autorizada según el rol
```

Decisiones:

- **Contraseñas con BCrypt** (factor 10). Nunca se almacenan ni se registran en claro.
- **JWT firmado con HMAC-SHA256** y clave compartida. `ms-usuarios` es el único emisor; los demás solo verifican la firma, lo que evita una llamada remota de validación por cada petición.
- **Sesión sin estado** (`SessionCreationPolicy.STATELESS`): ningún microservicio guarda sesión, requisito para poder escalarlos horizontalmente.
- **Autorización en dos niveles:**
  - por rol, con `@PreAuthorize("hasRole('ADMINISTRADOR')")`, para lo que depende únicamente del rol;
  - por propiedad del recurso, en el servicio, para RN-03 — cancelar una reserva depende de *quién es su dueño*, no solo del rol, y eso una anotación no lo puede expresar.
- **El mensaje de login no distingue** entre email inexistente y contraseña incorrecta, para no filtrar qué cuentas existen.

> Nota académica: la clave JWT viene con un valor por defecto de desarrollo en `application.yml` y se sobreescribe por la variable `JWT_SECRET`. En un despliegue real esa variable vendría de un gestor de secretos.

---

## 7. Trazabilidad de las reglas de negocio

| RN | Regla | Dónde se implementa | Verificación |
|---|---|---|---|
| **RN-01** | Reserva sobre cancha, fecha y bloque predefinido | `GrillaHoraria.bloquesDe()` genera los bloques desde el horario de atención; `validarBloque()` exige que la hora sea inicio exacto de bloque | Reservar 19:30 en una grilla de 60 min → **409** |
| **RN-02** | Sin solapamiento en el mismo bloque | Índice único parcial `ux_reserva_bloque_confirmado` + comprobación previa en `ReservaService.validarBloqueLibre()` | Reservar un bloque ya ocupado → **409** |
| **RN-03** | Cada usuario cancela lo suyo; el administrador, cualquiera | `Reserva.puedeSerCanceladaPor()` invocado desde `ReservaService.cancelar()` | Cancelar la reserva de otro usuario → **403** |
| **RN-04** | No se cancelan reservas ya iniciadas | `ReservaService.cancelar()` compara `reserva.inicio()` con el instante actual | Cancelar una reserva pasada → **409** |
| **RN-05** | Cancelar libera el bloque | El índice parcial excluye las canceladas; no hace falta lógica extra | Cancelar y volver a consultar disponibilidad → el bloque vuelve a **DISPONIBLE** |
| **RN-06** | Tope configurable de reservas activas | `ReservaRepository.contarActivas()` + propiedad `app.reservas.max-activas-por-usuario` (por defecto 3) | Crear una cuarta reserva activa → **409** |
| **RN-07** | Solo el administrador gestiona el catálogo y sus horarios | `@PreAuthorize("hasRole('ADMINISTRADOR')")` en `CanchaController` | Crear una cancha como usuario final → **403** |
| **RN-08** | Estados Confirmada / Cancelada / Finalizada | Tabla `estado_reserva` + `FinalizacionScheduler`, que cada 5 minutos marca como FINALIZADA lo ya transcurrido | Consultar una reserva cuyo horario terminó → estado **FINALIZADA** |

---

## 8. Flujos principales

### 8.1 Consulta de disponibilidad

`ms-reservas` construye la grilla combinando tres fuentes y aplica esta prioridad de estados:

1. `NO_DISPONIBLE` — la cancha está inactiva.
2. `OCUPADO` — existe una reserva confirmada en ese bloque.
3. `BLOQUEADO` — hay un bloqueo de mantenimiento que lo cubre.
4. `NO_DISPONIBLE` — el bloque ya transcurrió.
5. `DISPONIBLE` — en cualquier otro caso.

El frontend **solo pinta** el estado que recibe. Las reglas no se duplican en el cliente.

### 8.2 Creación de una reserva

Validaciones en orden, todas en `ReservaService.crear()`:

1. La cancha existe y está activa (consulta a `ms-canchas`).
2. La fecha no es pasada y está dentro de la ventana de anticipación.
3. La hora es el inicio exacto de un bloque de la grilla (**RN-01**) y aún no ha comenzado.
4. No hay bloqueo de mantenimiento sobre esa franja.
5. El usuario no supera su tope de reservas activas (**RN-06**).
6. El bloque no está ya reservado (**RN-02**, comprobación previa).
7. `INSERT`; si el índice único salta, se traduce a 409 (**RN-02**, garantía real).

### 8.3 Reportes

`ms-reportes` hace **dos llamadas remotas** por consulta del tablero:

- `GET /api/canchas` a `ms-canchas` → horarios de atención, que son el **denominador** de la ocupación.
- `GET /api/reservas/resumen?desde&hasta` a `ms-reservas` → agregados ya calculados, que son el **numerador**.

La agregación se hace en el microservicio dueño de los datos, no en el de reportes. Traer miles de filas por la red para sumarlas del otro lado sería el error clásico en este punto.

**Porcentaje de ocupación** = horas reservadas ÷ horas ofertadas × 100, donde las horas ofertadas cuentan solo los **bloques completos** que caben en el horario de atención, exactamente los que `ms-reservas` ofrece en la grilla. Usar la ventana bruta inflaría el denominador y el indicador dejaría de ser comparable con lo que ve el usuario.

---

## 9. Decisiones de arquitectura y sus alternativas

| # | Decisión | Alternativa descartada | Motivo |
|---|---|---|---|
| 1 | `ms-reportes` sin base de datos, consumiendo APIs | Lectura directa de `reservas_db` y `canchas_db` | La lectura directa rompe la independencia de datos, que es un criterio explícito de la rúbrica. El costo es una latencia mayor, aceptable en un módulo de consulta. |
| 2 | Índice único **parcial** para RN-02 | Validación únicamente en Java | Dos peticiones concurrentes pueden pasar la misma validación en Java. El motor es el único punto donde la garantía es real. |
| 3 | Cada microservicio con su propio `pom.xml`, sin padre común | Proyecto Maven multimódulo con librería compartida | Un padre común facilita reutilizar el filtro JWT, pero acopla el ciclo de compilación de los cuatro servicios. Se prefirió la independencia y se asumió la duplicación de unas 70 líneas de seguridad. |
| 4 | Propagación del JWT del usuario entre microservicios | Credencial técnica de servicio a servicio | Permite que el servicio destino aplique sus reglas con la identidad real y deja rastro de quién originó cada llamada. |
| 5 | Contrato host↔remote como tipos puros | Librería compartida publicada en un registro | Un paquete compartido obligaría a versionar y publicar en cada cambio. Los tipos replicados mantienen a los remotes desplegables por separado. |
| 6 | Desnormalizar nombre de cancha y email en `reserva` | Resolver siempre por API en cada lectura | Evita N llamadas remotas al listar y congela el dato histórico, que es el comportamiento correcto para un registro de auditoría. |
| 7 | `ddl-auto: validate` con scripts DDL como fuente | `ddl-auto: update` | Con `update` el esquema real deja de coincidir con el entregable E4. Con `validate` cualquier desviación falla al arrancar. |
| 8 | Gateway sin validación de token | Gateway que valida y los servicios confían | Si la seguridad vive solo en el gateway, cualquier acceso directo al puerto del servicio la evita por completo. |
| 9 | Pruebas unitarias con dobles + una suite de extremo a extremo | Pruebas de integración con Testcontainers en cada microservicio | Las unitarias corren en segundos y sin infraestructura, y cubren las decisiones de negocio. Lo que solo se puede verificar contra PostgreSQL real —el índice único parcial de RN-02— lo cubre la suite de extremo a extremo, que ya levanta el entorno completo. Testcontainers habría duplicado esa cobertura a un costo mucho mayor. |

---

## 10. Mapa de código

```
ProyectoFinal/
├─ db/                                  E4 · scripts SQL
│  ├─ 00-init-databases.sql             creación de las tres bases
│  ├─ 01-ddl-usuarios.sql               DDL de usuarios_db
│  ├─ 02-ddl-canchas.sql                DDL de canchas_db
│  ├─ 03-ddl-reservas.sql               DDL de reservas_db + índice de RN-02
│  └─ 04-seed.sql                       datos de prueba y credenciales demo
│
├─ backend/
│  ├─ gateway/                          Spring Cloud Gateway
│  ├─ ms-usuarios/
│  │  └─ src/main/java/.../usuarios/
│  │     ├─ config/                     SecurityConfig · OpenApiConfig · JwtProperties
│  │     ├─ security/                   JwtService (emisión) · filtro · principal
│  │     ├─ domain/                     Rol · Usuario
│  │     ├─ repository/ dto/ service/
│  │     └─ web/                        AuthController · UsuarioController
│  ├─ ms-canchas/                       Deporte · Cancha · BloqueoMantenimiento
│  ├─ ms-reservas/
│  │  └─ src/main/java/.../reservas/
│  │     ├─ client/                     CanchasClient (integración con ms-canchas)
│  │     ├─ service/GrillaHoraria       generación de bloques (RN-01)
│  │     ├─ service/DisponibilidadService
│  │     ├─ service/ReservaService      RN-02 a RN-06, RN-08
│  │     └─ service/ResumenService      agregados que consume ms-reportes
│  └─ ms-reportes/
│     ├─ client/OrigenDatosClient       único punto de acceso a datos remotos
│     └─ service/ReporteService         ocupación · periodo · cancelaciones · demanda
│
├─ frontend/
│  ├─ shell/                            HOST
│  │  └─ src/
│  │     ├─ tipos.ts                    contrato host ↔ remotes
│  │     ├─ api.ts                      ClienteApi contra el gateway
│  │     ├─ sesion.tsx                  estado de autenticación
│  │     ├─ componentes/RemotoMF.tsx    carga aislada de remotes
│  │     └─ paginas/Login.tsx
│  ├─ mf-reservas/                      REMOTE · expone ./App
│  ├─ mf-administracion/                REMOTE · expone ./App
│  └─ mf-reportes/                      REMOTE · expone ./App
│
├─ docs/
│  ├─ E1-Arquitectura.md                este documento
│  ├─ E5-Manual-Despliegue.md           manual de ejecución local
│  ├─ pruebas-unitarias.sh              E3 · 167 pruebas JUnit de los 4 servicios
│  ├─ pruebas-e2e.sh                    E3 · 42 comprobaciones sobre el gateway
│  └─ coleccion-pruebas.postman.json    E3 · colección de pruebas de la API
│
└─ docker-compose.yml                   entorno completo de evaluación
```
