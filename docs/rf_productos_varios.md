# REQUERIMIENTO FUNCIONAL - PRODUCTOS VARIOS

> **Estado:** Borrador para revisión y edición\
> **Fecha:** 28/11/2026\
> **Objetivo:** Documentar el nuevo requerimiento comunicado por el
> cliente y analizar su impacto funcional y técnico sobre SistemaPDV.

---

## 1. Contexto y objetivo

El cliente solicita incorporar una alternativa para registrar durante
una venta artículos que no necesitan estar previamente cargados en el
catálogo de productos.

La finalidad es evitar el tiempo de registrar individualmente
determinados artículos de bajo valor, ocasionales o que no requieren
seguimiento de inventario, y permitir que el cajero los venda ingresando
sus datos directamente desde la pantalla de ventas.

La funcionalidad se denominará **PRODUCTOS VARIOS**.

La propuesta consiste en que un usuario seleccione una acción específica
para indicar que desea agregar un producto vario y complete una
descripción opcional, un precio unitario y una cantidad.

Los productos varios se incorporarán al carrito como detalles
independientes de la venta, pero no estarán asociados a productos del
catálogo ni modificarán el inventario.

## 2. Historia de usuario

**Como** usuario del sistema (administrador o cajero),\
**quiero** poder agregar productos varios a una venta ingresando una
descripción (opcional), un precio unitario y una cantidad,\
**para** vender artículos que no necesitan estar previamente cargados
en el catálogo de productos.

## 3. Alcance funcional

### 3.1. Acceso a la funcionalidad

En la pantalla de ventas se incorporará un botón o acción identificada
como **«Agregar producto vario»**.

El usuario deberá seleccionar esta acción antes de ingresar los datos
del artículo. De esta manera, el sistema distinguirá explícitamente un
detalle manual de un producto seleccionado del catálogo.

La funcionalidad estará disponible para todos los usuarios autenticados
que actualmente pueden operar la pantalla de ventas, sin restricciones
adicionales por rol.

### 3.2. Datos solicitados

Al seleccionar **«Agregar producto vario»**, el sistema permitirá ingresar:

| Campo           | Obligatorio |                      Descripción                       |
| :-------------- | :---------: | :----------------------------------------------------: |
| Descripción     |     No      |            Nombre o referencia del artículo            |
| Precio unitario |     Sí      |          Importe correspondiente a una unidad          |
| Cantidad        |     Sí      |        Número de unidades que se desean vender         |
| Subtotal        | Automático  | Resultado de precio unitario multiplicado por cantidad |

Reglas de validación propuestas:

- La descripción es **opcional**.
- Si no se ingresa una descripción, el sistema mostrará **«PRODUCTO
  VARIO»** como nombre y descripción vacía.
- El precio unitario debe ser mayor que cero.
- La cantidad debe ser un número entero positivo.
- El subtotal debe calcularse a partir del precio unitario y la
  cantidad.
- El backend debe validar los datos y calcular el subtotal; no debe
  confiar exclusivamente en el cálculo realizado por Angular.

> **Pendiente de definición:** determinar si se admiten precios con
> decimales y qué precisión monetaria utiliza el sistema. La validación
> debe respetar la convención ya utilizada por SistemaPDV.

### 3.3. Incorporación al carrito

Una vez confirmados los datos, el producto vario se agregará al carrito
actual.

No se implementará un carrito separado. Los productos registrados del
catálogo y los productos varios convivirán dentro de la misma venta.

Cada producto vario deberá conservarse como una línea independiente,
incluso cuando coincida su descripción, precio o cantidad con otro
detalle.

Ejemplo:

| Producto/Descripción | Precio unitario | Cantidad |   Subtotal   |
| :------------------- | :-------------: | :------: | :----------: |
| Esmalte Eloise       |     $2.000      |    2     |    $4.000    |
| Hebilla para cabello |     $1.500      |    3     |    $4.500    |
| PRODUCTO VARIO       |      $800       |    2     |    $1.600    |
| **TOTAL**            |                 |          | **\$10.100** |

El usuario deberá poder revisar los detalles antes de confirmar la
venta. Se recomienda permitir modificar o eliminar un producto vario del
carrito, siguiendo el comportamiento que ya tenga la pantalla para los
productos registrados.

### 3.4. Registro de la venta

Al confirmar la venta:

- Cada producto vario se guardará como un detalle independiente.
- Se conservarán su descripción, precio unitario, cantidad y subtotal.
- No será necesario que exista un producto asociado en el catálogo.
- El importe de los productos varios se incluirá en el total de la
  venta.
- Se mantendrán los mecanismos actuales de caja, pagos y registro de
  ventas.

### 3.5. Inventario

Los productos varios no deben modificar el inventario.

Por lo tanto, su procesamiento no deberá:

- Consultar ni descontar stock de un producto del catálogo.
- Generar movimientos de stock.
- Modificar existencias de productos o variantes.
- Generar alertas de stock bajo o agotado.

La exclusión del inventario se debe aplicar únicamente a los detalles
identificados como productos varios. Los productos registrados deben
continuar siguiendo el circuito actual.

### 3.6. Precios mayoristas

Los productos varios no participan en el cálculo de las cantidades
mínimas requeridas para acceder al precio mayorista.

Tampoco reciben un precio mayorista propio: el precio unitario ingresado
por el usuario es el importe que se registra para ese detalle.

Su importe sí se suma al total de la venta.

**Decisión pendiente:** definir si el importe de los productos varios
participa en el umbral monetario de \$15.000 utilizado actualmente por
el sistema para habilitar el cálculo mayorista.

- **Alternativa A:** sí participa. Para el umbral se considera el
  total de la venta, incluidos los productos varios. Estos siguen
  excluidos del conteo de cantidades mínimas.
- **Alternativa B:** no participa. Para el umbral se considera
  únicamente el importe de los productos registrados del catálogo.

**Recomendación inicial:** alternativa A, porque el importe de los
productos varios forma parte del total de la venta y el requerimiento
solamente establece que no deben participar en las cantidades mínimas.
Esta recomendación queda sujeta a confirmación del cliente.

### 3.7. Descuentos

Los descuentos generales de la venta deberán continuar funcionando de
acuerdo con las reglas actuales del sistema.

Se debe verificar que la incorporación de productos varios no altere el
cálculo del descuento ni produzca diferencias entre el total mostrado en
el carrito y el total persistido por el backend.

La autorización para aplicar descuentos debe conservar las reglas
actuales (por ejemplo, las restricciones por rol que ya existan).

### 3.8. Historial, ticket y reportes

Los productos varios deberán poder consultarse en el historial de
ventas, conservando los datos con los que fueron vendidos.

El ticket deberá mostrar una descripción comprensible, cantidad, precio
unitario y subtotal, de acuerdo con el formato actual.

Los importes de productos varios deberán incluirse en los totales
generales de ventas y en los indicadores que se calculen a partir del
importe total de cada venta.

Los reportes que agrupen información por producto requieren una revisión
particular: no deben intentar buscar en la tabla `producto` un registro
para un detalle que no tiene producto asociado.

Como alternativa de presentación, estos detalles podrían agruparse bajo
una categoría o agrupación denominada «PRODUCTOS VARIOS», manteniendo la
descripción individual en el detalle de cada venta.

---

## 4. Reglas de negocio consolidadas

1.  La funcionalidad estará disponible para todos los usuarios
    autenticados que puedan registrar ventas.
2.  Para agregar un producto vario, el usuario deberá seleccionar
    previamente la acción «Agregar producto vario».
3.  Los productos varios no necesitan estar registrados en el catálogo.
4.  La descripción es opcional.
5.  Si la descripción está vacía, se mostrará «PRODUCTO VARIO».
6.  El precio unitario es obligatorio y debe ser mayor que cero.
7.  La cantidad es obligatoria y debe ser un entero positivo.
8.  El subtotal se calcula como precio unitario por cantidad.
9.  El backend valida los datos y calcula los importes que persiste.
10. Cada producto vario se registra como un detalle independiente.
11. Los productos varios no modifican el inventario ni generan
    movimientos de stock.
12. Los productos varios no participan en las cantidades mínimas para
    acceder al precio mayorista.
13. Los productos varios no reciben un precio mayorista.
14. Su importe se suma al total de la venta.
15. Los descuentos generales continúan aplicándose según las reglas
    actuales.
16. Los datos del producto vario deben conservarse en el historial y en
    los comprobantes.
17. Las ventas anteriores deben seguir siendo compatibles con los
    cambios.

---

## 5. Análisis de impacto técnico

La arquitectura actual de SistemaPDV utiliza Angular 20 para el
frontend, Spring Boot 3.5.5 para el backend y PostgreSQL como base de
datos.

La funcionalidad puede incorporarse reutilizando la estructura existente
de ventas y detalles de venta. No se recomienda crear una entidad de
producto independiente ni registrar los productos varios en el catálogo.

### 5.1. Base de datos: `detalle_venta`

**Impacto: requiere revisión y posiblemente una migración.**

La tabla `detalle_venta` debe poder representar dos clases de detalles:

- Un producto registrado en el catálogo.
- Un producto vario ingresado manualmente durante la venta.

Estructura conceptual propuesta:

---

Campo Producto registrado Producto vario

---

`id_detalle_venta` Obligatorio Obligatorio

`id_venta` Obligatorio Obligatorio

`id_producto` Obligatorio `NULL`

`id_variante` Según corresponda `NULL`

`descripcion` Nombre del producto al Descripción ingresada o
vender valor predeterminado

`precio_unitario` Precio aplicado Precio ingresado

`cantidad` Obligatorio Obligatorio

`subtotal` Obligatorio Obligatorio

`tipo_detalle` `PRODUCTO` `PRODUCTO_VARIOS`

---

Consideraciones:

1.  Permitir que `id_producto` acepte `NULL` para los productos varios.
2.  Permitir que `id_variante` sea `NULL` cuando corresponda.
3.  Conservar una descripción histórica dentro del detalle de venta.
4.  Conservar el precio unitario, cantidad y subtotal como datos
    históricos.
5.  Incorporar un discriminador, por ejemplo `tipo_detalle`, para
    identificar explícitamente el tipo de detalle.

Antes de agregar columnas, verificar si la tabla ya contiene un campo
que almacene la descripción o el nombre histórico del producto. No
duplicar información si ya existe un campo adecuado.

Se recomienda establecer restricciones de integridad en PostgreSQL para
impedir combinaciones inválidas. Por ejemplo:

- Un detalle de tipo `PRODUCTO` debe tener un producto asociado.
- Un detalle de tipo `PRODUCTO_VARIOS` no debe requerir producto ni
  variante.

La implementación concreta de estas restricciones debe contemplar las
relaciones y restricciones que ya existan en el esquema.

**No se recomienda:**

- Crear una tabla `producto_vario`.
- Crear una entidad `ProductoVario`.
- Insertar productos genéricos en la tabla `producto` para resolver
  esta necesidad.

Los productos varios representan conceptos particulares de una venta, no
artículos permanentes del catálogo.

### 5.2. Backend: entidad `DetalleVenta`

**Impacto: requiere modificaciones.**

Se recomienda reutilizar la entidad existente `DetalleVenta` y permitir
que represente ambos escenarios.

Estructura conceptual (adaptar a los nombres y relaciones reales del
proyecto):

```java
public class DetalleVenta {

    private Long idDetalleVenta;

    private Venta venta;

    private Producto producto; // Nullable para productos varios
    private VarianteProducto variante; // Nullable cuando corresponda

    private String descripcion;

    private BigDecimal precioUnitario;

    private Integer cantidad;

    private BigDecimal subtotal;

    private TipoDetalle tipoDetalle;
}
```

Enumerado conceptual:

```java
public enum TipoDetalle {
    PRODUCTO,
    PRODUCTO_VARIOS
}
```

La nulabilidad de las relaciones debe reflejarse tanto en el mapeo JPA
como en las restricciones de la base de datos.

### 5.3. Servicio de ventas

**Impacto: requiere adaptar el procesamiento de detalles.**

No es necesario reemplazar el servicio actual de registro de ventas. Se
recomienda mantener el flujo existente y diferenciar el procesamiento
según el tipo de detalle.

Pseudocódigo conceptual:

```java
for (DetalleVentaRequestDTO detalle : detalles) {

    if (detalle.esProductoVario()) {
        procesarProductoVario(detalle);
    } else {
        procesarProductoRegistrado(detalle);
    }
}
```

**Para productos registrados:**

- Validar producto y variante.
- Consultar o determinar los precios según las reglas actuales.
- Verificar disponibilidad.
- Descontar stock.
- Registrar movimientos de inventario.
- Aplicar las reglas mayoristas existentes.

**Para productos varios:**

- Validar precio unitario.
- Validar cantidad.
- Resolver la descripción (usar «PRODUCTO VARIO» si está vacía).
- Calcular el subtotal en el backend.
- Guardar el detalle de venta.
- No realizar operaciones de inventario.
- Excluirlo del conteo de cantidades mínimas mayoristas.

Es importante que el procesamiento de productos varios no invoque
accidentalmente servicios o métodos que descuenten stock o generen
movimientos de inventario.

### 5.4. DTO y comunicación frontend/backend

**Impacto: requiere adaptar el DTO utilizado para registrar ventas.**

Ejemplo conceptual de un detalle de producto vario:

```json
{
  "tipoDetalle": "PRODUCTO_VARIOS",
  "descripcion": "Hebilla para cabello",
  "precioUnitario": 1500,
  "cantidad": 3
}
```

Los productos registrados deben continuar enviando los identificadores y
datos que actualmente requiere el backend.

Consideraciones:

- El tipo de detalle debe ser explícito.
- El backend debe validar que los campos sean coherentes con el tipo
  recibido.
- No se debe exigir `idProducto` ni `idVariante` para un producto
  vario.
- El backend debe calcular el subtotal.
- El backend debe evitar que un detalle declarado como producto vario
  provoque operaciones de inventario.
- No confiar en un subtotal enviado por el frontend.

### 5.5. Frontend: pantalla de ventas

**Impacto: requiere modificaciones.**

Se recomienda incorporar un botón independiente, próximo a los controles
actuales de búsqueda o selección de productos:

- «Buscar producto»: permite seleccionar productos registrados.
- «Agregar producto vario»: permite ingresar un artículo manualmente.

Al seleccionar «Agregar producto vario», se abrirá un formulario con:

- Descripción (opcional).
- Precio unitario (obligatorio).
- Cantidad (obligatoria).

Al confirmar, el concepto se agregará al carrito existente.

No se necesita implementar un carrito independiente. Los productos
registrados y los productos varios deben compartir el mismo flujo de
revisión y confirmación de venta.

Se recomienda permitir modificar o eliminar el producto vario antes de
confirmar la venta, manteniendo una experiencia coherente con los
controles actuales del carrito.

### 5.6. Otras funcionalidades afectadas

---

Funcionalidad Impacto esperado

---

Registro de ventas Adaptar el procesamiento de
detalles para admitir ambos tipos.

Inventario Sin modificaciones para productos
varios.

Movimientos de stock No generar movimientos por
productos varios.

Precios mayoristas Excluir productos varios del conteo
de cantidades mínimas; definir su
participación en el umbral
monetario.

Descuentos Verificar compatibilidad con la
lógica actual.

Caja No requiere cambios estructurales.

Pagos No requiere cambios estructurales.

Historial de ventas Adaptar la visualización de los
detalles.

Reportes Revisar consultas y agrupaciones
por producto.

Dashboard Incluir sus importes en los totales
generales.

Ticket Mostrar descripción, cantidad,
precio unitario y subtotal.

---

---

## 6. Riesgos y aspectos que requieren especial atención

### 6.1. Integridad de los detalles

El backend y la base de datos deben garantizar que cada detalle tenga
una estructura coherente.

- Si es `PRODUCTO`, debe tener un producto válido y cumplir las reglas
  actuales.
- Si es `PRODUCTO_VARIOS`, no debe requerir un producto ni una
  variante.

No se debe permitir que un detalle se registre con un tipo y una
combinación de identificadores contradictoria.

### 6.2. Compatibilidad con ventas anteriores

La migración debe preservar los detalles de venta existentes.

Se recomienda asignar `PRODUCTO` como tipo a los registros históricos
actuales, siempre que correspondan a productos del catálogo.

No se deben eliminar ni alterar los datos históricos de ventas.

Antes de aplicar la migración en producción, realizar un respaldo de la
base de datos y probarla sobre una copia.

### 6.3. Consultas y reportes

Revisar especialmente las consultas que:

- Realizan `JOIN` entre `detalle_venta` y `producto`.
- Agrupan importes o cantidades por producto.
- Esperan que todo detalle tenga un `id_producto`.
- Calculan unidades vendidas por producto o variante.

Los totales generales basados en el importe de cada venta deberían
continuar incluyendo los productos varios, pero esto debe verificarse en
cada consulta.

### 6.4. Cálculos monetarios

El subtotal debe calcularse en el backend usando `BigDecimal` y la
precisión monetaria definida por el proyecto.

También se deben verificar:

- Redondeos.
- Descuentos.
- Total de la venta.
- Diferencias entre el total del carrito y el total persistido.
- Coherencia entre el detalle de venta y los pagos registrados.

### 6.5. Seguridad y validaciones

Aunque la funcionalidad estará disponible para cajeros y
administradores, debe conservar los mecanismos de autenticación y
autorización actuales.

El backend debe validar los datos recibidos y no depender exclusivamente
de las validaciones del formulario Angular.

---

## 7. Plan de implementación sugerido

### Etapa 1 --- Base de datos y backend

- [ ] Revisar la estructura actual de `detalle_venta`.
- [ ] Verificar si ya existe un campo para conservar la descripción
      histórica.
- [ ] Definir el campo discriminador `tipo_detalle`.
- [ ] Preparar una migración compatible con los registros históricos.
- [ ] Adaptar la entidad `DetalleVenta`.
- [ ] Crear el enumerado `TipoDetalle`.
- [ ] Adaptar los DTO de registro y respuesta.
- [ ] Implementar el procesamiento de productos varios.
- [ ] Garantizar que no intervengan en inventario.
- [ ] Adaptar el cálculo mayorista.

### Etapa 2 --- Frontend

- [ ] Incorporar el botón «Agregar producto vario».
- [ ] Crear el formulario de ingreso.
- [ ] Validar descripción opcional, precio y cantidad.
- [ ] Integrar el detalle al carrito existente.
- [ ] Permitir modificar o eliminar el detalle antes de confirmar.
- [ ] Mostrar correctamente precio unitario, cantidad y subtotal.

### Etapa 3 --- Integración con el sistema

- [ ] Revisar cálculo de descuentos.
- [ ] Revisar historial de ventas.
- [ ] Adaptar ticket.
- [ ] Revisar reportes.
- [ ] Revisar dashboard.
- [ ] Verificar que los importes generales incluyan los productos
      varios.

### Etapa 4 --- Pruebas

- [ ] Registrar una venta compuesta exclusivamente por productos
      varios.
- [ ] Registrar una venta combinada de productos registrados y varios.
- [ ] Registrar varios productos varios con la misma descripción.
- [ ] Registrar un producto vario sin descripción.
- [ ] Intentar registrar precio cero o negativo.
- [ ] Intentar registrar cantidad cero, negativa o decimal.
- [ ] Verificar que no se generen movimientos de stock.
- [ ] Verificar que no se modifique el inventario.
- [ ] Verificar el cálculo del total.
- [ ] Verificar descuentos.
- [ ] Verificar una venta que cumple las condiciones mayoristas.
- [ ] Verificar una venta que no cumple las condiciones mayoristas.
- [ ] Verificar el historial y el ticket.
- [ ] Verificar reportes y dashboard.
- [ ] Verificar que las ventas anteriores sigan consultándose
      correctamente.

---

## 8. Decisiones tomadas y decisiones pendientes

### 8.1. Decisiones confirmadas por el cliente

---

Tema Decisión

---

Forma de ingreso El usuario selecciona una acción
para agregar un producto vario.

Datos Descripción opcional, precio
unitario y cantidad.

Inventario No se modifica el inventario.

Historial de venta Cada artículo se registra como un
detalle independiente.

Cantidades mayoristas Los productos varios no participan
en las cantidades mínimas.

Importe de venta El importe de los productos varios
se suma al total.

Usuarios habilitados Administrador y cajero.

---

### 8.2. Decisiones técnicas recomendadas

Tema Recomendación

---

Nueva tabla No crearla.
Nueva entidad No crear una entidad `ProductoVario`.
Entidad existente Reutilizar `DetalleVenta`.
Identificador de producto Permitir `NULL` para productos varios.
Tipo de detalle Incorporar `tipoDetalle`.
Stock No intervenir para productos varios.
Carrito Reutilizar el carrito actual.
Historial Conservar descripción e importes históricos.
Migración Mantener compatibilidad con ventas anteriores.

### 8.3. Decisiones pendientes de confirmar

- [ ] ¿Los productos varios participan en el umbral monetario de
      \$15.000 para habilitar el mayorista?
  - [ ] Sí: se considera el total de la venta, incluidos los
        productos varios.
  - [ ] No: se considera únicamente el importe de los productos
        registrados.
- [ ] ¿Se admiten precios con decimales? ¿Qué precisión monetaria debe
      utilizarse?
- [ ] ¿La descripción vacía debe persistirse como `PRODUCTO VARIO` o
      guardarse vacía y mostrar ese texto únicamente en pantalla?
- [ ] ¿Los productos varios pueden modificarse o eliminarse del
      carrito antes de confirmar la venta?
- [ ] ¿El ticket debe mostrar los productos varios con una etiqueta o
      formato particular?

---

## 9. Conclusión

La incorporación de PRODUCTOS VARIOS representa una mejora de impacto
moderado y localizado en SistemaPDV.

No requiere rediseñar el modelo de inventario, modificar
estructuralmente la caja ni incorporar una nueva entidad de negocio.

El principal cambio consiste en flexibilizar la representación de
`DetalleVenta` para admitir conceptos sin asociación a un producto del
catálogo y adaptar el procesamiento de ventas para distinguir entre
productos registrados y productos varios.

La implementación debe priorizar:

1.  La integridad de los datos.
2.  La compatibilidad con las ventas históricas.
3.  La exclusión de los productos varios del inventario.
4.  La correcta aplicación de las reglas mayoristas.
5.  La consistencia de los importes en carrito, backend, historial,
    ticket y reportes.

**Estado final del documento:** borrador editable. Las decisiones
pendientes deben resolverse antes de cerrar la especificación y comenzar
la implementación.
