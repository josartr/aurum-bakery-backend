# Informe Final de Integración, Verificación HTTP y Guía — Aurum Bakery

**Fecha:** 2026-11-16  
**Proyectos integrados:**
- **Backend:** `aurum-bakery-backend` (Java 21 · Spring Boot 3.5.0 · Spring Cloud Gateway · WebFlux BFF · PostgreSQL 16 · Flyway · Docker Compose)
- **Frontend:** `Aurum-Bakery` (React 19 · Vite 8 · `HashRouter` · Axios · Vitest)

---

## 1. Resumen Ejecutivo

Se resolvió el fallo de arranque y Swagger en `user-auth-service`, se alineó el dominio del catálogo en PostgreSQL con las 24 creaciones reales de **Aurum Bakery**, se conectaron todos los flujos de autenticación, catálogo híbrido, panel administrativo y contacto entre el frontend y el backend vía API Gateway (`:8080`), se actualizaron ambos `README.md` y se validaron **25/25 solicitudes HTTP reales** junto con las pruebas unitarias/componentes del frontend (**16/16 tests**) y el build de producción.

---

## 2. Bitácora de Cambios Realizados

### 2.1 Backend (`aurum-bakery-backend`)
1. **Reparación de `user-auth-service` y Swagger:**
   - **Diagnóstico:** el contenedor estaba en crash loop porque la imagen Docker compilada con `springdoc-openapi` `2.8.8` invocaba `HateoasProperties.getUseHalAsDefaultJsonMediaType()`, método renombrado a `isUseHalAsDefaultJsonMediaType()` en Spring Boot `3.5.0`.
   - **Acción:** se creó `.dockerignore` (excluyendo `.git`, `.gradle`, `.idea`, `build`, `*/build`, `.env`) y se reconstruyó `tienda-user-auth-service` con `springdoc-openapi-starter-webmvc-ui:2.8.9`.
2. **Alineación del Catálogo en BD (`catalog-service`):**
   - **Acción:** se creó la migración Flyway `catalog-service/src/main/resources/db/migration/V3__seed_aurum_bakery_products.sql`, eliminando los 4 productos iniciales de electrónica e insertando los **24 productos de Aurum Bakery** distribuidos en `Pasteles`, `Bollería`, `Galletas`, `Tortas`, `Panadería` y `Brunch`.
   - **Despliegue:** se reconstruyó y reinició `tienda-catalog-service` en Docker.
3. **Documentación y colección HTTP:**
   - Se actualizó `README.md`.
   - Se creó `docs/BITACORA_GUIA_ESTUDIO_HTTP.md` (bitácora, arquitectura de conexión, guía de estudio y explicación detallada de endpoints).
   - Se creó `docs/api-requests.http` (colección ejecutable para IntelliJ IDEA / VS Code).

### 2.2 Frontend (`C:\Users\jart-\Documents\Proyectos\Aurum-Bakery`)
1. **Servicios e interceptor (`src/services/`):**
   - `api.js`: redirección corregida para `HashRouter` (`window.location.hash = '#/login'`) solo ante `401` (o `403` sin token), evitando expulsar al usuario en `403` o durante `/auth/*`.
   - `authService.js`: persistencia de JWT y usuario tanto en `login()` como en `register()`.
   - `bffService.js`: agregado `getCatalogView()` (`GET /api/v1/bff/catalog-view`).
   - `contactService.js`: agregado `delete(id)` (`DELETE /api/v1/contact/{id}`).
2. **Páginas conectadas (`src/pages/`):**
   - `LoginPage.jsx` y `RegisterPage.jsx`: conectados a `authService` + `AuthContext` (con validación de contraseña ≥ 6 caracteres alineada al backend y redirección por rol).
   - `AdminDashboardPage.jsx`: corregidos `stats?.unreadMessagesCount` (antes `unreadMessages`), estado de mensajes `status === 'UNREAD'` (`UNREAD | READ | REPLIED`), borrado de mensajes y retroalimentación de éxito/error.
   - `Catalogo.jsx` e `Inicio.jsx` + `src/utils/catalogMapper.js`: implementado el **enfoque híbrido** que carga los productos vivos desde `/api/v1/bff/catalog-view` y los combina con las imágenes locales, badges, unidades, sabores y 3 tamaños por torta de `src/data/products.js`.
3. **Pruebas y documentación:**
   - `Header.test.jsx` y `Contacto.test.jsx` actualizados para `AuthProvider`/`MemoryRouter` y mock de `contactService.send`.
   - `README.md` actualizado con arquitectura, variables de entorno, scripts y estructura completa.

---

## 3. Arquitectura de Conexión Frontend ↔ Backend

```text
Aurum-Bakery (React + Vite :3000)
   │  Axios (VITE_API_URL=http://localhost:8080/api)
   │  Authorization: Bearer <JWT>
   ▼
api-gateway (:8080) ── CORS (:3000, :5173) + Swagger unificado (/swagger-ui.html)
   │  /api/**
   ▼
bff-service (:8083)
   ├── /api/v1/bff/catalog-view     ──► catalog-service (:8082)
   ├── /api/v1/bff/admin-dashboard  ──► Mono.zip(user-auth + catalog + contact)
   └── Proxy transparente        ──► :8081 / :8082 / :8084
```

---

## 4. Resultados de Verificación de Solicitudes HTTP (En Vivo contra `:8080`)

Todas las solicitudes definidas en `docs/api-requests.http` (más casos negativos de control `401`, `403` y `409`) fueron ejecutadas contra `http://localhost:8080`:

| ID | Prueba | Método | Ruta | Código | Tiempo | Resultado observado |
| :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| `1.1` | Registrar cliente | `POST` | `/api/v1/auth/register` | `201` | 3738 ms | `role=CLIENT`, JWT emitido + `_links` |
| `1.1b` | Registro duplicado | `POST` | `/api/v1/auth/register` | `409` | 198 ms | `Conflict` por email existente |
| `1.2` | Login Administrador | `POST` | `/api/v1/auth/login` | `200` | 710 ms | `role=ADMIN`, JWT emitido + `_links` admin |
| `1.3` | Login Cliente | `POST` | `/api/v1/auth/login` | `200` | 828 ms | `role=CLIENT`, JWT emitido |
| `1.3b` | Login inválido | `POST` | `/api/v1/auth/login` | `401` | 1263 ms | `Unauthorized` por password incorrecta |
| `1.4` | Listar usuarios (`ADMIN`) | `GET` | `/api/v1/users` | `200` | 203 ms | `Array(2)` usuarios retornados |
| `1.4b` | Listar usuarios (`CLIENT`) | `GET` | `/api/v1/users` | `403` | 223 ms | Acceso denegado a rol `CLIENT` |
| `2.1` | BFF Catalog View | `GET` | `/api/v1/bff/catalog-view` | `200` | 221 ms | `totalProducts=24`, 6 categorías |
| `2.2` | BFF Admin Dashboard | `GET` | `/api/v1/bff/admin-dashboard` | `200` | 295 ms | Métricas agregadas (`totalProducts=24`) |
| `3.1` | Listar productos | `GET` | `/api/v1/products` | `200` | 112 ms | `Array(24)` productos activos |
| `3.2` | Filtrar por categoría | `GET` | `/api/v1/products?category=Tortas` | `200` | 274 ms | `Array(8)` tortas activas |
| `3.3` | Detalle por ID | `GET` | `/api/v1/products/5` | `200` | 122 ms | Producto `id=5` retornado |
| `3.4` | Crear producto (`ADMIN`) | `POST` | `/api/v1/products` | `201` | 1698 ms | Producto creado (`id=29`) |
| `3.5` | Actualizar producto (`ADMIN`) | `PUT` | `/api/v1/products/29` | `200` | 436 ms | Producto actualizado (`id=29`) |
| `3.6` | Eliminar producto (`ADMIN`) | `DELETE` | `/api/v1/products/29` | `204` | 408 ms | Eliminado sin contenido |
| `4.1` | Enviar contacto (Público) | `POST` | `/api/v1/contact` | `201` | 486 ms | Creado con `status=UNREAD` |
| `4.2` | Listar mensajes (`ADMIN`) | `GET` | `/api/v1/contact` | `200` | 264 ms | `Array(1)` retornado |
| `4.3` | Filtrar mensajes `UNREAD` | `GET` | `/api/v1/contact?status=UNREAD` | `200` | 120 ms | `Array(1)` retornado |
| `4.4` | Marcar leído (`ADMIN`) | `PATCH` | `/api/v1/contact/2/read` | `200` | 118 ms | Estado actualizado a `status=READ` |
| `4.5` | Eliminar mensaje (`ADMIN`) | `DELETE` | `/api/v1/contact/2` | `204` | 108 ms | Eliminado sin contenido |
| `5.1` | OpenAPI User & Auth | `GET` | `/docs/user-auth-service/v3/api-docs` | `200` | 961 ms | `OpenAPI 3.1.0 (User & Auth Service API)` |
| `5.2` | OpenAPI Catalog | `GET` | `/docs/catalog-service/v3/api-docs` | `200` | 1599 ms | `OpenAPI 3.1.0 (Catalog Service API)` |
| `5.3` | OpenAPI Contact | `GET` | `/docs/contact-service/v3/api-docs` | `200` | 1076 ms | `OpenAPI 3.1.0 (Contact Service API)` |
| `5.4` | OpenAPI BFF | `GET` | `/docs/bff-service/v3/api-docs` | `200` | 178 ms | `OpenAPI 3.1.0 (BFF Service API)` |
| `5.5` | Gateway Health | `GET` | `/actuator/health` | `200` | 954 ms | `status=UP` |

> Los datos temporales generados durante la verificación (producto `id=29`, mensaje `id=2` y usuario de prueba) fueron eliminados al finalizar para dejar las bases de datos limpias.

---

## 5. Verificación de Compilación, Contenedores y Tests del Frontend

- **Contenedores Docker (`docker compose ps`):** los 6 contenedores activos (`tienda-postgres` healthy, `tienda-user-auth-service`, `tienda-catalog-service`, `tienda-contact-service`, `tienda-bff-service`, `tienda-api-gateway`).
- **Build de producción Frontend (`npm run build`):** exitoso (`✓ built in 2.32s`).
- **Pruebas Frontend (`vitest --run --no-file-parallelism --testTimeout=15000`):** **6/6 archivos, 16/16 tests pasando** (`Catalogo.test.jsx`, `Nosotros.test.jsx`, `App.test.jsx`, `Eventos.test.jsx`, `Contacto.test.jsx`, `Header.test.jsx`).

---

## 6. Referencias Rápidas de Documentación y Guía de Estudio

- **Guía de estudio y explicación de cada endpoint HTTP:** `docs/BITACORA_GUIA_ESTUDIO_HTTP.md`
- **Colección HTTP ejecutable:** `docs/api-requests.http`
- **README Backend:** `README.md`
- **README Frontend:** `../Aurum-Bakery/README.md`
