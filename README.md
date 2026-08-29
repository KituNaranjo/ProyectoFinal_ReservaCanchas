# Sistema de Reserva de Canchas Deportivas

### Pádel · Tenis · Básquet

**Proyecto integrador** · Desarrollo de Aplicaciones Empresariales · Maestría en Ingeniería de Software · 2026

Microfrontends con **Module Federation** sobre microservicios **Spring Boot** y **PostgreSQL**.

---

## Arranque rápido

```bash
docker compose up -d --build
```

Cuando los servicios estén `healthy`, abra <http://localhost:3000>.

| Cuenta | Contraseña | Rol |
|---|---|---|
| `admin@canchasya.com` | `Admin123!` | Administrador |
| `carlos@gmail.com` | `User123!` | Usuario final |

> ¿El puerto 8080 ocupado? Copie `.env.ejemplo` a `.env`, cambie `PUERTO_GATEWAY` y `URL_API`, y vuelva a ejecutar con `--build`. Ver [E5, sección 6](docs/E5-Manual-Despliegue.md#6-cambiar-los-puertos).

---

## Qué hace el sistema

**Usuario final:** consulta la disponibilidad por cancha y fecha sobre una grilla de bloques horarios, reserva un bloque libre, revisa su historial y cancela sus propias reservas.

**Administrador:** gestiona el catálogo de canchas y sus horarios de atención, registra bloqueos de mantenimiento, cancela cualquier reserva del sistema, activa o inactiva usuarios y consulta el tablero de reportes de ocupación, reservas por periodo, cancelaciones y demanda.

---

## Arquitectura

```
                       Navegador
   ┌──────────────────────────────────────────────┐
   │  shell (host) :3000                          │
   │    ├── mf-reservas        :3001   (remote)   │
   │    ├── mf-administracion  :3002   (remote)   │
   │    └── mf-reportes        :3003   (remote)   │
   └──────────────────────┬───────────────────────┘
                          │  REST + JWT
                ┌─────────▼──────────┐
                │  API Gateway :8080 │
                └─────────┬──────────┘
        ┌─────────────┬───┴─────────┬──────────────┐
   ms-usuarios    ms-canchas    ms-reservas    ms-reportes
      :8081          :8082         :8083          :8084
        │              │             │           (sin BD)
   usuarios_db    canchas_db    reservas_db
```

| Capa | Tecnología |
|---|---|
| Frontend | React 18 · Rsbuild 2 · `@module-federation/rsbuild-plugin` · TypeScript |
| Backend | Java 21 · Spring Boot 3.3.5 · Spring Security · JWT (HS256) · springdoc OpenAPI |
| Gateway | Spring Cloud Gateway 2023.0.3 |
| Datos | PostgreSQL 16 · una base por microservicio |
| Entorno | Docker · Docker Compose · nginx |

Tres puntos de diseño que conviene mirar:

- **`ms-reportes` no tiene base de datos.** Compone sus indicadores llamando por REST a `ms-reservas` y `ms-canchas`. Es donde la independencia de datos se ve con más claridad.
- **RN-02 la garantiza el motor**, con un índice único *parcial* sobre las reservas confirmadas. Dos peticiones simultáneas no pueden ocupar el mismo bloque, y al cancelar la fila sale del índice y el bloque queda libre (RN-05) sin lógica adicional.
- **El contrato entre el shell y los remotes es una sola interfaz de tipos.** El host entrega la sesión y un cliente HTTP ya autenticado; ningún remote conoce la URL del gateway ni gestiona el token.

Detalle completo en **[docs/E1-Arquitectura.md](docs/E1-Arquitectura.md)**.

---

## Estructura del repositorio

```
ProyectoFinal/
├─ db/                      E4 · DDL de las tres bases y datos de prueba
├─ backend/
│  ├─ gateway/              Spring Cloud Gateway
│  ├─ ms-usuarios/          autenticación, roles y JWT
│  ├─ ms-canchas/           catálogo, horarios y mantenimiento
│  ├─ ms-reservas/          disponibilidad y reglas RN-01 a RN-08
│  └─ ms-reportes/          indicadores (sin base de datos propia)
├─ frontend/
│  ├─ shell/                host de Module Federation
│  ├─ mf-reservas/          remote
│  ├─ mf-administracion/    remote
│  └─ mf-reportes/          remote
├─ docs/
│  ├─ E1-Arquitectura.md
│  ├─ E5-Manual-Despliegue.md
│  ├─ pruebas-unitarias.sh          167 pruebas JUnit
│  ├─ pruebas-e2e.sh                42 comprobaciones sobre el gateway
│  └─ coleccion-pruebas.postman.json
├─ docker-compose.yml
└─ .env.ejemplo
```

---

## Reglas de negocio

| RN | Regla | Dónde vive |
|---|---|---|
| RN-01 | Reserva sobre cancha, fecha y bloque predefinido | `GrillaHoraria` · `ReservaService.validarBloque()` |
| RN-02 | Sin solapamiento en el mismo bloque | Índice `ux_reserva_bloque_confirmado` + validación previa |
| RN-03 | Cada usuario cancela lo suyo; el administrador, cualquiera | `Reserva.puedeSerCanceladaPor()` |
| RN-04 | No se cancelan reservas ya iniciadas | `ReservaService.cancelar()` |
| RN-05 | Cancelar libera el bloque | El índice parcial excluye las canceladas |
| RN-06 | Tope configurable de reservas activas | `app.reservas.max-activas-por-usuario` (por defecto 3) |
| RN-07 | Solo el administrador gestiona el catálogo | `@PreAuthorize` en `CanchaController` |
| RN-08 | Estados Confirmada / Cancelada / Finalizada | Tabla `estado_reserva` + `FinalizacionScheduler` |

---

## Pruebas

Dos capas, con propositos distintos.

**Unitarias — 167 pruebas JUnit 5 + Mockito.** No necesitan que el entorno este levantado: no tocan la base de datos ni la red.

```bash
bash docs/pruebas-unitarias.sh            # los cuatro microservicios
bash docs/pruebas-unitarias.sh ms-reservas   # solo uno
```

| Microservicio | Pruebas | Qué cubren |
|---|---|---|
| `ms-reservas` | 76 | RN-01 a RN-08, prioridad de estados de la grilla y los agregados que consume `ms-reportes` |
| `ms-canchas` | 37 | RN-07, coherencia del horario, solape de mantenimientos y filtros del catálogo |
| `ms-reportes` | 29 | aritmética de ocupación, tasa de cancelación y rankings de demanda sin solape |
| `ms-usuarios` | 25 | firma y vigencia del JWT, hash de contraseñas y bloqueo de cuentas inactivas |

**Extremo a extremo — 42 comprobaciones.** Atraviesan el gateway igual que el frontend, contra el entorno ya levantado.

```bash
bash docs/pruebas-e2e.sh
```

Ambos scripts devuelven código distinto de cero si algo falla, así que se pueden encadenar en un pipeline. También hay una colección Postman en `docs/coleccion-pruebas.postman.json` (42 peticiones, con aserciones incluidas).

---

## Documentación de la API

| Microservicio | Swagger UI |
|---|---|
| ms-usuarios | <http://localhost:8081/swagger-ui.html> |
| ms-canchas | <http://localhost:8082/swagger-ui.html> |
| ms-reservas | <http://localhost:8083/swagger-ui.html> |
| ms-reportes | <http://localhost:8084/swagger-ui.html> |

---

## Entregables

| Código | Entregable | Ubicación |
|---|---|---|
| E1 | Documento de arquitectura | [`docs/pdf/E1-Arquitectura.pdf`](docs/pdf/E1-Arquitectura.pdf) · fuente en [`docs/E1-Arquitectura.md`](docs/E1-Arquitectura.md) |
| E2 | Shell y microfrontends integrados | `frontend/` |
| E3 | Microservicios documentados y colección de pruebas | `backend/` · `docs/coleccion-pruebas.postman.json` · `docs/pruebas-unitarias.sh` · `docs/pruebas-e2e.sh` |
| E4 | Scripts DDL y datos de prueba | `db/` |
| E5 | Manual de despliegue | [`docs/pdf/E5-Manual-Despliegue.pdf`](docs/pdf/E5-Manual-Despliegue.pdf) · fuente en [`docs/E5-Manual-Despliegue.md`](docs/E5-Manual-Despliegue.md) |
| E6 | Presentación y demostración | Guion sugerido en [E5, sección 11](docs/E5-Manual-Despliegue.md#11-guion-sugerido-para-la-demostración) |
