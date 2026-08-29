# E5 · MANUAL DE DESPLIEGUE Y EJECUCIÓN LOCAL

## Sistema de Reserva de Canchas Deportivas

**Maestría en Ingeniería de Software** · Desarrollo de Aplicaciones Empresariales · 2026

---

## Tabla de contenido

1. [Requisitos previos](#1-requisitos-previos)
2. [Despliegue completo con Docker Compose](#2-despliegue-completo-con-docker-compose)
3. [Comprobación del despliegue](#3-comprobación-del-despliegue)
4. [Credenciales de demostración](#4-credenciales-de-demostración)
5. [Mapa de puertos y URL](#5-mapa-de-puertos-y-url)
6. [Cambiar los puertos](#6-cambiar-los-puertos)
7. [Ejecución en modo desarrollo](#7-ejecución-en-modo-desarrollo)
8. [Pruebas automatizadas](#8-pruebas-automatizadas)
9. [Operaciones habituales](#9-operaciones-habituales)
10. [Solución de problemas](#10-solución-de-problemas)
11. [Guion sugerido para la demostración](#11-guion-sugerido-para-la-demostración)

---

## 1. Requisitos previos

Para el despliegue de evaluación **solo se necesita Docker**. Todo lo demás (Java, Maven, Node) se resuelve dentro de los contenedores.

| Herramienta | Versión mínima | Necesaria para |
|---|---|---|
| Docker Engine | 24+ | Despliegue completo |
| Docker Compose | v2 | Despliegue completo |
| curl y Python 3 | cualquiera | Ejecutar el script de pruebas (opcional) |
| JDK 21 y Maven 3.9 | — | Solo para desarrollo del backend fuera de Docker |
| Node.js 20+ | — | Solo para desarrollo del frontend fuera de Docker |

Comprobación rápida:

```bash
docker --version
docker compose version
```

---

## 2. Despliegue completo con Docker Compose

Desde la raíz del proyecto:

```bash
docker compose up -d --build
```

Ese único comando:

1. Levanta **PostgreSQL 16** y ejecuta los scripts de `db/` en orden alfabético, creando las tres bases y cargando los datos de prueba.
2. Compila y arranca los **cuatro microservicios Spring Boot** y el **API Gateway** (compilación Maven multietapa dentro de la imagen).
3. Compila y sirve con nginx el **shell** y los **tres microfrontends**.

La primera ejecución descarga las imágenes base y las dependencias de Maven y npm: puede tardar entre 5 y 15 minutos según la conexión. Las siguientes son de menos de un minuto gracias a la caché de capas.

Seguir el progreso:

```bash
docker compose ps
docker compose logs -f
```

El sistema está listo cuando los cuatro microservicios aparecen como `healthy`:

```
NAME                        STATUS
canchas-postgres            Up (healthy)
canchas-ms-usuarios         Up (healthy)
canchas-ms-canchas          Up (healthy)
canchas-ms-reservas         Up (healthy)
canchas-ms-reportes         Up (healthy)
canchas-gateway             Up
canchas-shell               Up
canchas-mf-reservas         Up
canchas-mf-administracion   Up
canchas-mf-reportes         Up
```

---

## 3. Comprobación del despliegue

**Aplicación:** abrir <http://localhost:3000> y entrar con cualquiera de las cuentas de demostración.

**Estado de los microservicios:**

```bash
curl http://localhost:8081/actuator/health
curl http://localhost:8082/actuator/health
curl http://localhost:8083/actuator/health
curl http://localhost:8084/actuator/health
curl http://localhost:8080/actuator/health
```

Todos deben responder `{"status":"UP"}`.

**Prueba de la API a través del gateway:**

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@canchasya.com","password":"Admin123!"}'
```

Debe devolver un token JWT.

---

## 4. Credenciales de demostración

| Correo | Contraseña | Rol | Observación |
|---|---|---|---|
| `admin@canchasya.com` | `Admin123!` | Administrador | Acceso a Administración y Reportes |
| `carlos@gmail.com` | `User123!` | Usuario final | Tiene 2 reservas activas de las 3 permitidas |
| `maria@hotmail.com` | `User123!` | Usuario final | |
| `jose@outlook.com` | `User123!` | Usuario final | |
| `ana@gmail.com` | `User123!` | Usuario final | **Inactivo**: sirve para mostrar el bloqueo de acceso |

Los datos de prueba incluyen un mes completo de operación del complejo (601 reservas), con las horas pico muy demandadas y las de la mañana más libres, de modo que los reportes muestren un patrón realista.

---

## 5. Mapa de puertos y URL

| Componente | URL | Puerto |
|---|---|---|
| **Aplicación (shell)** | <http://localhost:3000> | 3000 |
| mf-reservas (modo autónomo) | <http://localhost:3001> | 3001 |
| mf-administracion (modo autónomo) | <http://localhost:3002> | 3002 |
| mf-reportes (modo autónomo) | <http://localhost:3003> | 3003 |
| **API Gateway** | <http://localhost:8080> | 8080 |
| ms-usuarios · Swagger | <http://localhost:8081/swagger-ui.html> | 8081 |
| ms-canchas · Swagger | <http://localhost:8082/swagger-ui.html> | 8082 |
| ms-reservas · Swagger | <http://localhost:8083/swagger-ui.html> | 8083 |
| ms-reportes · Swagger | <http://localhost:8084/swagger-ui.html> | 8084 |
| PostgreSQL | `localhost:5432` (usuario y clave: `canchas`) | 5432 |

> **Cómo autorizar Swagger UI:** obtenga un token con `POST /api/auth/login` en `ms-usuarios`, pulse **Authorize** en la esquina superior derecha y pegue únicamente el token (sin el prefijo `Bearer`).

---

## 6. Cambiar los puertos

Si alguno de los puertos ya está ocupado en su máquina, cópielo y ajústelo:

```bash
cp .env.ejemplo .env
```

Edite `.env` y reconstruya:

```bash
docker compose up -d --build
```

> **Importante:** la URL del API Gateway se fija **en tiempo de compilación** dentro del bundle de los microfrontends (Module Federation necesita URL absolutas). Por eso, si cambia `PUERTO_GATEWAY` debe cambiar también `URL_API` y **reconstruir** con `--build`; no basta con reiniciar los contenedores.

Ejemplo, para mover el gateway al puerto 8090:

```properties
PUERTO_GATEWAY=8090
URL_API=http://localhost:8090
```

---

## 7. Ejecución en modo desarrollo

### 7.1 Solo la base de datos en Docker

```bash
docker compose up -d postgres
```

### 7.2 Un microservicio desde el IDE o la línea de comandos

```bash
cd backend/ms-reservas
mvn spring-boot:run
```

Cada microservicio trae valores por defecto para `localhost` en su `application.yml`, así que arranca sin configuración adicional siempre que PostgreSQL esté levantado. Para sobrescribirlos:

```bash
DB_URL=jdbc:postgresql://localhost:5432/reservas_db \
MS_CANCHAS_URL=http://localhost:8082 \
mvn spring-boot:run
```

### 7.3 Un microfrontend de forma independiente

Este es el modo que demuestra que **cada microfrontend se desarrolla y despliega por separado**:

```bash
cd frontend/mf-reservas
npm install
npm run dev            # queda en http://localhost:3001
```

El módulo se levanta **fuera del shell**, pide credenciales, construye su propia sesión y monta exactamente el mismo componente `App` que consume el host. Lo mismo aplica a `mf-administracion` (3002) y `mf-reportes` (3003).

### 7.4 El shell con recarga en caliente

```bash
cd frontend/shell
npm install
npm run dev            # queda en http://localhost:3000
```

El shell carga los remotes desde sus URL: si un remote no está levantado, el shell sigue funcionando y muestra un mensaje explicando qué módulo falló.

---

## 8. Pruebas automatizadas

### 8.1 Pruebas unitarias

167 pruebas con JUnit 5, Mockito y AssertJ sobre la lógica de negocio de los cuatro microservicios. **No requieren que el entorno esté levantado**: no acceden a la base de datos ni a la red.

```bash
bash docs/pruebas-unitarias.sh                 # los cuatro microservicios
bash docs/pruebas-unitarias.sh ms-reservas     # un solo microservicio
```

El script usa el Maven local si está instalado y, si no, cae en un contenedor Maven, de modo que basta con tener Docker.

| Microservicio | Pruebas | Clases |
|---|---|---|
| `ms-reservas` | 76 | `GrillaHorariaTest`, `ReservaTest`, `ReservaServiceTest`, `DisponibilidadServiceTest`, `ResumenServiceTest` |
| `ms-canchas` | 37 | `CanchaServiceTest`, `BloqueoMantenimientoTest` |
| `ms-reportes` | 29 | `ReporteServiceTest`, `CanchaDtoTest` |
| `ms-usuarios` | 25 | `AuthServiceTest`, `JwtServiceTest`, `UsuarioServiceTest` |

Para ejecutarlas desde el IDE o con Maven directamente:

```bash
cd backend/ms-reservas
mvn test
```

> Las imágenes Docker se construyen con `-DskipTests` a propósito: el ciclo de empaquetado no debe depender de la suite, que se ejecuta por separado con el script anterior.

### 8.2 Pruebas de extremo a extremo

Ejercitan las ocho reglas de negocio y la matriz de permisos contra el entorno ya levantado, atravesando el API Gateway igual que lo hace el frontend:

```bash
bash docs/pruebas-e2e.sh
```

Con el gateway en otro puerto:

```bash
API=http://localhost:8090 bash docs/pruebas-e2e.sh
```

Salida esperada al final:

```
======================================================
  Pruebas correctas: 42     fallidas: 0
======================================================
```

El script es idempotente y devuelve código de salida distinto de cero si alguna comprobación falla, por lo que puede encadenarse en un pipeline.

### 8.3 Colección de peticiones

Se incluye la colección **`docs/coleccion-pruebas.postman.json`**, importable en Postman o Insomnia. Ejecute primero la petición *Login administrador*: guarda el token en una variable de colección que el resto de peticiones reutiliza automáticamente.

---

## 9. Operaciones habituales

| Objetivo | Comando |
|---|---|
| Levantar todo | `docker compose up -d --build` |
| Detener sin borrar datos | `docker compose stop` |
| Reanudar | `docker compose start` |
| Bajar todo conservando los datos | `docker compose down` |
| **Bajar y reiniciar la base desde cero** | `docker compose down -v && docker compose up -d` |
| Ver el log de un servicio | `docker compose logs -f ms-reservas` |
| Reconstruir un solo servicio | `docker compose up -d --build ms-reservas` |
| Consola SQL | `docker exec -it canchas-postgres psql -U canchas -d reservas_db` |

> `docker compose down -v` **borra el volumen de PostgreSQL**. Es la forma correcta de volver a ejecutar los scripts de `db/`: mientras el volumen exista, PostgreSQL los ignora porque solo los aplica sobre un directorio de datos vacío.

---

## 10. Solución de problemas

### «Port is already allocated»

Otro proceso ocupa el puerto. Identifíquelo y libérelo, o cambie el puerto siguiendo la [sección 6](#6-cambiar-los-puertos).

```bash
docker ps --format "table {{.Names}}\t{{.Ports}}"    # ¿otro contenedor?
netstat -ano | findstr :8080                          # Windows
lsof -i :8080                                         # Linux y macOS
```

### El frontend dice «No se pudo contactar con el servidor»

1. Compruebe que el gateway responde: `curl http://localhost:8080/actuator/health`.
2. Si cambió el puerto del gateway, recuerde que hay que **reconstruir** los microfrontends (sección 6).

### Un microservicio no llega a `healthy`

```bash
docker compose logs ms-reservas | tail -50
```

La causa más frecuente es que PostgreSQL aún no había terminado de inicializarse. El `healthcheck` de la base y los `depends_on` lo evitan, pero si el equipo va muy justo de recursos basta con reiniciar el servicio:

```bash
docker compose restart ms-reservas
```

### `Schema-validation: missing table` al arrancar

El esquema se valida contra los scripts de `db/`. Este error significa que la base se creó sin ellos (por ejemplo, un volumen anterior a otra versión del proyecto). Solución:

```bash
docker compose down -v
docker compose up -d
```

### El shell carga pero un módulo muestra «No se pudo cargar»

Ese es el comportamiento previsto cuando un remote no está disponible: el shell aísla el fallo. Verifique que el contenedor del microfrontend esté levantado y que su `remoteEntry.js` responda:

```bash
curl -I http://localhost:3001/remoteEntry.js
```

### La página queda en blanco tras un redespliegue

No debería ocurrir: nginx sirve `index.html` con `Cache-Control: no-store` precisamente para evitarlo. Si sucede en un navegador con una caché muy agresiva, fuerce la recarga con `Ctrl+F5`.

---

## 11. Guion sugerido para la demostración

Recorrido de unos 10 minutos que cubre los criterios de aceptación del alcance:

| # | Acción | Qué demuestra |
|---|---|---|
| 1 | Entrar como `carlos@gmail.com` | Autenticación con roles |
| 2 | Consultar disponibilidad de *Pádel 1* para mañana | Consulta de disponibilidad · **RN-01** |
| 3 | Reservar un bloque libre | Creación de reserva |
| 4 | Intentar reservar el mismo bloque en otra pestaña con `maria@hotmail.com` | **RN-02**, sin solapamiento |
| 5 | Ir a *Mis reservas* y cancelar la reserva creada | **RN-03** y **RN-04** |
| 6 | Volver a disponibilidad: el bloque está libre otra vez | **RN-05** |
| 7 | Intentar una cuarta reserva activa | **RN-06**, tope configurable |
| 8 | Mostrar en *Mis reservas* los estados Confirmada / Cancelada / Finalizada | **RN-08** |
| 9 | Salir y entrar como `admin@canchasya.com` | Cambio de rol |
| 10 | *Administración → Canchas*: crear una cancha e inactivar otra | **RN-07** |
| 11 | *Administración → Canchas → Mantenimiento*: registrar un bloqueo | Bloqueos de mantenimiento |
| 12 | *Administración → Reservas*: cancelar la reserva de otro usuario | **RN-03**, potestad del administrador |
| 13 | *Reportes*: recorrer ocupación, serie diaria, cancelaciones y demanda | Módulo de reportes |
| 14 | Abrir <http://localhost:3001> en otra pestaña | Cada microfrontend se despliega y funciona **por separado** |
| 15 | `docker compose stop mf-reportes` y entrar en *Reportes* | El shell aísla el fallo de un remote y sigue operativo |
| 16 | Abrir <http://localhost:8083/swagger-ui.html> | API REST documentada con OpenAPI |
