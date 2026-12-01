# Bitácora, Conexión, Guía de Estudio y Solicitudes HTTP — Aurum Bakery

Documentación técnica integral de la plataforma **Aurum Bakery**, abarcando el backend de microservicios (`aurum-bakery-backend`) y la SPA en React (`Aurum-Bakery`).

---

## 1. Bitácora de Trabajo Realizado

### Fase A — Diagnóstico y reparación de Swagger en `user-auth-service`
1. **Problema detectado:**
   - El contenedor `tienda-user-auth-service` estaba en **crash loop** (reiniciándose en bucle) y al consultar `/docs/user-auth-service/v3/api-docs` desde el API Gateway devolvía `500 Internal Server Error`.
2. **Causa raíz:**
   - `user-auth-service` es el único microservicio que combina **Spring Boot `3.5.0`** con **`spring-boot-starter-hateoas`**.
   - Spring Boot `3.5.0` renombró `HateoasProperties.getUseHalAsDefaultJsonMediaType()` a `isUseHalAsDefaultJsonMediaType()`.
   - La imagen Docker existente había sido compilada con `springdoc-openapi` `2.8.8` (antes del commit que subió a `2.8.9`), provocando un `NoSuchMethodError` en `HateoasHalProvider.isHalEnabled(...)` al iniciar el `ApplicationContext`.
   - Además, no existía `.dockerignore`, por lo que `COPY . .` en `Dockerfile` copiaba carpetas `build/` y `.gradle/` del host al contexto de Docker.
3. **Solución aplicada:**
   - Se creó `.dockerignore` en la raíz de `aurum-bakery-backend` excluyendo `.git`, `.gradle`, `.idea`, `build`, `*/build` y `.env`.
   - Se detuvo el contenedor en bucle y se reconstruyó únicamente `user-auth-service` (`docker compose build user-auth-service` + `docker compose up -d --no-deps user-auth-service`) ya con `springdoc-openapi-starter-webmvc-ui:2.8.9`.
   - Se verificó `200 OK` en `/v3/api-docs`, `/swagger-ui/index.html` y `/docs/user-auth-service/v3/api-docs`.

### Fase B — Análisis de integración Frontend ↔ Backend y brechas encontradas
Al cruzar `aurum-bakery-backend` con `C:\Users\jart-\Documents\Proyectos\Aurum-Bakery` se identificaron 4 desajustes:
1. **Login y Registro sin conectar:** `LoginPage.jsx` y `RegisterPage.jsx` mostraban mensajes placeholder sin llamar a `authService` ni `AuthContext`; además `RegisterPage.jsx` exigía 8 caracteres mientras el backend valida mínimo 6 (`@Size(min = 6)`).
2. **Interceptor Axios incompatible con `HashRouter`:** `api.js` redirigía a `/login` (recargando la app y perdiendo la ruta `#/login`) y borraba la sesión ante un `403` aunque el usuario estuviera autenticado.
3. **Bugs de contrato en `AdminDashboardPage.jsx`:**
   - Leía `stats?.unreadMessages` (array de objetos) en lugar de `stats?.unreadMessagesCount` (número).
   - Evaluaba `message.read` (booleano inexistente) en lugar de `message.status` (`UNREAD | READ | REPLIED`).
4. **Catálogo desconectado y seed de otro dominio:**
   - `Catalogo.jsx` e `Inicio.jsx` leían datos locales estáticos de `src/data/products.js`.
   - `V2__seed_products.sql` en `catalog-service` tenía 4 productos de electrónica en lugar de las 24 creaciones de pastelería.

### Fase C — Conexión híbrida implementada
1. **Backend (`aurum-bakery-backend`):**
   - Se creó la migración Flyway `catalog-service/src/main/resources/db/migration/V3__seed_aurum_bakery_products.sql`, reemplazando los 4 productos de electrónica por los **24 productos de Aurum Bakery** (`Pasteles`, `Bollería`, `Galletas`, `Tortas`, `Panadería`, `Brunch`).
   - Se reconstruyó `catalog-service` en Docker para aplicar `V3` en `db_tienda_catalog`.
2. **Frontend (`Aurum-Bakery`):**
   - `src/services/api.js`: redirección corregida a `#/login` solo en `401` (o `403` sin token), evitando bucles en endpoints de auth.
   - `src/services/authService.js`: persistencia automática de `token` y `user` tanto en `login()` como en `register()`.
   - `src/services/bffService.js` y `src/services/contactService.js`: se agregaron `getCatalogView()` y `delete(id)`.
   - `src/pages/LoginPage.jsx` y `src/pages/RegisterPage.jsx`: conectados a `authService` + `useAuth().login` con manejo de errores del backend y loading.
   - `src/pages/AdminDashboardPage.jsx`: corregidos `unreadMessagesCount`, `status === 'UNREAD'`, eliminación de mensajes (`DELETE /api/v1/contact/{id}`), actualización de métricas en tiempo real y mensajes de éxito/error.
   - `src/utils/catalogMapper.js` + `src/pages/Catalogo.jsx` + `src/pages/Inicio.jsx`: implementado **enfoque híbrido** (`GET /api/v1/bff/catalog-view` fusionado con `products.js` para mantener intactas las fotografías locales, badges, unidades, sabores y 3 tamaños por torta, mientras precios, stock y altas/bajas desde Admin vienen en vivo desde PostgreSQL).
   - `src/components/Header.test.jsx` y `src/pages/Contacto.test.jsx`: actualizados para envolver con `MemoryRouter`/`AuthProvider` y mockear `contactService.send`.

### Fase D — Verificación ejecutada
- **Backend E2E (`http://localhost:8080/api`):**
  - `GET /api/v1/bff/catalog-view` → `24` productos y `6` categorías.
  - `POST /api/v1/auth/login` (`admin@tienda.cl`) → JWT `ADMIN`.
  - `GET /api/v1/bff/admin-dashboard` → `{ totalUsers: 1, totalProducts: 24, unreadMessagesCount: 0 }`.
  - Ciclo completo de contacto (`POST` → `PATCH /read` → `DELETE`) verificado con estados `UNREAD` → `READ` → `204`.
- **Frontend (`Aurum-Bakery`):**
  - `npm run build` (`vite build`): compilación exitosa.
  - `vitest --run --no-file-parallelism --testTimeout=15000`: **6/6 archivos, 16/16 tests pasando**.

---

## 2. Cómo se Conectan Ambos Proyectos

```text
[React SPA :3000]
   │  VITE_API_URL=http://localhost:8080/api
   │  Axios (src/services/api.js) adjunta Authorization: Bearer <token>
   ▼
[api-gateway :8080] (Spring Cloud Gateway WebFlux)
   │  1. Aplica CORS global para http://localhost:3000 y http://localhost:5173
   │  2. /api/**  ──────────► [bff-service :8083]
   │  3. /docs/{svc}/** ────► RewritePath ────► /v3/api-docs de cada servicio
   ▼
[bff-service :8083] (Spring WebFlux + WebClient)
   │  • Proxy transparente (BffProxyController):
   │      /api/v1/auth/**, /api/v1/users/** ──► user-auth-service:8081
   │      /api/v1/products/**            ──► catalog-service:8082
   │      /api/v1/contact/**             ──► contact-service:8084
   │  • Endpoints compuestos (BffAggregationController):
   │      GET /api/v1/bff/catalog-view     ──► consulta catalog-service y calcula categorías
   │      GET /api/v1/bff/admin-dashboard  ──► valida rol ADMIN (JwtTokenInspector) y
   │                                        combina en paralelo con Mono.zip(...)
   │                                        usuarios + productos + mensajes UNREAD
   ▼
[PostgreSQL 16 :5432] (Database-per-Service)
   ├── db_tienda_users
   ├── db_tienda_catalog
   └── db_tienda_contact
```

### Flujo del Enfoque Híbrido en el Catálogo
1. `Catalogo.jsx` e `Inicio.jsx` arrancan con `staticProducts` (`src/data/products.js`) como estado inicial (render inmediato sin parpadeo y compatibilidad con tests).
2. Al montar, llaman a `GET http://localhost:8080/api/v1/bff/catalog-view`.
3. `mergeCatalogProducts()` (`src/utils/catalogMapper.js`) cruza cada producto de PostgreSQL por nombre:
   - Si coincide con uno de los 24 productos base, conserva su fotografía importada por Vite, `badge`, `unit`, `details`, `options` y `sizes`, pero **sobrescribe `id`, `price`, `stock`, `description`, `category` y `active` desde el backend**.
   - Si fue creado recientemente desde `#/admin`, lo coloca al inicio del catálogo con insignia `"Nuevo"` y la `imageUrl` ingresada (o imagen fallback).

---

## 3. Guía de Estudio (Conceptos Clave para Defender el Proyecto)

### 3.1 Arquitectura de Microservicios y Patrones
- **API Gateway (`api-gateway`):** Punto único de entrada (`:8080`). Centraliza CORS (así el navegador solo habla con un origen backend), oculta puertos internos (`8081..8084`) y agrega la documentación OpenAPI de todos los servicios en un solo Swagger UI.
- **BFF — Backend for Frontend (`bff-service`):** Capa intermedia adaptada a las necesidades de la UI React.
  - Evita que el frontend haga múltiples llamadas separadas en pantallas complejas: `GET /api/v1/bff/admin-dashboard` usa programación reactiva (`Mono.zip`) en `BffAggregationService` para consultar en paralelo a `user-auth-service`, `catalog-service` y `contact-service`.
  - Además actúa como proxy transparente (`BffProxyController`) manteniendo los encabezados `Authorization` y `Content-Type`.
- **Database per Service:** Cada microservicio de dominio tiene su propia base de datos en PostgreSQL (`db_tienda_users`, `db_tienda_catalog`, `db_tienda_contact`) gestionada con **Flyway** (migraciones versionadas `V1`, `V2`, `V3` con validación de checksum). Ningún servicio consulta las tablas de otro directamente.

### 3.2 Seguridad Stateless con JWT (HS256)
- **¿Por qué Stateless?** En `SecurityConfig`, `SessionCreationPolicy.STATELESS` indica que el servidor no guarda sesiones en memoria (`HttpSession`). Cada petición protegida se autentica por sí sola mediante el header `Authorization: Bearer <token>`.
- **¿Cómo se valida el token?** Todos los microservicios comparten el mismo `JWT_SECRET` (clave HMAC-SHA256 de ≥ 256 bits).
  - `user-auth-service` (`JwtService`) **emite** el token en `/login` y `/register` con claims `sub` (email), `role` (`CLIENT` o `ADMIN`), `userId`, `iat` y `exp` (24 horas).
  - `catalog-service`, `contact-service` y `user-auth-service` tienen un filtro `JwtAuthFilter` (`OncePerRequestFilter`) que valida firma/expiración y carga `ROLE_<role>` en el `SecurityContextHolder`.
  - `bff-service` usa `JwtTokenInspector` para exigir `role == ADMIN` antes de disparar las 3 llamadas internas de `/admin-dashboard`.

### 3.3 HATEOAS, Springdoc OpenAPI y el caso Spring Boot 3.5
- **HATEOAS (`EntityModel<AuthResponse>`):** En `user-auth-service`, las respuestas de login y registro incluyen `_links` (`self`, `login`, `catalog`, `catalog-view`, y si es `ADMIN` agrega `users` y `admin-dashboard`), guiando al cliente sobre acciones disponibles.
- **Compatibilidad Spring Boot 3.5 + Springdoc:** Spring Boot 3.5 renombró `getUseHalAsDefaultJsonMediaType()` a `isUseHalAsDefaultJsonMediaType()`. `springdoc` `2.8.8` fallaba al arrancar cuando había `spring-boot-starter-hateoas`; la actualización a `2.8.9` lo corrigió.

### 3.4 Frontend React + Vite + Axios + HashRouter
- **`HashRouter` (`#/...`):** Permite navegar entre rutas (`/catalogo`, `/login`, `/admin`) sin requerir reescritura en servidor estático. Por eso en el interceptor de Axios se redirige con `window.location.hash = '#/login'` y no `window.location.href = '/login'`.
- **Estado global (`AuthContext` y `CartContext`):**
  - `AuthContext` sincroniza `token` y `user` con `localStorage`, expone `isAuthenticated`, `role`, `login()` (redirige a `/admin` si es `ADMIN` o `/` si es `CLIENT`) y `logout()`.
  - `ProtectedRoute` protege `#/admin` verificando `isAuthenticated` y `requiredRole="ADMIN"`.
- **Testing con Vitest + Testing Library:** Se ejecutan pruebas en `jsdom` simulando eventos de usuario (`fireEvent`), aislando dependencias HTTP externas mediante mocks (`vi.mock`) cuando el test es unitario.

---

## 4. Explicación Detallada de las Solicitudes HTTP

Todas las solicitudes del frontend pasan por **`http://localhost:8080`** (`api-gateway`).

### 4.1 Registro de Cliente — `POST /api/v1/auth/register`
- **Acceso:** Público.
- **Flujo:** React (`RegisterPage.jsx`) → Gateway (`:8080`) → BFF proxy (`:8083`) → `user-auth-service` (`:8081`).
- **Headers:** `Content-Type: application/json`
- **Body:**
  ```json
  {
    "fullName": "Sofía Martínez",
    "email": "sofia@aurum.cl",
    "password": "password123"
  }
  ```
- **Validaciones backend (`RegisterRequest`):** `fullName` (2–150 caracteres), `email` válido, `password` (6–100 caracteres). Si el email ya existe retorna **`409 Conflict`**.
- **Respuesta (`201 Created`):**
  ```json
  {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "email": "sofia@aurum.cl",
    "role": "CLIENT",
    "fullName": "Sofía Martínez",
    "_links": {
      "self": { "href": "http://user-auth-service:8081/api/v1/auth/register" },
      "login": { "href": "http://user-auth-service:8081/api/v1/auth/login" },
      "catalog": { "href": "/api/v1/products" },
      "catalog-view": { "href": "/api/v1/bff/catalog-view" }
    }
  }
  ```

### 4.2 Inicio de Sesión — `POST /api/v1/auth/login`
- **Acceso:** Público.
- **Body:**
  ```json
  {
    "email": "admin@tienda.cl",
    "password": "admin123"
  }
  ```
- **Qué ocurre:** `AuthService` busca el usuario por email (`IgnoreCase`), compara la contraseña con BCrypt (`PasswordEncoder.matches`) y genera un JWT HS256. Si falla, retorna **`401 Unauthorized`**.
- **Respuesta (`200 OK`):** Igual que registro, y si `role` es `ADMIN` añade los enlaces HATEOAS `users` y `admin-dashboard`. En el frontend, `authService.login()` guarda `token` y `user` en `localStorage` y `AuthContext` navega a `#/admin`.

### 4.3 Listar Usuarios — `GET /api/v1/users`
- **Acceso:** Exclusivo `ADMIN`.
- **Headers:** `Authorization: Bearer <TOKEN_JWT>`
- **Qué ocurre:** `JwtAuthFilter` valida el JWT y `SecurityConfig` + `@PreAuthorize("hasRole('ADMIN')")` exigen rol `ADMIN`. Sin rol `ADMIN` devuelve **`403 Forbidden`**.
- **Respuesta (`200 OK`):** Arreglo de `UserResponse` ordenados por `createdAt` descendente (sin exponer el campo `password`).

### 4.4 Vista Agregada de Catálogo (BFF) — `GET /api/v1/bff/catalog-view`
- **Acceso:** Público.
- **Qué ocurre:** El BFF consulta `GET /api/v1/products` a `catalog-service`, extrae las categorías únicas ordenadas alfabéticamente y empaqueta todo en una sola respuesta para el frontend (`Catalogo.jsx` e `Inicio.jsx`).
- **Respuesta (`200 OK`):**
  ```json
  {
    "products": [
      {
        "id": 1,
        "name": "Macarons",
        "description": "Caja de macarons artesanales...",
        "price": 18990.00,
        "stock": 20,
        "category": "Pasteles",
        "imageUrl": "/assets/images/product_macarons_1794710284612.jpg",
        "active": true,
        "createdAt": "2026-11-17T01:18:00Z"
      }
    ],
    "categories": ["Bollería", "Brunch", "Galletas", "Panadería", "Pasteles", "Tortas"],
    "totalProducts": 24
  }
  ```

### 4.5 Dashboard Administrativo (BFF) — `GET /api/v1/bff/admin-dashboard`
- **Acceso:** Exclusivo `ADMIN`.
- **Headers:** `Authorization: Bearer <TOKEN_JWT>`
- **Qué ocurre:** `JwtTokenInspector` verifica firma y rol `ADMIN` en el BFF; luego `Mono.zip` ejecuta en paralelo `GET /api/v1/users`, `GET /api/v1/products` y `GET /api/v1/contact?status=UNREAD`.
- **Respuesta (`200 OK`):**
  ```json
  {
    "totalUsers": 1,
    "totalProducts": 24,
    "unreadMessagesCount": 2,
    "unreadMessages": [ ... ]
  }
  ```

### 4.6 CRUD de Productos — `/api/v1/products`
- **`GET /api/v1/products?category=Tortas` (Público):** Lista productos activos (filtrados opcionalmente por categoría).
- **`GET /api/v1/products/{id}` (Público):** Devuelve el producto activo o **`404 Not Found`**.
- **`POST /api/v1/products` (`ADMIN`):** Crea un producto en `db_tienda_catalog` y retorna **`201 Created`**.
  ```json
  {
    "name": "Tarta de Pistacho y Frambuesa",
    "description": "Masa sablée de almendras y crema de pistacho.",
    "price": 29900,
    "stock": 12,
    "category": "Pasteles",
    "imageUrl": "https://ejemplo.cl/tarta.jpg",
    "active": true
  }
  ```
- **`PUT /api/v1/products/{id}` (`ADMIN`):** Actualiza todos los campos del producto y retorna **`200 OK`**.
- **`DELETE /api/v1/products/{id}` (`ADMIN`):** Elimina el producto de la BD y retorna **`204 No Content`**.

### 4.7 Formulario de Contacto y Bandeja Admin — `/api/v1/contact`
- **`POST /api/v1/contact` (Público):** Usado por `Contacto.jsx`. Crea un registro con `status: "UNREAD"` y retorna **`201 Created`**.
  ```json
  {
    "name": "Camila Soto",
    "email": "camila@ejemplo.cl",
    "phone": "+56912345678",
    "subject": "Cotizar un evento",
    "message": "Solicito cotización de Mesa dulce para 50 invitados."
  }
  ```
- **`GET /api/v1/contact?status=UNREAD` (`ADMIN`):** Lista los mensajes ordenados del más reciente al más antiguo (el filtro `status` acepta `UNREAD`, `READ` o `REPLIED`).
- **`PATCH /api/v1/contact/{id}/read` (`ADMIN`):** Cambia `status` a `"READ"` y retorna **`200 OK`**.
- **`DELETE /api/v1/contact/{id}` (`ADMIN`):** Elimina el mensaje y retorna **`204 No Content`**.

### 4.8 Resumen de Códigos de Respuesta HTTP en la Plataforma
| Código | Significado en el proyecto | Causa habitual |
| :--- | :--- | :--- |
| `200 OK` | Operación exitosa con cuerpo | Login, consultas GET, actualización PUT/PATCH |
| `201 Created` | Recurso creado | Registro de usuario, creación de producto, envío de contacto |
| `204 No Content` | Eliminación exitosa sin cuerpo | `DELETE /api/v1/products/{id}` o `DELETE /api/v1/contact/{id}` |
| `400 Bad Request` | Error de validación (`@Valid`) | Campos vacíos, email inválido, precio/stock negativo, password < 6 |
| `401 Unauthorized` | No autenticado o token inválido | Credenciales incorrectas en login o JWT expirado/malformado |
| `403 Forbidden` | Sin permisos | Usuario `CLIENT` (o sin token) intentando acceder a rutas `ADMIN` |
| `404 Not Found` | Recurso inexistente | ID de producto o mensaje no encontrado |
| `409 Conflict` | Conflicto de negocio | Email ya registrado en `/api/v1/auth/register` |
