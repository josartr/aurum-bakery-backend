# Aurum Bakery Backend — Plataforma E-Commerce de Microservicios (Java 21 + Spring Boot 3.5)

Backend modular para **Aurum Bakery** basado en **Java 21**, **Spring Boot 3.5.0**, **Spring Cloud Gateway (2025.0.0)**, **BFF reactivo (WebFlux WebClient)**, **PostgreSQL 16**, **Flyway**, **Springdoc OpenAPI (`2.8.9`)** y autenticación **JWT Stateless (JJWT 0.12.6 HS256)**.

---

## 1. Arquitectura y Conexión con el Frontend (`Aurum-Bakery`)

```text
Frontend React + Vite (http://localhost:3000)
       │  Axios (VITE_API_URL=http://localhost:8080/api)
       │  Authorization: Bearer <JWT>
       ▼
┌─────────────────────────────────────────┐
│  api-gateway (:8080)                    │  CORS (:3000, :5173) + Enrutamiento + Swagger UI centralizado
└──────────────────┬──────────────────────┘
                   │  /api/**
                   ▼
┌─────────────────────────────────────────┐
│  bff-service (:8083)                    │  Proxy transparente + Agregación (/api/bff/catalog-view, /api/bff/admin-dashboard)
└───┬──────────────────┬──────────────┬───┘
    │                  │              │
    ▼                  ▼              ▼
  :8081              :8082          :8084
user-auth-service  catalog-service  contact-service
    │                  │              │
    ▼                  ▼              ▼
db_tienda_users   db_tienda_catalog  db_tienda_contact
```

| Servicio | Puerto | Base de Datos | Responsabilidad |
| :--- | :--- | :--- | :--- |
| `api-gateway` | `8080` | — | Punto de entrada único, CORS (`3000`, `5173`), agregación Swagger UI |
| `bff-service` | `8083` | — | Proxy hacia microservicios y endpoints compuestos `catalog-view` / `admin-dashboard` |
| `user-auth-service` | `8081` | `db_tienda_users` | Registro (`CLIENT`), login JWT (HS256 + HATEOAS) y listado admin de usuarios |
| `catalog-service` | `8082` | `db_tienda_catalog` | Catálogo público de 24 productos de Aurum Bakery + CRUD administrativo |
| `contact-service` | `8084` | `db_tienda_contact` | Formulario público de contacto + gestión admin (`UNREAD`, `READ`, `REPLIED`) |

---

## 2. Arranque Rápido con Docker Compose

```bash
cp .env.example .env
docker compose up --build -d
```

> El archivo `.dockerignore` excluye `.git`, `.gradle`, `.idea`, `build/`, `*/build/` y `.env` para asegurar compilaciones limpias dentro del contenedor multi-stage definido en `Dockerfile`.

Verificar estado y logs de los servicios:

```bash
docker compose ps
docker compose logs -f api-gateway bff-service user-auth-service catalog-service contact-service
```

Para reconstruir un servicio específico tras cambios de código o migraciones Flyway:

```bash
docker compose up -d --build --no-deps user-auth-service
docker compose up -d --build --no-deps catalog-service
```

### Swagger UI Centralizado

- **Swagger UI Unificado:** `http://localhost:8080/swagger-ui.html`
  - Selector superior con `bff-service`, `user-auth-service`, `catalog-service` y `contact-service` vía `/docs/{servicio}/v3/api-docs`.
- **Swagger directo por servicio (útil para depuración):**
  - `http://localhost:8081/swagger-ui.html` (`user-auth-service`)
  - `http://localhost:8082/swagger-ui.html` (`catalog-service`)
  - `http://localhost:8083/swagger-ui.html` (`bff-service`)
  - `http://localhost:8084/swagger-ui.html` (`contact-service`)

---

## 3. Migraciones Flyway y Datos Iniciales

- **`user-auth-service` (`db_tienda_users`):**
  - `V1__create_users.sql`: tabla `users` con roles `CLIENT` y `ADMIN`.
  - `V2__seed_admin.sql`: usuario administrador inicial:
    - **Email:** `admin@tienda.cl`
    - **Password:** `admin123`
    - **Rol:** `ADMIN`
- **`catalog-service` (`db_tienda_catalog`):**
  - `V1__create_products.sql`: tabla `products`.
  - `V2__seed_products.sql`: seed inicial base.
  - `V3__seed_aurum_bakery_products.sql`: reemplaza el seed base por las **24 creaciones reales de Aurum Bakery** (`Pasteles`, `Bollería`, `Galletas`, `Tortas`, `Panadería`, `Brunch`).
- **`contact-service` (`db_tienda_contact`):**
  - `V1__create_contact_messages.sql`: tabla `contact_messages` con estado `UNREAD`, `READ`, `REPLIED`.

---

## 4. Mapa de Endpoints HTTP (vía API Gateway `:8080`)

| Método | Ruta | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Público | Registra un cliente (`CLIENT`) y retorna JWT + `_links` HATEOAS |
| `POST` | `/api/auth/login` | Público | Valida credenciales y retorna JWT + `_links` HATEOAS |
| `GET` | `/api/users` | `ADMIN` | Lista todos los usuarios registrados |
| `GET` | `/api/bff/catalog-view` | Público | Retorna productos activos, categorías únicas ordenadas y total |
| `GET` | `/api/bff/admin-dashboard` | `ADMIN` | Métricas agregadas (`totalUsers`, `totalProducts`, `unreadMessagesCount`, `unreadMessages`) |
| `GET` | `/api/products` | Público | Lista productos activos (filtro opcional `?category=`) |
| `GET` | `/api/products/{id}` | Público | Detalle de un producto activo |
| `POST` | `/api/products` | `ADMIN` | Crea un producto |
| `PUT` | `/api/products/{id}` | `ADMIN` | Actualiza un producto existente |
| `DELETE` | `/api/products/{id}` | `ADMIN` | Elimina un producto |
| `POST` | `/api/contact` | Público | Envía un mensaje de contacto (`status = UNREAD`) |
| `GET` | `/api/contact` | `ADMIN` | Lista mensajes (filtro opcional `?status=UNREAD\|READ\|REPLIED`) |
| `PATCH` | `/api/contact/{id}/read` | `ADMIN` | Marca un mensaje como `READ` |
| `DELETE` | `/api/contact/{id}` | `ADMIN` | Elimina un mensaje de contacto |

---

## 5. Documentación Complementaria y Pruebas

- **Bitácora, arquitectura de conexión, guía de estudio y explicación de solicitudes HTTP:** [`docs/BITACORA_GUIA_ESTUDIO_HTTP.md`](docs/BITACORA_GUIA_ESTUDIO_HTTP.md)
- **Colección HTTP ejecutable (IntelliJ / VS Code REST Client):** [`docs/api-requests.http`](docs/api-requests.http)

### Pruebas rápidas con `curl`

```bash
# 1. Login de Administrador
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@tienda.cl","password":"admin123"}'

# 2. Vista Agregada de Catálogo (BFF)
curl http://localhost:8080/api/bff/catalog-view

# 3. Dashboard Administrativo Agregado (BFF - Solo ADMIN)
curl http://localhost:8080/api/bff/admin-dashboard \
  -H "Authorization: Bearer <TOKEN_JWT>"

# 4. Enviar Mensaje de Contacto (Público)
curl -X POST http://localhost:8080/api/contact \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Camila Soto",
    "email": "camila@ejemplo.cl",
    "phone": "+56912345678",
    "subject": "Consulta de despacho",
    "message": "¿Realizan envíos a regiones?"
  }'
```
