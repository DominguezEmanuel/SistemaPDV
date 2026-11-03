# SistemaPDV – Sistema de Punto de Venta y Gestión Comercial

SistemaPDV es una solución de software diseñada para centralizar y optimizar la gestión operativa de pequeños comercios. Permite administrar productos, inventario, ventas, caja y reportes desde una aplicación de escritorio, proporcionando herramientas para mejorar el control del negocio y simplificar las tareas cotidianas.

El sistema fue desarrollado para un comercio dedicado a la venta de productos de belleza, teniendo en cuenta sus necesidades comerciales y operativas, especialmente la gestión de productos con variantes, los precios mayoristas y la administración de inventario a través de distintos canales de venta.

El proyecto contempla tanto el desarrollo de la aplicación como la configuración de su entorno de ejecución y despliegue.

---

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

## 🚀 Funcionalidades principales

### 1. Gestión de productos y catálogo

Permite administrar el catálogo de productos del comercio.

- Alta, modificación y consulta de productos.
- Organización mediante categorías.
- Gestión de productos con y sin variantes.
- Administración de códigos de barras.
- Asociación de imágenes a los productos.
- Configuración de precios minoristas y mayoristas.
- Administración del estado de los productos.

### 2. Gestión de inventario

Proporciona herramientas para controlar las existencias y registrar los movimientos de stock.

- Consulta de disponibilidad de productos y variantes.
- Registro de entradas, salidas y ajustes de inventario.
- Seguimiento de movimientos de stock.
- Configuración de niveles mínimos de existencias.
- Identificación de productos con stock bajo o agotado.
- Administración de existencias diferenciadas por canal de venta.

### 3. Gestión de canales de venta

El sistema contempla diferentes canales de comercialización, permitiendo administrar el inventario disponible para cada uno de ellos.

- Administración de canales de venta.
- Asignación de productos y existencias a cada canal.
- Control de disponibilidad según el canal seleccionado.
- Separación del stock destinado a la tienda física y a las ventas realizadas mediante TikTok.

### 4. Punto de venta (POS)

Módulo central del sistema, destinado a agilizar y simplificar las operaciones comerciales.

- Búsqueda de productos y variantes.
- Identificación de productos mediante lector de códigos de barras.
- Gestión de un carrito de compras.
- Modificación y eliminación de productos del carrito.
- Cálculo automático de subtotales y totales.
- Aplicación de descuentos por parte de usuarios.
- Actualización automática de los precios según las condiciones mayoristas.
- Validación de disponibilidad de stock antes de registrar una venta.
- Registro de ventas y sus respectivos detalles.

### 5. Gestión de precios mayoristas

Implementa reglas comerciales para determinar automáticamente cuándo corresponde aplicar precios mayoristas.

El cálculo contempla diferentes condiciones, entre ellas:

- Importe mínimo de compra.
- Cantidad de unidades adquiridas de un mismo producto.
- Cantidad de variantes diferentes seleccionadas, cuando corresponde.
- Disponibilidad de stock suficiente para mantener las condiciones mayoristas.

Los precios se recalculan cuando se modifica el contenido del carrito, permitiendo actualizar automáticamente el importe de la operación.

### 6. Gestión de caja

Permite llevar un control de las operaciones económicas realizadas durante cada jornada o turno.

- Apertura y cierre de caja.
- Registro del monto inicial.
- Cálculo del saldo esperado.
- Registro del monto final declarado.
- Consulta del estado de la caja.
- Integración de las ventas con los movimientos de caja.
- Control de operaciones realizadas mediante efectivo y transferencia.

### 7. Gestión de pagos

El sistema permite registrar diferentes modalidades de pago para una misma venta.

- Pagos en efectivo.
- Pagos mediante transferencia bancaria.
- Pagos combinados.
- Registro de los importes correspondientes a cada medio de pago.
- Cálculo de importes y vuelto cuando corresponde.

### 8. Dashboard y reportes

Ofrece información resumida sobre la actividad comercial del negocio.

- Total vendido durante el día.
- Cantidad de ventas realizadas.
- Promedio de ventas.
- Total de unidades comercializadas.
- Evolución de las ventas durante los últimos días.
- Identificación de los días con mayor volumen de ventas.
- Distribución de los pagos según su medio de pago.
- Consulta de reportes y detalles de ventas.

### 9. Alertas de inventario

Implementa un mecanismo de notificaciones para facilitar el seguimiento de las existencias.

- Detección de cambios en el estado del stock.
- Identificación de productos con stock bajo.
- Identificación de productos agotados.
- Envío de notificaciones por correo electrónico ante situaciones que requieren atención.

### 10. Seguridad y control de acceso

El sistema incorpora mecanismos de autenticación y autorización para proteger las operaciones.

- Inicio de sesión mediante credenciales.
- Autenticación basada en JWT.
- Control de acceso mediante roles.
- Diferenciación de permisos entre administradores y cajeros.
- Protección de endpoints mediante Spring Security.
- Restricción de operaciones administrativas según los permisos del usuario.

---

## 🛠️ Tecnologías utilizadas

El proyecto utiliza tecnologías orientadas al desarrollo de aplicaciones web, servicios backend y aplicaciones de escritorio.

| Área                            | Tecnología                  |
| ------------------------------- | --------------------------- |
| Lenguaje backend                | Java 21                     |
| Framework backend               | Spring Boot 3.5             |
| Seguridad                       | Spring Security + JWT       |
| Persistencia                    | Spring Data JPA + Hibernate |
| Base de datos                   | PostgreSQL                  |
| Migraciones                     | Flyway                      |
| Lenguaje frontend               | TypeScript                  |
| Framework frontend              | Angular 20                  |
| Aplicación de escritorio        | Electron                    |
| Almacenamiento de imágenes      | Cloudinary                  |
| Comunicación                    | API REST                    |
| Gestión de dependencias backend | Maven                       |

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

## ⚙️ Instalación y configuración

El entorno de ejecución contempla los siguientes componentes:

- Java 21 para ejecutar el backend.
- PostgreSQL como sistema de gestión de bases de datos.
- Una base de datos configurada para la aplicación.
- Variables de entorno para los parámetros de conexión y servicios externos.
- Aplicación de escritorio generada mediante Electron.

### Configuración del backend

La configuración de producción debe realizarse mediante variables de entorno, evitando almacenar credenciales y secretos directamente en el código fuente.

Entre los parámetros necesarios se encuentran:

- URL de conexión a PostgreSQL.
- Usuario y contraseña de la base de datos.
- Clave secreta para la generación y validación de JWT.
- Credenciales de Cloudinary.
- Configuración del servicio de correo electrónico.

Las migraciones de Flyway permiten crear y actualizar la estructura de la base de datos.

### Ejecución de la aplicación

El despliegue contempla la ejecución del backend como servicio de Windows, permitiendo su inicio y recuperación automática según la configuración del servicio.

La aplicación de escritorio se distribuye mediante un instalador de Electron para su instalación en el equipo del comercio.

> **Nota:** Los archivos de configuración de producción y las credenciales deben proporcionarse de manera independiente.

---

## 📚 Aspectos técnicos destacados

Durante el desarrollo se trabajó en diferentes desafíos relacionados con el diseño e implementación de software:

- Diseño de un modelo de datos relacional para representar productos, variantes, ventas, pagos, cajas y movimientos de inventario.
- Implementación de reglas de negocio para el cálculo dinámico de precios mayoristas.
- Gestión de transacciones para mantener la consistencia de las operaciones de venta.
- Validación de disponibilidad de inventario por canal de comercialización.
- Implementación de autenticación y autorización mediante JWT y roles.
- Integración entre una aplicación de escritorio y una API REST.
- Implementación de consultas para reportes y estadísticas comerciales.
- Procesamiento asíncrono de notificaciones de inventario.
- Gestión de migraciones de base de datos mediante Flyway.
- Configuración del entorno de producción y despliegue del backend como servicio de Windows.

## 📸 Capturas de pantalla

A continuación se pueden incorporar imágenes de los principales módulos del sistema.

| Módulo          | Captura                      |
| --------------- | ---------------------------- |
| Dashboard       | `docs/images/dashboard.png`  |
| Inventario      | `docs/images/inventario.png` |
| Punto de venta  | `docs/images/ventas.png`     |
| Gestión de caja | `docs/images/caja.png`       |
| Reportes        | `docs/images/reportes.png`   |

## 🎯 Resultado del proyecto

SistemaPDV fue concebido como una solución integral para un comercio real, buscando reducir tareas manuales, mejorar el control de inventario y facilitar la administración de las operaciones diarias.

Su desarrollo permitió abordar distintas etapas del ciclo de vida del software: análisis de requerimientos, diseño de arquitectura y base de datos, implementación de funcionalidades, integración de tecnologías, pruebas y despliegue.

El resultado es una aplicación de escritorio conectada a un backend propio y una base de datos relacional, preparada para acompañar las operaciones del negocio.

---

## 👨‍💻 Autor

**Desarrollo de software:** Emanuel Dominguez

Proyecto de desarrollo independiente realizado a partir de los requerimientos y necesidades de un cliente real.

**Tecnologías principales:** Java · Spring Boot · Angular · PostgreSQL · Electron

---
