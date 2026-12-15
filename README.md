# Aurum Bakery Backend — Plataforma E-Commerce de Microservicios (Java 21 + Spring Boot 3.5)

Backend modular para **Aurum Bakery** basado en **Java 21**, **Spring Boot 3.5.0**, **Spring Cloud Gateway (2025.0.0)**, **BFF reactivo (WebFlux WebClient)**, **PostgreSQL 16**, **Flyway**, **Springdoc OpenAPI (`2.8.9`)** y autenticación **JWT Stateless (JJWT 0.12.6 HS256)**.

---

## 1. Arquitectura y Conexión con el Frontend (`Aurum-Bakery`)

```text
Frontend React + Vite (http://localhost:3000)
       │  Axios (VITE_API_URL=http://localhost:8080/api/v1)
       │  Authorization: Bearer <JWT>
       ▼
┌─────────────────────────────────────────┐
│  api-gateway (:8080)                    │  CORS (:3000, :5173) + Enrutamiento + Swagger UI centralizado
└──────────────────┬──────────────────────┘
                   │  /api/**
                   ▼
┌─────────────────────────────────────────┐
│  bff-service (:8083)                    │  Proxy transparente + Agregación (/api/v1/bff/catalog-view, /api/v1/bff/admin-dashboard)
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
  - `V2__seed_admin.sql`: usuario administrador inicial (`admin@tienda.cl` / `admin123`).
  - `V3__add_seller_role.sql`: agrega el rol `SELLER` para panel de vendedor.
- **`catalog-service` (`db_tienda_catalog`):**
  - `V1__create_products.sql`: tabla `products`.
  - `V2__seed_products.sql`: seed inicial base.
  - `V3__seed_aurum_bakery_products.sql`: reemplaza el seed base por las **24 creaciones reales de Aurum Bakery** (`Pasteles`, `Bollería`, `Galletas`, `Tortas`, `Panadería`, `Brunch`).
  - `V4__create_product_sizes.sql`: tabla `product_sizes` con 3 tamaños por torta.
  - `V5__create_orders.sql`: tablas `customer_orders` y `order_items` para checkout Webpay Plus.
- **`contact-service` (`db_tienda_contact`):**
  - `V1__create_contact_messages.sql`: tabla `contact_messages` con estado `UNREAD`, `READ`, `REPLIED`.

---

## 4. Mapa de Endpoints HTTP — API v1 (vía API Gateway `:8080`)

Todas las rutas están **versionadas** bajo `/api/v1`. Roles: `CLIENT`, `SELLER` (vendedor) y `ADMIN`.

| Método | Ruta | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/register` | Público | Registra un cliente (`CLIENT`) y retorna JWT + `refreshToken` + `_links` HATEOAS |
| `POST` | `/api/v1/auth/login` | Público | Valida credenciales y retorna JWT + `refreshToken` + `_links` HATEOAS |
| `POST` | `/api/v1/auth/refresh` | Público | Valida un `refreshToken` vigente y emite un nuevo par de tokens JWT |
| `GET` | `/api/v1/users` | `ADMIN` | Lista todos los usuarios registrados |
| `GET` | `/api/v1/bff/catalog-view` | Público | Productos activos (con tamaños), categorías únicas y total |
| `GET` | `/api/v1/bff/admin-dashboard` | `ADMIN` | Métricas agregadas de 3 microservicios en paralelo |
| `GET` | `/api/v1/products` | Público | Lista productos activos (filtro opcional `?category=`) |
| `GET` | `/api/v1/products/{id}` | Público | Detalle de un producto activo |
| `POST` | `/api/v1/products` | `ADMIN` | Crea un producto |
| `PUT` | `/api/v1/products/{id}` | `ADMIN` | Actualiza un producto existente |
| `DELETE` | `/api/v1/products/{id}` | `ADMIN` | Elimina un producto |
| `POST` | `/api/v1/orders/checkout` | Autenticado | Crea pedido (precios desde BD) e inicia pago Webpay |
| `GET` | `/api/v1/orders/my` | Autenticado | Pedidos del usuario del token |
| `GET` | `/api/v1/orders/{buyOrder}` | Dueño / `SELLER` / `ADMIN` | Detalle de un pedido |
| `GET` | `/api/v1/orders` | `SELLER`, `ADMIN` | Lista todas las órdenes |
| `GET/POST` | `/api/v1/payments/webpay/return` | Público (Transbank) | Retorno de Webpay: commit y redirección al frontend |
| `POST` | `/api/v1/contact` | Público | Envía un mensaje de contacto (`status = UNREAD`) |
| `GET` | `/api/v1/contact` | `ADMIN` | Lista mensajes (filtro opcional `?status=UNREAD\|READ\|REPLIED`) |
| `PATCH` | `/api/v1/contact/{id}/read` | `ADMIN` | Marca un mensaje como `READ` |
| `DELETE` | `/api/v1/contact/{id}` | `ADMIN` | Elimina un mensaje de contacto |

Códigos de error: `400` validación, `401` sin token / token vencido, `403` rol insuficiente, `404` no existe, `409` conflicto (email duplicado, sin stock), `502` falla de Transbank.

### Usuarios de prueba

| Rol | Email | Contraseña |
| :--- | :--- | :--- |
| `ADMIN` | `admin@tienda.cl` | `admin123` |
| `SELLER` | `vendedor@tienda.cl` | `vendedor123` (se crea al iniciar `user-auth-service`) |
| `CLIENT` | registrarse desde `/register` | — |

### Pago con Transbank Webpay Plus (ambiente de integración)

```text
1. React  ── POST /api/v1/orders/checkout ──►  catalog-service  (recalcula total, valida stock, pedido PENDING_PAYMENT)
2. catalog-service ── POST /transactions ──►  Transbank         (retorna token + url)
3. React  ── form POST token_ws ──►  Webpay   (el usuario paga)
4. Webpay ── redirige el navegador ──►  /api/v1/payments/webpay/return
5. catalog-service ── PUT /transactions/{token} (commit) ──► Transbank  → PAID / REJECTED, descuenta stock
6. catalog-service ── 302 ──►  http://localhost:3000/#/pago/resultado?status=PAID&buyOrder=...
```

Tarjetas de prueba: **VISA `4051 8856 0044 6623`** (aprobada), CVV `123`, cualquier fecha futura; **Mastercard `5186 0595 5959 0568`** (rechazada). En la autenticación del banco: RUT `11.111.111-1`, clave `123`.

### Tests

```bash
./gradlew test        # o en IntelliJ: clic derecho sobre src/test → Run 'Tests'
```

- `catalog-service`: `ProductServiceTest`, `OrderServiceTest` (precios desde BD, stock, tamaños, commit aprobado/rechazado, idempotencia).
- `user-auth-service`: `AuthServiceTest` (BCrypt, rol CLIENT, email duplicado, credenciales inválidas, renovación JWT), `JwtServiceTest` (claims, expiración, firma, refresh token).

---

## 5. Documentación Complementaria y Pruebas

- **Documento ERS:** [`docs/ERS_AURUM_BAKERY.md`](docs/ERS_AURUM_BAKERY.md)
- **Manual de Usuario:** [`docs/MANUAL_DE_USUARIO.md`](docs/MANUAL_DE_USUARIO.md)
- **Documento de Cobertura del Testing:** [`docs/COBERTURA_TESTING.md`](docs/COBERTURA_TESTING.md)
- **Informe de APIs e Integración:** [`docs/INFORME_INTEGRACION_AURUM_BAKERY.md`](docs/INFORME_INTEGRACION_AURUM_BAKERY.md)
- **Bitácora, arquitectura de conexión, guía de estudio y explicación de solicitudes HTTP:** [`docs/BITACORA_GUIA_ESTUDIO_HTTP.md`](docs/BITACORA_GUIA_ESTUDIO_HTTP.md)
- **Colección Postman:** [`docs/AurumBakery.postman_collection.json`](docs/AurumBakery.postman_collection.json) (Import → File; ejecuta primero los logins)
- **Colección HTTP ejecutable (IntelliJ / VS Code REST Client):** [`docs/api-requests.http`](docs/api-requests.http)

### Pruebas rápidas con `curl`

```bash
# 1. Login de Administrador
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@tienda.cl","password":"admin123"}'

# 2. Vista Agregada de Catálogo (BFF)
curl http://localhost:8080/api/v1/bff/catalog-view

# 3. Dashboard Administrativo Agregado (BFF - Solo ADMIN)
curl http://localhost:8080/api/v1/bff/admin-dashboard \
  -H "Authorization: Bearer <TOKEN_JWT>"

# 4. Enviar Mensaje de Contacto (Público)
curl -X POST http://localhost:8080/api/v1/contact \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Camila Soto",
    "email": "camila@ejemplo.cl",
    "phone": "+56912345678",
    "subject": "Consulta de despacho",
    "message": "¿Realizan envíos a regiones?"
  }'
```
