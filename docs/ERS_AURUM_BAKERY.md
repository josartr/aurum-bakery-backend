# Especificación de Requisitos de Software (ERS) — Aurum Bakery

**Asignatura:** DSY1104 — Desarrollo Fullstack II (DuocUC)  
**Proyecto:** Plataforma E-Commerce **Aurum Bakery**  
**Repositorios:**
- Frontend: `josartr/aurum-bakery` (React 19 + Vite 8 + Bootstrap 5 + Vitest)
- Backend: `josartr/aurum-bakery-backend` (Java 21 + Spring Boot 3.5 + Spring Cloud Gateway + PostgreSQL 16)

---

## 1. Propósito y Alcance

Aurum Bakery es una tienda online de pastelería artesanal y panadería de masa madre ubicada en Providencia, Santiago de Chile. El sistema permite a visitantes y clientes explorar el catálogo de productos con tamaños y precios dinámicos, gestionar un carrito de compras persistente, realizar pagos mediante **Transbank Webpay Plus**, cotizar eventos y mesas dulces, enviar consultas de contacto y administrar inventario, pedidos y mensajes según el rol del usuario (`CLIENT`, `SELLER`, `ADMIN`).

---

## 2. Roles de Usuario

| Rol | Descripción | Permisos principales |
| :--- | :--- | :--- |
| **Visitante (No autenticado)** | Usuario público que navega la tienda | Ver inicio, catálogo, nosotros, eventos, cotizador, carrito local, enviar contacto, registrarse e iniciar sesión |
| **CLIENT** | Cliente registrado | Todo lo del visitante + checkout con Webpay Plus + consultar su historial en `Mis pedidos` (`#/mis-pedidos`) |
| **SELLER** | Vendedor de tienda | Acceso al panel interno (`#/admin`) en modo **solo lectura** de inventario de productos y listado global de órdenes |
| **ADMIN** | Administrador del sistema | Acceso completo al panel (`#/admin`): métricas BFF, CRUD de productos (`POST/PUT/DELETE`), gestión de órdenes, lectura/eliminación de mensajes de contacto y listado de usuarios |

---

## 3. Requisitos Funcionales (RF)

| ID | Requisito | Implementación / Evidencia |
| :--- | :--- | :--- |
| **RF-01** | Visualización institucional (Inicio, Nosotros con video del atelier, Eventos con calculadora y FAQ) | `Inicio.jsx`, `Nosotros.jsx`, `Eventos.jsx` |
| **RF-02** | Catálogo interactivo con búsqueda en tiempo real, filtro por categoría, skeleton screens y selección de sabores/tamaños | `Catalogo.jsx`, `useCatalog.js`, `GET /api/v1/bff/catalog-view` |
| **RF-03** | Carrito lateral persistente en `localStorage` con cantidades y tipo de entrega (retiro / despacho) | `CartContext.jsx`, `CartDrawer.jsx` |
| **RF-04** | Registro de nuevos clientes (`CLIENT`) con validación cliente y servidor y encriptación BCrypt | `RegisterPage.jsx`, `POST /api/v1/auth/register` |
| **RF-05** | Inicio de sesión con JWT (HS256), persistencia ante recargas (F5) y renovación segura con Refresh Token | `LoginPage.jsx`, `AuthContext.jsx`, `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh` |
| **RF-06** | Restricción de acceso por rol en frontend y backend | `ProtectedRoute.jsx`, `Header.jsx`, `SecurityConfig.java`, `@PreAuthorize` |
| **RF-07** | Checkout y pago integrado con Transbank Webpay Plus (recalculo de precios desde BD y descuento de stock) | `CartDrawer.jsx`, `PagoResultado.jsx`, `OrderController.java`, `PaymentController.java` |
| **RF-08** | Historial de pedidos del cliente autenticado | `MisPedidos.jsx`, `GET /api/v1/orders/my` |
| **RF-09** | Panel administrativo con métricas agregadas y CRUD completo de productos | `AdminDashboardPage.jsx`, `GET /api/v1/bff/admin-dashboard`, `ProductController.java` |
| **RF-10** | Formulario de contacto con validación JS contextual y bandeja administrativa (listar, marcar leído, eliminar) | `Contacto.jsx`, `AdminDashboardPage.jsx`, `ContactController.java` |

---

## 4. Requisitos No Funcionales (RNF)

- **RNF-01 — Arquitectura:** Microservicios desacoplados (`api-gateway`, `bff-service`, `user-auth-service`, `catalog-service`, `contact-service`) con base de datos por servicio en PostgreSQL 16 y migraciones versionadas con Flyway.
- **RNF-02 — Seguridad:** Contraseñas encriptadas con `BCryptPasswordEncoder`; autenticación stateless con JWT HS256 y renovación vía `refreshToken`; respuestas `401 Unauthorized` para token ausente/vencido y `403 Forbidden` para rol insuficiente.
- **RNF-03 — Responsividad y Estándares Web:** HTML5 semántico (`<header>`, `<nav>`, `<main>`, `<section>`, `<article>`, `<footer>`), CSS3 externo y sistema de grilla responsivo con **Bootstrap 5**.
- **RNF-04 — Documentación de APIs:** OpenAPI 3 / Swagger UI centralizado en `http://localhost:8080/swagger-ui.html`, colección Postman y archivo `.http`.
- **RNF-05 — Calidad y Testeo:** Pruebas unitarias en Frontend con **Vitest + React Testing Library** (con reporte de cobertura `@vitest/coverage-v8`) y en Backend con **JUnit 5 + Mockito**.
