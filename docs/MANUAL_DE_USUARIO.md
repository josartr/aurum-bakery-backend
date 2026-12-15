# Manual de Usuario — Aurum Bakery

## 1. Acceso al Sistema

1. Levantar los microservicios del backend:
   ```bash
   cd aurum-bakery-backend
   cp .env.example .env
   docker compose up --build -d
   ```
2. Levantar el frontend React:
   ```bash
   cd aurum-bakery
   npm install
   npm run dev
   ```
3. Abrir en el navegador: `http://localhost:3000`

### Credenciales de Prueba

| Rol | Correo | Contraseña | Acceso |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin@tienda.cl` | `admin123` | Panel administrativo completo (`#/admin`) |
| **SELLER** | `vendedor@tienda.cl` | `vendedor123` | Panel vendedor solo lectura (`#/admin`) |
| **CLIENT** | Crear cuenta en `#/register` | Mínimo 8 caracteres | Tienda, checkout y `Mis pedidos` (`#/mis-pedidos`) |

---

## 2. Guía para Visitantes y Clientes (`CLIENT`)

### 2.1 Explorar el Catálogo (`#/catalogo`)
- Use las pestañas de categoría (**Tortas**, **Bollería**, **Pasteles**, **Galletas**, **Panadería**, **Brunch**) o el buscador en tiempo real.
- Haga clic en **Ver detalle** para consultar descripción, ingredientes, tamaños disponibles y precios dinámicos.
- Presione **Añadir al carrito** (si el producto tiene variedades o tamaños, el modal solicitará seleccionarlos antes de agregar).

### 2.2 Carrito y Pago con Webpay Plus
1. Abra el carrito desde el ícono superior derecho.
2. Ajuste cantidades y seleccione **Retiro en tienda** o **Despacho**.
3. Presione **Ir a pagar** (requiere haber iniciado sesión).
4. En la pantalla de integración de **Webpay Plus**, utilice la tarjeta de prueba:
   - **Aprobada:** VISA `4051 8856 0044 6623`, CVV `123`, fecha futura, RUT `11.111.111-1`, clave `123`.
   - **Rechazada:** Mastercard `5186 0595 5959 0568`.
5. Al finalizar, el sistema redirige a `#/pago/resultado` con el comprobante y registra la orden en **Mis pedidos** (`#/mis-pedidos`).

### 2.3 Cotizador de Eventos (`#/eventos`) y Contacto (`#/contacto`)
- En **Eventos**, elija paquete, número de invitados y logística para calcular el presupuesto estimado y transferirlo prellenado al formulario de **Contacto**.
- En **Contacto**, complete los campos (con validación en tiempo real y mensajes de error contextuales por campo) y presione **Enviar consulta**.

### 2.4 Historia y Video del Taller (`#/nosotros`)
- Conozca la historia del obrador, pilares artesanales y reproduzca el video embebido del proceso de pastelería francesa.

---

## 3. Guía para Vendedor (`SELLER`)

1. Inicie sesión en `#/login` con `vendedor@tienda.cl` / `vendedor123`.
2. Será redirigido automáticamente a `#/admin` (**Panel de vendedor**).
3. Puede consultar métricas de productos y ventas pagadas, inventario actual y tabla global de órdenes en modo solo lectura.

---

## 4. Guía para Administrador (`ADMIN`)

1. Inicie sesión en `#/login` con `admin@tienda.cl` / `admin123`.
2. En `#/admin` (**Panel de administración**) dispone de:
   - **Métricas BFF:** Total de usuarios, productos, ventas pagadas y mensajes sin leer.
   - **CRUD de Productos:** Formulario para **Crear** y **Editar** productos, más botón **Eliminar** en la tabla.
   - **Órdenes:** Listado consolidado de todos los pedidos y sus estados (`Pagado`, `Pendiente de pago`, `Rechazado`, `Anulado`).
   - **Mensajes de Contacto:** Bandeja para revisar solicitudes, **Marcar como leído** y **Eliminar** mensajes.
3. La sesión se mantiene activa al recargar la página (F5) y renueva automáticamente el JWT mediante `POST /api/v1/auth/refresh` antes de expirar.
