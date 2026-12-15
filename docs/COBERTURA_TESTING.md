# Documento de Cobertura de Testing — Aurum Bakery

**Asignatura:** DSY1104 — Desarrollo Fullstack II (DuocUC)  
**Herramientas utilizadas:**
- **Frontend:** Vitest 5 (`jsdom`), React Testing Library (`@testing-library/react`, `@testing-library/jest-dom`) y `@vitest/coverage-v8`
- **Backend:** JUnit 5, Mockito y AssertJ (Gradle `./gradlew test`)

---

## 1. Resumen de Ejecución Frontend (`npx vitest run --coverage`)

- **Archivos de prueba:** `11 passed (11)`
- **Casos de prueba totales:** `31 passed (31)`
- **Cobertura global (V8):**
  - **Statements:** `58.67%`
  - **Branches:** `51.78%`
  - **Functions:** `49.81%`
  - **Lines:** `60.43%`

### Detalle de Suites y Cobertura por Módulo Crítico

| Archivo / Módulo | % Stmts | % Branch | % Funcs | % Lines | Casos cubiertos |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `src/components/ProtectedRoute.jsx` | 100% | 100% | 100% | 100% | Redirección sin sesión a `/login`, bloqueo por rol insuficiente y acceso autorizado (`ADMIN`/`SELLER`) |
| `src/pages/LoginPage.jsx` | 96.66% | 100% | 80% | 96.55% | Validación JS por campo, envío a `authService.login`, manejo de error `401` |
| `src/pages/RegisterPage.jsx` | 94.87% | 100% | 85.71% | 94.87% | Validación JS de nombre, email, largo contraseña (8+) y confirmación; registro exitoso |
| `src/App.jsx` | 87.50% | 66.66% | 66.66% | 86.95% | Flujo E2E de navegación Inicio → Eventos → Contacto con presupuesto prellenado |
| `src/pages/Catalogo.jsx` | 86.45% | 76.61% | 87.50% | 90.69% | Carga desde BFF mockeado, skeleton screens, búsqueda sin resultados, modal de detalle, 3 tamaños por torta y selección obligatoria |
| `src/pages/Contacto.jsx` | 80.55% | 65.51% | 100% | 80.55% | Información del atelier, validación de campos obligatorios/email, envío exitoso `201` y error del backend |
| `src/pages/Eventos.jsx` | 71.69% | 41.93% | 62.50% | 70.58% | Calculadora interactiva de invitados, cambio de logística y transferencia de cotización a Contacto |
| `src/context/AuthContext.jsx` | 70.32% | 45.00% | 80% | 71.26% | Decodificación JWT, detección de expiración, persistencia de `token` y `refreshToken` en `localStorage`, restauración al recargar y logout |
| `src/pages/AdminDashboardPage.jsx` | 48.42% | 55.00% | 57.14% | 50.60% | Restricción de vistas `ADMIN` vs `SELLER`, listado de productos/órdenes, marcar mensaje leído y eliminar mensaje |
| `src/pages/Nosotros.jsx` | 57.14% | 100% | 50% | 57.14% | Historia del obrador, pilares artesanales, video embebido y navegación a vitrina |
| `src/components/Header.jsx` | 50.00% | 40.62% | 50% | 50.00% | Marca, apertura/cierre de menú móvil y navegación mediante enlaces semánticos |
| `src/utils/formatters.js` | 100% | 100% | 100% | 100% | Formateo de moneda chilena (CLP) |

---

## 2. Pruebas Unitarias Backend (`./gradlew test`)

- **`user-auth-service`:**
  - `JwtServiceTest`: generación de access token (`email`, `role`, `userId`, `type=access`), rechazo de tokens vencidos/manipulados/con otra firma, generación y validación de `refreshToken` (`type=refresh`), y rechazo de access token usado como refresh token.
  - `AuthServiceTest`: registro con rol `CLIENT` y contraseña BCrypt, rechazo `409 Conflict` por email duplicado, rechazo `401 Unauthorized` por credenciales inválidas, y renovación de par de tokens (`refresh`) válida e inválida.
- **`catalog-service`:**
  - `ProductServiceTest`: listado, búsqueda, creación, actualización y eliminación de productos.
  - `OrderServiceTest`: cálculo de precios desde base de datos, validación y descuento de stock, tamaños, commit Webpay aprobado/rechazado e idempotencia.

---

## 3. Cómo Reproducir el Reporte Localmente

```bash
# Frontend (genera reporte en consola y en coverage/index.html)
cd aurum-bakery
npx vitest run --coverage

# Backend
cd aurum-bakery-backend
./gradlew test
```
