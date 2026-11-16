# Plataforma E-Commerce — Arquitectura de Microservicios (Java 21 + Spring Boot 3.5)

Plataforma backend modular basada en **Java 21**, **Spring Boot 3.5.0**, **Spring Cloud Gateway (2025.0.0)**, **BFF reactivo (WebFlux WebClient)**, **PostgreSQL 16**, **Flyway** y autenticación **JWT Stateless (JJWT 0.12.6 HS256)**.

---

## 1. Arquitectura y Puertos

```
Frontend React (:3000 / :5173)
       │
       ▼
┌──────────────────────────────┐
│  api-gateway (:8080)         │  CORS global + Enrutamiento + Swagger UI centralizado
└──────────────┬───────────────┘
               │  /api/**
               ▼
┌──────────────────────────────┐
│  bff-service (:8083)         │  Proxy transparente + Endpoints de agregación (/api/bff/**)
└───┬──────────┬───────────┬───┘
    │          │           │
    ▼          ▼           ▼
:8081       :8082       :8084
user-auth   catalog     contact
    │          │           │
    ▼          ▼           ▼
db_tienda_  db_tienda_  db_tienda_
users       catalog     contact
```

| Servicio | Puerto | Base de Datos | Responsabilidad |
| :--- | :--- | :--- | :--- |
| `api-gateway` | `8080` | — | Punto de entrada único, CORS (`5173`, `3000`), Swagger UI agregado |
| `bff-service` | `8083` | — | Proxy hacia microservicios + agregación `catalog-view` y `admin-dashboard` |
| `user-auth-service` | `8081` | `db_tienda_users` | RegisterPage, LoginPage JWT (HS256 + HATEOAS), listado admin de usuarios |
| `catalog-service` | `8082` | `db_tienda_catalog` | Catálogo público de productos + CRUD administrativo |
| `contact-service` | `8084` | `db_tienda_contact` | Formulario público de contacto + gestión admin (`UNREAD`, `READ`, `REPLIED`) |

---

## 2. Arranque Rápido con Docker Compose

```bash
cp .env.example .env
docker compose up --build -d
```

Verificar logs de migraciones Flyway y arranque:

```bash
docker compose logs -f api-gateway bff-service user-auth-service catalog-service contact-service
```

### Swagger UI Centralizado

Acceder en el navegador a:
- **Swagger UI Unificado:** `http://localhost:8080/swagger-ui.html`
  - Selector superior con las definiciones de `bff-service`, `user-auth-service`, `catalog-service` y `contact-service` servidas desde `/docs/{servicio}/v3/api-docs`.

---

## 3. Credenciales Administrador Inicial (Flyway Seed)

La migración `V2__seed_admin.sql` en `user-auth-service` crea automáticamente el administrador:
- **Email:** `admin@tienda.cl`
- **Password:** `admin123`
- **Rol:** `ADMIN`

---

## 4. Pruebas rápidas con `curl` (vía API Gateway `:8080`)

### LoginPage de Administrador
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@tienda.cl","password":"admin123"}'
```

### Vista Agregada de Catálogo (BFF)
```bash
curl http://localhost:8080/api/bff/catalog-view
```

### Dashboard Administrativo Agregado (BFF - Solo `ADMIN`)
```bash
curl http://localhost:8080/api/bff/admin-dashboard \
  -H "Authorization: Bearer <TOKEN_JWT>"
```

### Enviar Mensaje de Contacto (Público)
```bash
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
