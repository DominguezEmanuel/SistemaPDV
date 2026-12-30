# SistemaPDV – Sistema de Punto de Venta y Gestión Comercial

SistemaPDV es una solución de software diseñada para centralizar y optimizar la gestión operativa de pequeños comercios. Permite administrar productos, inventario, ventas, caja y reportes desde una aplicación de escritorio, proporcionando herramientas para mejorar el control del negocio y simplificar las tareas cotidianas.

El sistema fue desarrollado para un comercio dedicado a la venta de productos de belleza, teniendo en cuenta sus necesidades comerciales y operativas, especialmente la gestión de productos con variantes, los precios mayoristas y la administración de inventario a través de distintos canales de venta.

El proyecto contempla tanto el desarrollo de la aplicación como la configuración de su entorno de ejecución y despliegue. Está organizado como un repositorio con dos aplicaciones (cliente y servidor), la documentación funcional y las migraciones de base de datos.

---

<a id="indice"></a>

## 📑 Índice

- [Descripción general](#descripcion-general)
- [Objetivos del proyecto](#objetivos)
- [Funcionalidades principales](#funcionalidades)
  - [1. Gestión de productos y catálogo](#f1)
  - [2. Gestión de inventario](#f2)
  - [3. Gestión de canales de venta](#f3)
  - [4. Punto de venta (POS)](#f4)
  - [5. Gestión de precios mayoristas](#f5)
  - [6. Gestión de caja](#f6)
  - [7. Gestión de pagos](#f7)
  - [8. Dashboard y reportes](#f8)
  - [9. Alertas de inventario](#f9)
  - [10. Gestión de usuarios y configuración](#f10)
  - [11. Impresión de tickets](#f11)
  - [12. Exportación de documentos](#f12)
  - [13. Seguridad y control de acceso](#f13)
- [Tecnologías utilizadas](#tecnologias)
- [Arquitectura general](#arquitectura)
- [Estructura del repositorio](#estructura)
- [Modelo de datos](#modelo-datos)
- [Reglas de negocio](#reglas-negocio)
- [API REST](#api)
- [Seguridad y control de acceso](#seguridad)
- [Requisitos previos](#requisitos)
- [Instalación y configuración](#configuracion)
- [Ejecución en desarrollo](#desarrollo)
- [Pruebas](#pruebas)
- [Despliegue](#despliegue)
- [Impresión de tickets](#impresion)
- [Documentación adicional](#documentacion)
- [Aspectos técnicos destacados](#aspectos-tecnicos)
- [Capturas de pantalla](#capturas)
- [Roadmap y pendientes](#roadmap)
- [Resultado del proyecto](#resultado)
- [Autor](#autor)

---

<a id="descripcion-general"></a>

## 🧭 Descripción general

SistemaPDV es una aplicación cliente-servidor:

- **Cliente de escritorio**: Angular 20 empaquetado con Electron, distribuido como instalador de Windows.
- **Backend**: API REST con Spring Boot 3.5.5, Spring Security y JWT.
- **Base de datos**: PostgreSQL, con el esquema versionado mediante Flyway.
- **Servicios externos**: Cloudinary para imágenes y SMTP para notificaciones por correo.

El backend centraliza las reglas de negocio, la validación de operaciones, la autenticación y la persistencia. El cliente consume la API y agrega capacidades propias del escritorio, como la impresión silenciosa de tickets.

---

<a id="objetivos"></a>

## 📌 Objetivos del proyecto

El desarrollo de SistemaPDV surge de la necesidad de contar con una herramienta que permita:

- Centralizar la información de productos, variantes y existencias.
- Agilizar el proceso de venta y reducir las tareas manuales.
- Mantener un control preciso del inventario.
- Gestionar diferentes canales de comercialización.
- Automatizar la aplicación de precios mayoristas según las condiciones comerciales del negocio.
- Controlar los ingresos y movimientos de caja.
- Obtener información estadística para facilitar la toma de decisiones.
- Detectar oportunamente productos con stock bajo o agotado.

---

<a id="funcionalidades"></a>

## 🚀 Funcionalidades principales

<a id="f1"></a>

### 1. Gestión de productos y catálogo

Permite administrar el catálogo de productos del comercio.

- Alta, modificación y consulta de productos.
- Organización mediante categorías.
- Gestión de productos con y sin variantes.
- Administración de códigos de barras y códigos internos por variante.
- Asociación de imágenes a los productos (almacenadas en Cloudinary).
- Configuración de precios minoristas y mayoristas.
- Configuración de la cantidad mínima mayorista por producto.
- Administración del estado de los productos y de sus variantes.
- Búsqueda por nombre, filtros por categoría/estado y listados paginados.
- Exportación del listado de productos a PDF.

<a id="f2"></a>

### 2. Gestión de inventario

Proporciona herramientas para controlar las existencias y registrar los movimientos de stock.

- Consulta de disponibilidad de productos y variantes.
- Existencias diferenciadas por canal de venta.
- Registro de entradas, salidas y ajustes de inventario.
- Seguimiento de los últimos movimientos de cada registro de stock.
- Configuración de niveles mínimos de existencias.
- Estados de stock: `DISPONIBLE`, `STOCK_BAJO` y `SIN_STOCK`.
- Identificación de productos con stock bajo o agotado.
- Registro automático de movimientos de tipo `VENTA` al confirmar una venta.

<a id="f3"></a>

### 3. Gestión de canales de venta

El sistema contempla diferentes canales de comercialización, permitiendo administrar el inventario disponible para cada uno de ellos.

- Administración de canales de venta.
- Asignación de productos y existencias a cada canal.
- Configuración del límite mayorista por producto y canal.
- Control de disponibilidad según el canal seleccionado.
- Separación del stock destinado a la tienda física y a las ventas realizadas mediante TikTok.

<a id="f4"></a>

### 4. Punto de venta (POS)

Módulo central del sistema, destinado a agilizar y simplificar las operaciones comerciales.

- Búsqueda de productos y variantes.
- Identificación de productos mediante lector de códigos de barras.
- Gestión de un carrito de compras.
- Modificación y eliminación de productos del carrito.
- Cálculo automático de subtotales y totales.
- Recalculado de precios en tiempo real al modificar el carrito.
- Aplicación de descuentos por parte de los usuarios.
- Actualización automática de los precios según las condiciones mayoristas.
- Validación de disponibilidad de stock antes de registrar una venta.
- Registro de ventas y sus respectivos detalles.
- Registro de **productos varios** (ver más abajo).
- Impresión opcional del comprobante al finalizar la venta.
- Exportación opcional del comprobante a PDF tras la venta (**EXPORTAR COMO
  PDF**), en formato ticket de 72 mm.

#### Productos varios

Permite vender artículos que no están cargados en el catálogo (por ejemplo, artículos ocasionales o de bajo valor) sin generar stock ni movimientos de inventario.

- Acción «Agregar producto vario» dentro de la pantalla de ventas.
- Datos: descripción opcional, precio unitario obligatorio y cantidad obligatoria.
- Si no se ingresa descripción, se usa «PRODUCTO VARIO».
- Cada producto vario se guarda como un detalle independiente de la venta.
- No descuenta stock, no genera movimientos de inventario y no genera alertas.
- No participa del conteo de cantidades mínimas mayoristas, pero su importe sí suma al umbral monetario.
- Se conserva en el historial, el ticket y los totales de los reportes.

<a id="f5"></a>

### 5. Gestión de precios mayoristas

Implementa reglas comerciales para determinar automáticamente cuándo corresponde aplicar precios mayoristas.

El cálculo contempla diferentes condiciones, entre ellas:

- Importe mínimo de compra.
- Cantidad de unidades adquiridas de un mismo producto.
- Cantidad de variantes diferentes seleccionadas, cuando corresponde.
- Disponibilidad de stock suficiente para mantener las condiciones mayoristas.

Los precios se recalculan cuando se modifica el contenido del carrito, permitiendo actualizar automáticamente el importe de la operación. El detalle exacto de las reglas se encuentra en [Reglas de negocio](#reglas-negocio).

<a id="f6"></a>

### 6. Gestión de caja

Permite llevar un control de las operaciones económicas realizadas durante cada jornada o turno.

- Apertura y cierre de caja.
- Registro del monto inicial.
- Cálculo del saldo esperado.
- Registro del monto final declarado.
- Consulta del estado de la caja y del historial de cajas.
- Integración de las ventas con los movimientos de caja.
- Registro automático del efectivo recibido y del vuelto entregado.
- Control de operaciones realizadas mediante efectivo y transferencia.

<a id="f7"></a>

### 7. Gestión de pagos

El sistema permite registrar diferentes modalidades de pago para una misma venta.

- Pagos en efectivo.
- Pagos mediante transferencia bancaria.
- Pagos combinados.
- Registro de los importes correspondientes a cada medio de pago.
- Cálculo de importes y vuelto cuando corresponde.
- Validación de que los pagos cubran el total de la venta.

<a id="f8"></a>

### 8. Dashboard y reportes

Ofrece información resumida sobre la actividad comercial del negocio.

- Total vendido durante el día.
- Cantidad de ventas realizadas.
- Promedio de ventas.
- Total de unidades comercializadas.
- Evolución de las ventas durante los últimos 7 días.
- Total acumulado, promedio diario e identificación del mejor día.
- Distribución de los pagos según su medio de pago.
- Ranking de productos más y menos vendidos por período.
- Reporte de ventas por día.
- Consulta de reportes y detalles de ventas.

> Los cálculos de dashboard y reportes usan la zona horaria `America/Argentina/Jujuy`.

<a id="f9"></a>

### 9. Alertas de inventario

Implementa un mecanismo de notificaciones para facilitar el seguimiento de las existencias.

- Detección de cambios en el estado del stock.
- Identificación de productos con stock bajo.
- Identificación de productos agotados.
- Envío de notificaciones por correo electrónico ante situaciones que requieren atención.
- Procesamiento asíncrono después del commit de la transacción, para no demorar la operación.
- Consulta de alertas y cantidad de alertas desde la API de reportes.

<a id="f10"></a>

### 10. Gestión de usuarios y configuración

- Alta de usuarios con nombre, apellido, nombre de usuario, contraseña y rol.
- Listado, búsqueda por ID o por nombre de usuario.
- Activación y desactivación de usuarios.
- Contraseñas almacenadas con BCrypt.
- Pantalla de **Configuración** que agrupa la administración de usuarios, canales de venta y la configuración de impresión.
- Pantalla de **Perfil** del usuario autenticado.

> El control efectivo de permisos por rol se encuentra pendiente; ver [Roadmap y pendientes](#roadmap).

<a id="f11"></a>

### 11. Impresión de tickets

- Impresión opcional del comprobante después de registrar la venta.
- Impresión silenciosa desde Electron, sin abrir el diálogo de impresión.
- Selección de impresora desde la pantalla de Configuración.
- Soporte para impresoras térmicas de 80 mm (probado con XPrinter XP-V320N).
- Configuración persistida en el equipo del usuario.
- Cola de impresión para evitar superposición de tickets.

La guía completa está en [`docs/impresion-ticket.md`](docs/impresion-ticket.md).

<a id="f12"></a>

### 12. Exportación de documentos

- Exportación del listado de productos a PDF mediante OpenPDF.
- Filtros opcionales por nombre, categoría y estado.
- Generación del PDF en el backend y descarga desde el cliente.
- Exportación del ticket de venta a PDF desde la aplicación de escritorio
  (**EXPORTAR COMO PDF**), en formato ticket de 72 mm. Se genera localmente en
  Electron y se guarda en `Descargas\SistemaPDV`. Ver
  [`docs/exportar-como-pdf.md`](docs/exportar-como-pdf.md).

<a id="f13"></a>

### 13. Seguridad y control de acceso

El sistema incorpora mecanismos de autenticación y autorización para proteger las operaciones.

- Inicio de sesión mediante credenciales.
- Autenticación basada en JWT (HS256).
- Contraseñas almacenadas con BCrypt.
- Sesiones stateless.
- Protección de endpoints mediante Spring Security.
- Roles de usuario modelados: `ADMINISTRADOR` y `CAJERO`.

> El rol se almacena y se muestra en la interfaz, pero la autorización por rol todavía no se aplica en el backend ni en el frontend. El estado actual y el trabajo pendiente se detallan en [Seguridad](#seguridad) y [Roadmap](#roadmap).

---

<a id="tecnologias"></a>

## 🛠️ Tecnologías utilizadas

El proyecto utiliza tecnologías orientadas al desarrollo de aplicaciones web, servicios backend y aplicaciones de escritorio.

### Backend

| Área                    | Tecnología                          |
| ----------------------- | ----------------------------------- |
| Lenguaje                | Java 21                             |
| Framework               | Spring Boot 3.5.5                   |
| Seguridad               | Spring Security + JWT (jjwt 0.12.7) |
| Persistencia            | Spring Data JPA + Hibernate         |
| Base de datos           | PostgreSQL                          |
| Migraciones             | Flyway (core + soporte PostgreSQL)  |
| Validación              | Jakarta Bean Validation             |
| Plantillas de correo    | Thymeleaf                           |
| Generación de PDF       | OpenPDF 3.0.5                       |
| Imágenes                | Cloudinary 2.3.2                    |
| Utilidades              | Lombok                              |
| Gestión de dependencias | Maven Wrapper                       |
| Pruebas                 | JUnit 5, Mockito, H2                |

### Frontend y escritorio

| Área                     | Tecnología                           |
| ------------------------ | ------------------------------------ |
| Lenguaje                 | TypeScript 5.8                       |
| Framework                | Angular 20                           |
| Aplicación de escritorio | Electron 43.2.0                      |
| Empaquetado              | electron-builder 26 + NSIS           |
| UI                       | Bootstrap 5.3, Bootstrap Icons       |
| Gráficos                 | Chart.js 4.5                         |
| Notificaciones           | ngx-toastr, SweetAlert2, ngx-spinner |
| Pruebas                  | Karma + Jasmine                      |

### Integraciones

| Área                       | Tecnología          |
| -------------------------- | ------------------- |
| Comunicación               | API REST sobre HTTP |
| Almacenamiento de imágenes | Cloudinary          |
| Notificaciones             | SMTP (Spring Mail)  |

---

<a id="arquitectura"></a>

## 🏗️ Arquitectura general

SistemaPDV utiliza una arquitectura cliente-servidor.

La aplicación de escritorio, desarrollada con Angular y Electron, consume los servicios REST proporcionados por el backend desarrollado con Spring Boot.

El backend centraliza las reglas de negocio, la validación de operaciones, la autenticación y la comunicación con PostgreSQL.

La persistencia de información se realiza mediante Spring Data JPA e Hibernate, mientras que Flyway permite gestionar la evolución del esquema de la base de datos mediante migraciones.

### Componentes principales

```text
┌──────────────────────────────────────┐
│          Aplicación de escritorio    │
│                                      │
│             Angular + Electron       │
└──────────────────┬───────────────────┘
                   │
                   │ HTTP / REST + JWT
                   │
┌──────────────────▼───────────────────┐
│               Backend                │
│                                      │
│              Spring Boot             │
│                                      │
│  ┌────────────────────────────────┐  │
│  │       Controladores REST       │  │
│  ├────────────────────────────────┤  │
│  │       Capa de servicios        │  │
│  ├────────────────────────────────┤  │
│  │       Repositorios JPA         │  │
│  ├────────────────────────────────┤  │
│  │       Spring Security          │  │
│  └────────────────────────────────┘  │
└──────────────────┬───────────────────┘
                   │
                   │ JDBC / Hibernate
                   │
┌──────────────────▼───────────────────┐
│              PostgreSQL              │
│                                      │
│       Persistencia de datos          │
└──────────────────────────────────────┘
```

Adicionalmente, el sistema integra servicios externos para el almacenamiento de imágenes y el envío de notificaciones por correo electrónico.

### Arquitectura del cliente

El cliente Angular utiliza componentes standalone, servicios con `HttpClient`, un interceptor que agrega el token JWT y un layout público con navbar para las rutas autenticadas.

```text
src/app/
├── core/
│   ├── services/        # Auth, productos, ventas, caja, reportes, impresión...
│   └── interceptors/    # auth-interceptor (agrega Authorization)
├── guards/              # auth.guard
├── models/              # DTOs e interfaces del dominio
├── pages/               # dashboard, ventas, caja, productos, inventario...
└── shared/              # navbar y layout público
```

Electron agrega una capa de escritorio:

- `electron/main.js`: ventana principal, IPC de impresión y persistencia de configuración.
- `electron/preload.js`: expone `window.electronAPI` con `contextIsolation` activo.
- En desarrollo carga `http://localhost:4200`; en producción carga el build de Angular desde `dist/pdv-cliente/browser`.

---

<a id="estructura"></a>

## 📁 Estructura del repositorio

```text
SistemaPDV/
├── pdv-cliente/                 # Aplicación Angular + Electron
│   ├── src/
│   │   ├── app/                 # Componentes, servicios, guards y modelos
│   │   ├── environment/         # environment.ts / environment.prod.ts
│   │   └── assets/              # Imágenes, fuentes e iconos
│   ├── electron/                # main.js, preload.js y recursos
│   ├── public/                  # Iconos del instalador
│   └── package.json             # Scripts de Angular y electron-builder
├── pdv-servidor/
│   └── backend/                 # Backend Spring Boot
│       ├── src/main/java/com/sistemapdv/backend/
│       │   ├── config/          # Seguridad, CORS, Cloudinary, Async
│       │   ├── controller/      # Endpoints REST
│       │   ├── dto/             # Request / Response
│       │   ├── entity/          # Entidades JPA
│       │   ├── exception/       # Excepciones y manejo global
│       │   ├── mapper/          # Conversión entidad ↔ DTO
│       │   ├── repository/      # Repositorios y specifications
│       │   ├── security/        # JWT, filtro y UserDetails
│       │   ├── service/         # Reglas de negocio
│       │   └── utils/           # Enums, eventos y formateadores
│       ├── src/main/resources/
│       │   ├── application.properties
│       │   ├── application-dev.properties
│       │   ├── application-prod.properties
│       │   ├── db/migration/    # Migraciones Flyway V1–V5
│       │   └── templates/email/ # Plantilla de alerta de stock
│       └── src/test/java/       # Pruebas unitarias
├── docs/                        # Documentación funcional y técnica
│   ├── modelo_dominio.png
│   ├── rf_productos_varios.md
│   ├── impresion-ticket.md
│   └── exportar-como-pdf.md
├── migraciones-flyway/          # Copia legada V1–V4 (no se usa en runtime)
└── README.md
```

---

<a id="modelo-datos"></a>

## 🗃️ Modelo de datos

El modelo relacional se encuentra versionado con Flyway. El diagrama de dominio está disponible en [`docs/modelo_dominio.png`](docs/modelo_dominio.png).

### Tablas principales

| Tabla                | Propósito                                                                 |
| -------------------- | ------------------------------------------------------------------------- |
| `categorias`         | Clasificación del catálogo.                                               |
| `productos`          | Productos, precios minorista/mayorista y cantidad mínima mayorista.       |
| `variantes_producto` | Variantes de un producto, código de barras y código interno.              |
| `canales_venta`      | Canales de comercialización (por ejemplo, local físico y TikTok).         |
| `productos_canales`  | Configuración de un producto por canal y límite mayorista.                |
| `stock`              | Existencias por variante y canal, con stock mínimo y estado.              |
| `movimientos_stock`  | Historial de entradas, salidas, ajustes y ventas.                         |
| `ventas`             | Cabecera de la venta: caja, usuario, subtotal, descuento, total y estado. |
| `detalle_ventas`     | Líneas de la venta; admite productos de catálogo y productos varios.      |
| `pagos`              | Pagos de la venta por medio (efectivo o transferencia).                   |
| `cajas`              | Aperturas y cierres de caja, montos y saldos.                             |
| `movimientos_caja`   | Entradas y salidas de efectivo asociadas a la caja.                       |
| `usuarios`           | Credenciales, datos personales, estado y rol.                             |

### Enumeraciones del dominio

| Enum                  | Valores                                          |
| --------------------- | ------------------------------------------------ |
| `RolUsuario`          | `ADMINISTRADOR`, `CAJERO`                        |
| `EstadoVenta`         | `COMPLETADA`, `CANCELADA`, `PENDIENTE`           |
| `EstadoStock`         | `DISPONIBLE`, `STOCK_BAJO`, `SIN_STOCK`          |
| `EstadoCaja`          | `ABIERTA`, `CERRADA`                             |
| `MedioPago`           | `EFECTIVO`, `TRANSFERENCIA`                      |
| `TipoMovimientoCaja`  | `ENTRADA`, `SALIDA`                              |
| `TipoMovimientoStock` | `ENTRADA`, `SALIDA`, `AJUSTE`, `VENTA`           |
| `TipoDetalle`         | `PRODUCTO`, `PRODUCTO_VARIO`                     |
| `PeriodoReporte`      | `HOY`, `SIETE_DIAS`, `DOS_SEMANAS`, `ULTIMO_MES` |

### Migraciones

| Versión                         | Contenido                                                                                        |
| ------------------------------- | ------------------------------------------------------------------------------------------------ |
| `V1__create_schema_initial.sql` | Esquema inicial: categorías, canales, usuarios, productos, variantes, productos-canales y stock. |
| `V2__create_schema_final.sql`   | Esquema de ventas: cajas, ventas, detalles, pagos y movimientos.                                 |
| `V3__create_indexes.sql`        | Índices y extensión `pg_trgm` para búsquedas parciales.                                          |
| `V4__insert_data_initial.sql`   | Datos maestros: categorías y canales de venta.                                                   |
| `V5__insert_prods_varios.sql`   | Soporte de productos varios en `detalle_ventas`.                                                 |

> `V4` no crea usuarios. El primer usuario debe darse de alta mediante la API de usuarios (ver [API REST](#api)).

---

<a id="reglas-negocio"></a>

## 📐 Reglas de negocio

### Precios mayoristas

Se aplican cuando se cumplen todas las condiciones correspondientes:

1. El total de la venta (incluyendo productos varios) alcanza el **monto mínimo de `$15.000`**.
2. Para cada producto, la cantidad total comprada alcanza su `cantidad_minima_mayorista`.
3. Si el producto **tiene variantes**, se seleccionan al menos **3 variantes diferentes** del mismo producto.
4. El stock resultante del producto en el canal, después de la venta, sigue siendo mayor o igual al `limite_mayorista` configurado para ese producto y canal.

Cuando se cumplen, se aplica el `precio_mayorista` a todos los detalles del producto y se recalculan los subtotales. El cálculo se expone mediante `POST /api/ventas/calcular-precios`, por lo que el carrito se actualiza al modificarse.

### Productos varios

- La descripción es opcional (máximo 150 caracteres); si está vacía se usa «PRODUCTO VARIO».
- El precio unitario es obligatorio, mayor que cero, con hasta 8 dígitos enteros y 2 decimales.
- La cantidad es obligatoria y debe ser un entero mayor o igual a 1.
- El subtotal se calcula en el backend como precio unitario × cantidad.
- No descuentan stock, no generan movimientos de inventario y no generan alertas.
- No participan del conteo de cantidades mínimas mayoristas, pero su importe sí suma al umbral de `$15.000`.
- Se registran como líneas independientes, incluso con la misma descripción.

### Descuentos

- El descuento no puede ser negativo.
- El descuento no puede superar el subtotal de la venta.
- El total se calcula como `subtotal − descuento`.
- Actualmente no existe un tope de descuento diferenciado por rol.

### Caja

- Solo puede existir una caja abierta a la vez.
- No se puede registrar una venta si la caja está cerrada.
- El saldo esperado se calcula como `monto inicial + entradas − salidas`.
- Al cobrar en efectivo se registra una entrada por el monto recibido y, si corresponde, una salida por el vuelto.

### Stock

- El estado se determina a partir de la cantidad disponible y el stock mínimo.
- Al pasar a `STOCK_BAJO` o `SIN_STOCK` se publica un evento y, después del commit, se envía un correo al administrador configurado.
- Los movimientos de stock conservan el tipo (`ENTRADA`, `SALIDA`, `AJUSTE`, `VENTA`) y el usuario que los realizó.

---

<a id="api"></a>

## 🔌 API REST

La API se expone bajo el prefijo `/api`. Por defecto el backend escucha en `http://localhost:8080`.

### Autenticación

| Método | Endpoint          | Descripción                                                    |
| ------ | ----------------- | -------------------------------------------------------------- |
| `POST` | `/api/auth/login` | Inicia sesión y devuelve el token JWT y los datos del usuario. |

El login recibe `username` y `password`. La respuesta incluye `token`, `tokenType` (`Bearer`) y el usuario.

Para el resto de los endpoints se debe enviar:

```http
Authorization: Bearer <token>
```

> Excepción actual: `/api/usuarios/**` está configurado como público. Ver [Roadmap](#roadmap).

### Productos

| Método  | Endpoint                                     | Descripción                                               |
| ------- | -------------------------------------------- | --------------------------------------------------------- |
| `GET`   | `/api/productos/`                            | Listado paginado.                                         |
| `GET`   | `/api/productos/{idProducto}`                | Producto por ID.                                          |
| `GET`   | `/api/productos/buscar?nombre=`              | Búsqueda por nombre.                                      |
| `GET`   | `/api/productos/filtrar`                     | Filtros por nombre, categoría, estado y paginación.       |
| `GET`   | `/api/productos/filtrar/nombre?nombre=`      | Filtro paginado por nombre.                               |
| `GET`   | `/api/productos/{idProducto}/variantes`      | Variantes del producto.                                   |
| `GET`   | `/api/productos/{idProducto}/stock`          | Stock del producto por canal.                             |
| `GET`   | `/api/productos/{idProducto}/canales`        | Configuración del producto por canal.                     |
| `POST`  | `/api/productos/`                            | Alta de producto (`multipart/form-data`, incluye imagen). |
| `PUT`   | `/api/productos/{idProducto}`                | Modificación (`multipart/form-data`).                     |
| `PATCH` | `/api/productos/estado/{idProducto}?activo=` | Activa o desactiva el producto.                           |
| `GET`   | `/api/productos/exportar-pdf`                | Exporta el listado a PDF.                                 |

### Variantes

| Método  | Endpoint                                     | Descripción                     |
| ------- | -------------------------------------------- | ------------------------------- |
| `GET`   | `/api/variantes/`                            | Listado de variantes.           |
| `GET`   | `/api/variantes/{idVariante}`                | Variante por ID.                |
| `GET`   | `/api/variantes/codigo-barras?codigoBarras=` | Búsqueda por código de barras.  |
| `POST`  | `/api/variantes/`                            | Alta de variante.               |
| `PUT`   | `/api/variantes/{idVariante}`                | Modificación.                   |
| `PATCH` | `/api/variantes/{idVariante}?activo=`        | Activa o desactiva la variante. |

### Stock y movimientos

| Método | Endpoint                                           | Descripción                                     |
| ------ | -------------------------------------------------- | ----------------------------------------------- |
| `GET`  | `/api/stock/`                                      | Listado paginado.                               |
| `GET`  | `/api/stock/{idStock}`                             | Registro de stock por ID.                       |
| `GET`  | `/api/stock/variante/{idVariante}`                 | Stock por variante.                             |
| `GET`  | `/api/stock/canal/{idCanal}`                       | Stock por canal.                                |
| `GET`  | `/api/stock/canal/{idCanal}/variante/{idVariante}` | Stock por canal y variante.                     |
| `GET`  | `/api/stock/filtrar`                               | Filtros por nombre, canal, estado y paginación. |
| `POST` | `/api/stock/`                                      | Alta de registro de stock.                      |
| `POST` | `/api/stock/{idStock}/movimientos`                 | Registra un movimiento de stock.                |
| `GET`  | `/api/movimientos-stock/{idStock}/listado`         | Últimos movimientos de un stock.                |
| `GET`  | `/api/movimientos-stock/{idMovimiento}`            | Movimiento por ID.                              |

### Ventas

| Método | Endpoint                                        | Descripción                                            |
| ------ | ----------------------------------------------- | ------------------------------------------------------ |
| `POST` | `/api/ventas/`                                  | Registra una venta.                                    |
| `POST` | `/api/ventas/calcular-precios`                  | Recalcula precios del carrito según reglas mayoristas. |
| `GET`  | `/api/ventas/{idVenta}`                         | Venta por ID con detalles y pagos.                     |
| `GET`  | `/api/ventas/variantes?busqueda=&idCanalVenta=` | Sugerencias de variantes para el POS.                  |

### Caja

| Método | Endpoint               | Descripción                      |
| ------ | ---------------------- | -------------------------------- |
| `POST` | `/api/cajas/abrir`     | Abre una caja con monto inicial. |
| `PUT`  | `/api/cajas/cerrar`    | Cierra la caja con monto final.  |
| `GET`  | `/api/cajas/abierta`   | Caja abierta actual (si existe). |
| `GET`  | `/api/cajas/{idCaja}`  | Caja por ID.                     |
| `GET`  | `/api/cajas/historial` | Historial de cajas.              |

### Canales y configuración por canal

| Método   | Endpoint                                                            | Descripción                         |
| -------- | ------------------------------------------------------------------- | ----------------------------------- |
| `GET`    | `/api/canales-venta/`                                               | Listado de canales.                 |
| `GET`    | `/api/canales-venta/{idCanal}`                                      | Canal por ID.                       |
| `POST`   | `/api/canales-venta/`                                               | Alta de canal.                      |
| `PUT`    | `/api/canales-venta/{idCanal}`                                      | Modificación de canal.              |
| `GET`    | `/api/productos-canales/`                                           | Configuraciones producto–canal.     |
| `GET`    | `/api/productos-canales/{id}`                                       | Configuración por ID.               |
| `GET`    | `/api/productos-canales/producto/{idProducto}/canal/{idCanalVenta}` | Configuración por producto y canal. |
| `POST`   | `/api/productos-canales/`                                           | Alta de configuración.              |
| `PATCH`  | `/api/productos-canales/{id}?nuevoLimite=`                          | Actualiza el límite mayorista.      |
| `DELETE` | `/api/productos-canales/{id}`                                       | Elimina la configuración.           |

### Categorías y usuarios

| Método  | Endpoint                                   | Descripción                    |
| ------- | ------------------------------------------ | ------------------------------ |
| `GET`   | `/api/categorias/`                         | Listado de categorías.         |
| `GET`   | `/api/categorias/{idCategoria}`            | Categoría por ID.              |
| `POST`  | `/api/categorias/`                         | Alta de categoría.             |
| `GET`   | `/api/usuarios/`                           | Listado de usuarios.           |
| `GET`   | `/api/usuarios/{idUsuario}`                | Usuario por ID.                |
| `GET`   | `/api/usuarios/buscar/{username}`          | Usuario por nombre de usuario. |
| `POST`  | `/api/usuarios/`                           | Alta de usuario.               |
| `PATCH` | `/api/usuarios/estado/{idUsuario}?activo=` | Activa o desactiva el usuario. |

### Dashboard y reportes

| Método | Endpoint                                    | Descripción                                                             |
| ------ | ------------------------------------------- | ----------------------------------------------------------------------- |
| `GET`  | `/api/dashboard/ventas-diarias`             | Ventas de los últimos 7 días, total, promedio y mejor día.              |
| `GET`  | `/api/reportes/ventas-dia?fecha=YYYY-MM-DD` | Reporte de ventas de un día.                                            |
| `GET`  | `/api/reportes/ranking-productos?periodo=`  | Ranking por período (`HOY`, `SIETE_DIAS`, `DOS_SEMANAS`, `ULTIMO_MES`). |
| `GET`  | `/api/reportes/alertas-stock`               | Productos con stock bajo o agotado.                                     |
| `GET`  | `/api/reportes/cantidad-alertas`            | Cantidad de alertas de stock.                                           |

### Formato de errores

El backend responde con un cuerpo uniforme:

```json
{
  "fecha": "08/12/2026",
  "status": 400,
  "error": "Bad Request",
  "mensaje": "Descripción del error",
  "errores": ["Mensaje de validación"],
  "path": "/api/ventas/"
}
```

| Código | Situación                                                                      |
| ------ | ------------------------------------------------------------------------------ |
| `400`  | Datos inválidos, stock insuficiente o venta inválida.                          |
| `401`  | Credenciales incorrectas o token ausente/inválido.                             |
| `404`  | Recurso no encontrado.                                                         |
| `409`  | Recurso duplicado o regla de negocio (por ejemplo, caja ya abierta o cerrada). |
| `413`  | Archivo o imagen que supera el tamaño máximo.                                  |
| `500`  | Error interno (por ejemplo, fallo al enviar el correo).                        |

---

<a id="seguridad"></a>

## 🔐 Seguridad y control de acceso

### Flujo de autenticación

1. El usuario envía `username` y `password` a `POST /api/auth/login`.
2. Spring Security valida las credenciales con `DaoAuthenticationProvider` y BCrypt.
3. Se verifica que el usuario esté activo.
4. Se genera un JWT firmado con HS256 y expiración configurable (24 horas por defecto).
5. El cliente guarda el token y lo envía en cada request mediante el interceptor.
6. El backend valida el token en `JwtAuthenticationFilter` antes de atender el request.
7. Las sesiones son stateless: no se guarda estado en el servidor.

### Configuración actual

- Endpoint público: `/api/auth/login`.
- Endpoint actualmente público: `/api/usuarios/**`.
- El resto de los endpoints requiere un usuario autenticado.
- CORS habilitado únicamente para `http://localhost:4200` en desarrollo.
- El JWT no incluye el rol como claim.

### Estado de la autorización por rol

Los roles `ADMINISTRADOR` y `CAJERO` existen en el modelo y se muestran en la interfaz, pero **todavía no se aplican**:

- `Usuario.getAuthorities()` devuelve una colección vacía.
- No hay anotaciones `@PreAuthorize` ni reglas `hasRole` en los controladores.
- El guard del frontend (`authGuard`) devuelve `true` siempre, por lo que no bloquea rutas.
- La API de usuarios está abierta.

El detalle del trabajo pendiente está en [Roadmap y pendientes](#roadmap).

---

<a id="requisitos"></a>

## ✅ Requisitos previos

| Componente        | Versión / nota                                                    |
| ----------------- | ----------------------------------------------------------------- |
| Java              | 21                                                                |
| Maven             | No es necesario instalarlo: se usa el wrapper `mvnw` / `mvnw.cmd` |
| Node.js           | 20.19+, 22.12+ o 24+ (LTS recomendado)                            |
| npm               | Incluido con Node.js                                              |
| PostgreSQL        | Instancia accesible con una base de datos creada                  |
| Sistema operativo | Windows para el despliegue del cliente y del servicio             |
| Impresora         | Opcional; térmica de 80 mm para tickets                           |

---

<a id="configuracion"></a>

## ⚙️ Instalación y configuración

El entorno de ejecución contempla los siguientes componentes:

- Java 21 para ejecutar el backend.
- PostgreSQL como sistema de gestión de bases de datos.
- Una base de datos configurada para la aplicación.
- Variables de entorno para los parámetros de conexión y servicios externos.
- Aplicación de escritorio generada mediante Electron.

### Variables de entorno del backend

La configuración de producción debe realizarse mediante variables de entorno, evitando almacenar credenciales y secretos directamente en el código fuente.

| Variable                | Uso                                                                    |
| ----------------------- | ---------------------------------------------------------------------- |
| `DB_URL_DEV`            | URL JDBC de la base de datos de desarrollo.                            |
| `DB_USERNAME_DEV`       | Usuario de la base de datos de desarrollo.                             |
| `DB_PASSWORD_DEV`       | Contraseña de la base de datos de desarrollo.                          |
| `DB_URL_PROD`           | URL JDBC de la base de datos de producción.                            |
| `DB_USERNAME_PROD`      | Usuario de la base de datos de producción.                             |
| `DB_PASSWORD_PROD`      | Contraseña de la base de datos de producción.                          |
| `JWT_SECRET`            | Clave secreta para firmar y validar JWT (mínimo 32 bytes recomendado). |
| `JWT_EXPIRATION`        | Expiración del token en milisegundos (por defecto `86400000`, 24 h).   |
| `CLOUDINARY_CLOUD_NAME` | Nombre del cloud de Cloudinary.                                        |
| `CLOUDINARY_API_KEY`    | API key de Cloudinary.                                                 |
| `CLOUDINARY_API_SECRET` | API secret de Cloudinary.                                              |
| `EMAIL_HOST`            | Host SMTP.                                                             |
| `EMAIL_PORT`            | Puerto SMTP.                                                           |
| `EMAIL_USER`            | Usuario/remitente SMTP.                                                |
| `EMAIL_PASSWORD`        | Contraseña o token SMTP.                                               |
| `EMAIL_ADMIN`           | Destinatario de las alertas de stock.                                  |

### Perfiles de Spring

El backend define dos perfiles:

- `dev`: muestra SQL en consola y usa las variables `*_DEV`.
- `prod`: usa las variables `*_PROD`.

Se activan con `SPRING_PROFILES_ACTIVE=prod` o con `--spring.profiles.active=prod`.

### Base de datos y Flyway

- Flyway se ejecuta automáticamente al iniciar el backend (`spring.flyway.enabled=true`).
- Las migraciones se leen desde `classpath:db/migration`.
- JPA está configurado con `ddl-auto=validate`: el esquema debe coincidir con las entidades y lo administra Flyway.
- Los datos maestros iniciales incluyen categorías y canales de venta; no incluyen usuarios.

### Configuración del cliente

El cliente toma la URL de la API desde:

- `pdv-cliente/src/environment/environment.ts` (desarrollo).
- `pdv-cliente/src/environment/environment.prod.ts` (producción).

Ambos apuntan por defecto a `http://localhost:8080/api`, lo que supone que el backend se ejecuta en el mismo equipo que el cliente.

### CORS

`CorsConfig` permite únicamente el origen `http://localhost:4200`. Si el cliente se sirve desde otro origen (por ejemplo, un servidor web o un esquema distinto en Electron), debe actualizarse esa lista antes de desplegar.

### Límites de imágenes

| Parámetro                 | Valor   |
| ------------------------- | ------- |
| Tamaño máximo por archivo | 10 MB   |
| Tamaño máximo por request | 12 MB   |
| Dimensión máxima          | 6000 px |
| Píxeles máximos           | 40 MP   |

---

<a id="desarrollo"></a>

## 🧪 Ejecución en desarrollo

### 1. Backend

Desde `pdv-servidor/backend`:

```bash
# Linux / macOS
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Windows
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev
```

Antes de ejecutar, definir las variables `DB_URL_DEV`, `DB_USERNAME_DEV`, `DB_PASSWORD_DEV`, `JWT_SECRET`, `CLOUDINARY_*` y `EMAIL_*`.

El backend queda disponible en `http://localhost:8080`.

### 2. Cliente web

Desde `pdv-cliente`:

```bash
npm install
npm start
```

Angular queda disponible en `http://localhost:4200`.

### 3. Cliente de escritorio (Electron)

Con el backend y Angular en ejecución:

```bash
npm run electron-dev
```

Este comando levanta Angular, espera a que `http://localhost:4200` responda y abre la ventana de Electron.

### 4. Primer usuario

Como `V4` no crea usuarios, el primer usuario debe registrarse con:

```http
POST /api/usuarios/
Content-Type: application/json

{
  "nombre": "Nombre",
  "apellido": "Apellido",
  "username": "admin",
  "password": "contraseña-segura",
  "rol": "ADMINISTRADOR"
}
```

Luego se inicia sesión en `POST /api/auth/login`.

---

<a id="pruebas"></a>

## 🧪 Pruebas

### Backend

Las pruebas se ejecutan con Maven:

```bash
./mvnw test
```

Clases incluidas:

| Clase                                  | Cobertura                                          |
| -------------------------------------- | -------------------------------------------------- |
| `PrecioVentaServiceTest`               | Reglas de precios mayoristas y cálculo de totales. |
| `BusquedaProductosTests`               | Búsqueda de productos y variantes.                 |
| `ProductosVariosTests`                 | Procesamiento de productos varios.                 |
| `DetalleVentaMapperTest`               | Conversión de detalles de venta.                   |
| `DetalleVentaRequestDTOValidationTest` | Validaciones del DTO de detalle.                   |
| `BackendApplicationTests`              | Carga del contexto de Spring.                      |

Las pruebas usan JUnit 5, Mockito y H2 como base de datos en memoria cuando corresponde.

### Frontend

```bash
npm test
```

El proyecto incluye la configuración de Karma + Jasmine para pruebas unitarias del cliente.

---

<a id="despliegue"></a>

## 🚀 Despliegue

### Backend

1. Generar el artefacto:

   ```bash
   ./mvnw clean package
   ```

2. El JAR se genera en `pdv-servidor/backend/target/backend-0.0.1-SNAPSHOT.jar`.

3. Ejecutarlo con el perfil de producción y las variables de entorno correspondientes:

   ```bash
   java -jar backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
   ```

4. En el equipo de producción se ejecuta como **servicio de Windows**, con inicio y recuperación automática según la configuración del servicio.

### Cliente de escritorio

1. Compilar Angular y generar el instalador:

   ```bash
   npm run build-electron
   ```

2. El instalador NSIS se genera en `pdv-cliente/release/`.

3. El instalador permite elegir el directorio de instalación (`oneClick: false`) y usa el icono `public/logo.ico`.

> **Nota:** Los archivos de configuración de producción y las credenciales deben proporcionarse de manera independiente. No deben incluirse en el repositorio.

---

<a id="impresion"></a>

## 🖨️ Impresión de tickets

La impresión es opcional y se dispara desde el modal posterior al registro de la venta.

- Electron imprime en modo silencioso (`silent: true`), una sola copia.
- La impresión en sí no genera un PDF ni un archivo en disco. Para obtener el
  ticket en PDF se usa la acción **Exportar como PDF**, documentada en
  [`docs/exportar-como-pdf.md`](docs/exportar-como-pdf.md).
- Si la impresora falla, la venta queda registrada y el modal permite reintentar.
- Las impresiones se encolan para evitar superposiciones.
- La configuración se guarda en `app.getPath("userData")/impresion.json`.

Canales IPC utilizados:

| Canal                   | Uso                                                      |
| ----------------------- | -------------------------------------------------------- |
| `ticket:imprimir`       | Envía el HTML del ticket a la impresora.                 |
| `ticket:exportar-pdf`   | Genera el PDF del ticket y lo guarda en Descargas.       |
| `ticket:impresoras`     | Lista las impresoras disponibles.                        |
| `ticket:config:leer`    | Lee la configuración de impresión.                       |
| `ticket:config:guardar` | Guarda la configuración de impresión.                    |

La guía paso a paso de la impresión, incluida la configuración de la XPrinter XP-V320N y la resolución de problemas, está en [`docs/impresion-ticket.md`](docs/impresion-ticket.md).

---

<a id="documentacion"></a>

## 📚 Documentación adicional

| Documento                                                    | Contenido                                                       |
| ------------------------------------------------------------ | --------------------------------------------------------------- |
| [`docs/modelo_dominio.png`](docs/modelo_dominio.png)         | Diagrama del modelo de dominio.                                 |
| [`docs/rf_productos_varios.md`](docs/rf_productos_varios.md) | Requerimiento funcional y análisis técnico de productos varios. |
| [`docs/impresion-ticket.md`](docs/impresion-ticket.md)       | Configuración y uso de la impresión de tickets.                 |
| [`docs/exportar-como-pdf.md`](docs/exportar-como-pdf.md)     | Requerimiento, diseño técnico y seguimiento de EXPORTAR COMO PDF. |

---

<a id="aspectos-tecnicos"></a>

## 🧠 Aspectos técnicos destacados

Durante el desarrollo se trabajó en diferentes desafíos relacionados con el diseño e implementación de software:

- Diseño de un modelo de datos relacional para representar productos, variantes, ventas, pagos, cajas y movimientos de inventario.
- Implementación de reglas de negocio para el cálculo dinámico de precios mayoristas.
- Gestión de transacciones para mantener la consistencia de las operaciones de venta.
- Validación de disponibilidad de inventario por canal de comercialización.
- Modelado de detalles de venta heterogéneos (productos de catálogo y productos varios) sin crear entidades artificiales.
- Cálculo de importes con `BigDecimal` y precisión monetaria.
- Implementación de autenticación mediante JWT y modelado de roles para su futura autorización.
- Integración entre una aplicación de escritorio y una API REST.
- Implementación de consultas para reportes y estadísticas comerciales.
- Procesamiento asíncrono de notificaciones de inventario mediante eventos posteriores al commit.
- Generación de documentos PDF en el backend.
- Impresión silenciosa de tickets desde Electron mediante IPC.
- Gestión de migraciones de base de datos mediante Flyway.
- Configuración del entorno de producción y despliegue del backend como servicio de Windows.

---

<a id="capturas"></a>

## 📸 Capturas de pantalla

A continuación se pueden incorporar imágenes de los principales módulos del sistema.

| Módulo          | Captura                      |
| --------------- | ---------------------------- |
| Dashboard       | `docs/images/dashboard.png`  |
| Inventario      | `docs/images/inventario.png` |
| Punto de venta  | `docs/images/ventas.png`     |
| Gestión de caja | `docs/images/caja.png`       |
| Reportes        | `docs/images/reportes.png`   |

---

<a id="roadmap"></a>

## 🗺️ Roadmap y pendientes

### Autorización por roles

Los roles `ADMINISTRADOR` y `CAJERO` están modelados y se muestran en la interfaz, pero la autorización todavía no se aplica. Trabajo pendiente:

- Otorgar autoridades reales en `Usuario.getAuthorities()`.
- Incorporar el rol como claim del JWT.
- Aplicar `@PreAuthorize` o reglas `hasRole` en los controladores.
- Proteger `/api/usuarios/**` (hoy público) y restringir el alta de usuarios a administradores.
- Implementar un guard de rutas por rol en Angular.
- Restringir operaciones administrativas (usuarios, canales, configuración) a `ADMINISTRADOR`.
- Definir y aplicar topes de descuento por rol.

### Otras mejoras previstas

- Documentar el procedimiento exacto de instalación del backend como servicio de Windows.
- Incorporar pruebas de integración de los endpoints principales.
- Agregar un pipeline de integración continua para pruebas y build.
- Revisar la carpeta `migraciones-flyway/` de la raíz para evitar duplicidad con las migraciones reales.

---

<a id="resultado"></a>

## 🎯 Resultado del proyecto

SistemaPDV fue concebido como una solución integral para un comercio real, buscando reducir tareas manuales, mejorar el control de inventario y facilitar la administración de las operaciones diarias.

Su desarrollo permitió abordar distintas etapas del ciclo de vida del software: análisis de requerimientos, diseño de arquitectura y base de datos, implementación de funcionalidades, integración de tecnologías, pruebas y despliegue.

El resultado es una aplicación de escritorio conectada a un backend propio y una base de datos relacional, preparada para acompañar las operaciones del negocio.

---

<a id="autor"></a>

## 👨‍💻 Autor

**Desarrollo de software:** Emanuel Dominguez

Proyecto de desarrollo independiente realizado a partir de los requerimientos y necesidades de un cliente real.

**Tecnologías principales:** Java · Spring Boot · Angular · PostgreSQL · Electron
