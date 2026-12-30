# EXPORTAR COMO PDF - Ticket de venta

> **Fecha:** 30/12/2026\
> **Objetivo:** Documentar la funcionalidad **EXPORTAR COMO PDF**, que permite
> exportar el ticket de una venta en formato PDF para compartirlo con el
> cliente por WhatsApp u otros medios.

## 1. Contexto y objetivo

Actualmente, al registrar una venta se abre el modal **«¡Venta registrada!»**,
desde el cual el cajero puede imprimir el comprobante en una impresora térmica
de 80 mm mediante Electron.

Se requiere incorporar una alternativa que permita obtener ese mismo ticket
como un archivo PDF para enviarlo al cliente por WhatsApp u otros medios.

La funcionalidad se denominará **EXPORTAR COMO PDF** y consistirá en generar
localmente el PDF del ticket a partir de los datos de la venta ya registrada,
guardarlo en el equipo y mostrar la carpeta para que el cajero lo adjunte en
la conversación con el cliente o lo comparta por el medio que prefiera.

**Aclaración de alcance:** WhatsApp no permite que una aplicación externa
adjunte archivos automáticamente en una conversación. La funcionalidad
termina en el PDF guardado y visible en el Explorador de Windows; el envío lo
realiza el cajero de forma manual desde WhatsApp Web, la aplicación de
escritorio u otro medio.

## 2. Historia de usuario

**Como** usuario del sistema (administrador o cajero),

**quiero** exportar el ticket de una venta recién registrada como archivo PDF
y acceder fácilmente a él,

**para** compartirlo con el cliente por WhatsApp u otro medio.

## 3. Decisiones tomadas

| Tema              | Decisión                                                                                     |
| :---------------- | :------------------------------------------------------------------------------------------- |
| Nombre            | La funcionalidad se denomina **EXPORTAR COMO PDF** y el botón visible dice «Exportar como PDF». |
| Disponibilidad    | Solo en el modal posterior a registrar la venta. No se modifica el historial ni otras vistas. |
| Formato           | Ticket térmico de 72 mm, idéntico al impreso (mismo HTML de `TicketService`).                |
| Guardado          | Automático, sin diálogo, en `<Descargas>\SistemaPDV\Comprobante_V-000123.pdf`; se abre la carpeta con el archivo seleccionado. |
| Modal             | Permanece abierto tras exportar, mostrando una confirmación, para poder imprimir o cerrar después. |

## 4. Alcance funcional

### 4.1. Flujo del cajero

1. El cajero registra la venta y se abre el modal **«¡Venta registrada!»**.
2. Presiona el botón **«Exportar como PDF»**.
3. El botón muestra estado de carga y las acciones del modal se deshabilitan
   mientras se genera el archivo.
4. El sistema guarda el PDF en la carpeta de destino y abre el Explorador de
   Windows con el archivo seleccionado.
5. El modal permanece abierto con un aviso de confirmación que indica la ruta
   del archivo.
6. El cajero comparte el PDF (por ejemplo, adjuntándolo en WhatsApp) y luego
   cierra el modal.

### 4.2. Acceso

La acción estará disponible en el modal de venta registrada para todos los
usuarios autenticados que puedan registrar ventas, sin restricciones
adicionales por rol, al igual que la impresión de tickets.

### 4.3. Formato del PDF

- Mismo diseño y contenido que el ticket impreso: ancho de 72 mm, alto
  ajustado al contenido, una sola página vertical.
- Encabezado con el nombre del comercio, «Comprobante de venta», número de
  venta, fecha y propietario.
- Detalles de la venta, incluidos los productos varios, con cantidad, precio
  unitario y subtotal.
- Subtotal, descuento (si corresponde) y total.
- Medios de pago registrados.
- Mensaje de agradecimiento y leyenda «Documento no válido como factura».
- Se reutiliza el HTML que genera `TicketService.generarHtml(venta)`, por lo
  que el PDF y el ticket impreso no pueden divergir en contenido.

### 4.4. Archivo generado

- Ubicación: subcarpeta `SistemaPDV` dentro de la carpeta de Descargas del
  usuario de Windows. Se crea automáticamente si no existe.
- Nombre: `Comprobante_V-000123.pdf`, con el ID de venta formateado a 6
  dígitos, igual que en el ticket.
- No se muestra diálogo «Guardar como»: el guardado es automático.
- Si se exporta la misma venta nuevamente, se sobrescribe el archivo. Si el
  archivo está abierto o bloqueado por un visor de PDF, se guarda con sufijo
  `(2)` (y siguientes) y se informa la ruta real utilizada.
- El PDF no se borra automáticamente; el cajero administra la carpeta.

### 4.5. Indicadores de resultado

- **Éxito:** se abre el Explorador con el archivo seleccionado, se muestra un
  aviso emergente con la ruta y el modal conserva una línea de confirmación.
- **Error:** la venta permanece registrada, el modal continúa abierto y se
  muestra un mensaje claro; el botón se vuelve a habilitar para reintentar.
- **Cierre durante la exportación:** si el cajero cierra el modal mientras el
  PDF se genera, el archivo se guarda igual y la confirmación no se traslada a
  la venta siguiente.

## 5. Reglas de negocio consolidadas

1. La exportación está disponible únicamente en el modal posterior a registrar
   una venta.
2. Puede utilizarla cualquier usuario que pueda registrar ventas.
3. No requiere impresora configurada ni que la impresión funcione.
4. El PDF se genera localmente a partir de los datos de la venta; no se envía
   información a servicios externos ni al backend.
5. El contenido y el formato coinciden con el ticket impreso actual.
6. El archivo se guarda automáticamente en
   `<Descargas>\SistemaPDV\Comprobante_V-XXXXXX.pdf`.
7. Al finalizar se abre la carpeta con el archivo seleccionado.
8. El modal permanece abierto después de exportar.
9. Ante un error, la venta no se ve afectada y se puede reintentar.
10. La exportación no envía el archivo por ningún medio: compartirlo por
    WhatsApp u otro canal es una acción manual del cajero.

## 6. Análisis de impacto técnico

La funcionalidad se implementa íntegramente en la aplicación de escritorio
(Electron + Angular). **No requiere cambios en backend, base de datos, API
REST ni migraciones**, porque el `VentaResponse` devuelto al registrar la
venta ya contiene toda la información utilizada por el ticket.

### 6.1. Electron — `pdv-cliente/electron/main.js`

- Nuevo handler IPC `ticket:exportar-pdf` con payload `{ html, idVenta }`.
- Validaciones en el proceso principal:
  - `html`: cadena no vacía de hasta 1.000.000 de caracteres.
  - `idVenta`: entero positivo.
  - El nombre del archivo y la ruta se construyen en `main`; nunca se acepta
    una ruta proveniente del renderer.
- Ventana oculta `BrowserWindow` con las mismas opciones de seguridad que la
  impresión (`sandbox`, `contextIsolation`, `nodeIntegration: false`),
  cargando el HTML como data URL.
- Medición del alto real de `.ticket` mediante JavaScript inyectado (mismo
  método que `imprimirTicket`) y conversión a pulgadas (96 px = 1 in), con un
  margen mínimo de seguridad y un tope de 200 in.
- Generación del PDF con `webContents.printToPDF`:
  - `pageSize: { width: 72 / 25.4, height: altoPulgadas }` (72 mm de ancho en
    pulgadas);
  - márgenes en cero;
  - `printBackground: true`;
  - **Nota Electron 43:** `PrintToPDFOptions.pageSize` se expresa en pulgadas,
    a diferencia de `webContents.print`, que usa micrones. Enviar micrones a
    `printToPDF` provoca el error «Failed to generate PDF: Printing failed».
  - timeout de seguridad (aproximadamente 20 segundos);
  - destrucción de la ventana en `finally`.
- Guardado en `path.join(app.getPath("downloads"), "SistemaPDV")`, creando la
  carpeta si no existe. No se hardcodea la ruta de Descargas porque puede
  estar redirigida (por ejemplo, a OneDrive).
- Cola de exportación independiente, siguiendo el patrón de la cola de
  impresión, para evitar ventanas superpuestas.
- Al finalizar, `shell.showItemInFolder(ruta)` y devolución de
  `{ ruta, nombreArchivo }`.

### 6.2. Preload y modelos — `electron/preload.js`, `src/app/models/Impresion.ts`

- Exponer `exportarTicketPdf(payload)` en `window.electronAPI`.
- Nuevos tipos `ExportarTicketPdfPayload` y `ResultadoExportacionPdf`.
- Ampliar la interfaz `ElectronAPI`.

### 6.3. Angular — `PrintService` y `VentaInfo`

- `PrintService.exportarPdf(venta)`:
  - reutiliza `TicketService.generarHtml(venta)`;
  - invoca el API de Electron;
  - normaliza los errores del mismo modo que la impresión;
  - si Electron no está disponible (por ejemplo, desarrollo en navegador),
    lanza un error legible indicando que la exportación solo está disponible
    en la aplicación de escritorio.
- `VentaInfo`:
  - nuevo estado `exportandoPdf` y método `exportarPdf()`;
  - tercer botón en `venta-info.html` con icono de PDF y texto **«Exportar como
    PDF»**;
  - ambos botones de acción se bloquean mientras hay una operación en curso;
  - éxito: aviso emergente con la ruta guardada y línea de confirmación
    dentro del modal, sin cerrarlo;
  - error: aviso emergente de error, modal abierto y botón habilitado para
    reintentar;
  - estilos en `venta-info.css` coherentes con los botones existentes;
  - ajuste menor sugerido: renombrar «Continuar sin imprimir» a «Cerrar»,
    porque el modal ya no solo permite salir sin imprimir.

### 6.4. Resumen de archivos afectados

| Archivo                                                       | Cambio                                              |
| :------------------------------------------------------------ | :-------------------------------------------------- |
| `pdv-cliente/electron/main.js`                                | Handler IPC `ticket:exportar-pdf`, cola y guardado. |
| `pdv-cliente/electron/preload.js`                             | Exposición de `exportarTicketPdf`.                  |
| `pdv-cliente/src/app/models/Impresion.ts`                     | Tipos del payload y resultado de exportación.       |
| `pdv-cliente/src/app/core/services/print-service.ts`          | Método `exportarPdf(venta)`.                        |
| `pdv-cliente/src/app/pages/ventas/venta-info/venta-info.*`    | Botón, estados, avisos y estilos.                   |
| Backend, base de datos, API y migraciones                     | Sin cambios.                                        |

### 6.5. Contrato IPC

```ts
export interface ExportarTicketPdfPayload {
  html: string;
  idVenta: number;
}

export interface ResultadoExportacionPdf {
  ruta: string;
  nombreArchivo: string;
}
```

Canal: `ticket:exportar-pdf` → devuelve `ResultadoExportacionPdf`.

## 7. Riesgos y puntos de atención

- **Tickets muy largos:** verificar el límite práctico de alto de
  `printToPDF`. Si una venta extensa supera el máximo, definir paginación o
  un aviso; se probará con una venta de muchas líneas.
- **Archivo abierto en un visor:** se resuelve guardando con sufijo `(2)`.
- **Descargas redirigidas:** usar siempre `app.getPath("downloads")`.
- **Seguridad:** las descripciones ya se escapan en `TicketService`; además se
  valida el payload en `main` y se impide inyectar rutas desde el renderer.
- **Regresión de impresión:** el nuevo canal es independiente de la
  impresión; se verifica que imprimir siga funcionando igual antes y después
  de exportar.
- **Dependencia de Electron:** en desarrollo web la función no existe; debe
  quedar documentado y mostrarse un mensaje claro.

## 8. Plan de implementación sugerido

### Etapa A - Documentación y nomenclatura

- Renombrar la funcionalidad a **EXPORTAR COMO PDF** en la documentación y en
  los textos visibles.
- Renombrar este documento a `docs/exportar-como-pdf.md`.
- Incorporar el tablero de seguimiento de archivos afectados.
- Actualizar el `README` con la nueva funcionalidad y la referencia al
  documento.

### Etapa B - Electron

- Implementar el handler `ticket:exportar-pdf`.
- Agregar la cola de exportación, la construcción segura de ruta y nombre, el
  manejo de archivo bloqueado y `shell.showItemInFolder`.
- Exponer el método en `preload.js`.

### Etapa C - Modelos y servicios de Angular

- Actualizar los tipos de `Impresion.ts`.
- Implementar `PrintService.exportarPdf(venta)`.

### Etapa D - Interfaz

- Incorporar el botón «Exportar como PDF» en `VentaInfo`, con color rojo
  estilo logo PDF y coherente con el modal.
- Manejar estados de carga, éxito y error.
- Ajustar estilos y textos del modal.

### Etapa E - Pruebas y verificación

- Ejecutar las pruebas descritas en la sección 10.
- Compilar con `npm run build` y `npm run build-electron`.

## 9. Seguimiento de archivos afectados

Estados: ✅ Hecho · 🔄 En curso · ⬜ Pendiente · ⚠️ Bloqueado.

| #   | Archivo                                                        | Cambio                                                                 | Estado |
| :-: | :------------------------------------------------------------- | :--------------------------------------------------------------------- | :----: |
| A1  | `docs/exportar-como-pdf.md`                                    | Renombrar la funcionalidad a EXPORTAR COMO PDF y actualizar textos.    |   ✅   |
| A2  | `docs/exportar-como-pdf.md`                                    | Renombrar el documento desde `docs/exportar-ticket-pdf.md`.            |   ✅   |
| A3  | `README.md`                                                    | Referenciar la funcionalidad y el documento en documentación y features. |   ✅   |
| B1  | `pdv-cliente/electron/main.js`                                 | Handler IPC `ticket:exportar-pdf`, cola y guardado.                    |   ✅   |
| B2  | `pdv-cliente/electron/preload.js`                              | Exposición de `exportarTicketPdf`.                                     |   ✅   |
| C1  | `pdv-cliente/src/app/models/Impresion.ts`                      | Tipos del payload y resultado de exportación.                          |   ✅   |
| C2  | `pdv-cliente/src/app/core/services/print-service.ts`           | Método `exportarPdf(venta)`.                                           |   ✅   |
| D1  | `pdv-cliente/src/app/pages/ventas/venta-info/venta-info.ts`    | Estado, método, avisos y bloqueo de acciones.                          |   ✅   |
| D2  | `pdv-cliente/src/app/pages/ventas/venta-info/venta-info.html`  | Botón «Exportar como PDF» y textos del modal.                          |   ✅   |
| D3  | `pdv-cliente/src/app/pages/ventas/venta-info/venta-info.css`   | Estilos del botón y de la confirmación.                                |   ✅   |
| E1  | `pdv-cliente/src/app/core/services/print-service.spec.ts`      | Pruebas unitarias de la exportación.                                   |   ✅   |
| E2  | `pdv-cliente/src/app/pages/ventas/venta-info/venta-info.spec.ts` | Pruebas unitarias de la interfaz.                                    |   ✅   |
| E3  | Verificación manual en Electron                                | Checklist de pruebas de la sección 10.                                 |   🔄   |
| E4  | Compilación                                                    | `npm run build` y `npm run build-electron`.                            |   ✅   |

**Notas de verificación:**

- E1 y E2: `npx ng test --watch=false --browsers=ChromeHeadless` → 15 pruebas
  en verde, incluida la normalización de errores del handler de Electron y el
  cierre del modal durante la exportación.
- E3: se verificó en Electron 43.2.0 la generación real de PDF con el HTML
  de `TicketService` para ventas de 1, 10, 50 y 150 detalles (incluidos
  productos varios y descripciones largas): en todos los casos se obtuvo una
  sola página de 204,96 pt de ancho, alto ajustado al contenido, el último
  detalle dentro del ticket y sin recortes. También se corrigió el error
  «Failed to generate PDF: Printing failed» que producía enviar el tamaño en
  micrones. Queda pendiente la prueba manual del flujo completo con una venta
  real desde la interfaz.
- E4: `npm run build` y `npm run build-electron` finalizaron correctamente
  (con el aviso preexistente de `sweetalert2` no ESM).

### Archivos que se revisan pero no se modifican

- `pdv-cliente/src/app/core/services/ticket-service.ts`: se reutiliza
  `generarHtml` sin cambios.
- `pdv-cliente/src/app/pages/ventas/ventas.ts` y `ventas.html`: ya pasan la
  venta al modal.
- `pdv-cliente/package.json`: sin dependencias nuevas.
- `pdv-servidor/`, migraciones y API REST: sin cambios.
- `docs/impresion-ticket.md` y `docs/rf_productos_varios.md`: sin cambios.

## 10. Pruebas

### Unitarias (Karma/Jasmine)

- `VentaInfo`:
  - exportación exitosa deja el modal abierto, muestra la confirmación y
    reactiva los botones;
  - error muestra un aviso y permite reintentar;
  - botones deshabilitados durante la operación.
- `PrintService.exportarPdf`:
  - llama a `exportarTicketPdf` con el HTML generado y el `idVenta`;
  - sin Electron lanza un error legible.

### Manuales en Electron (`electron-dev` o aplicación empaquetada)

- Venta solo con productos de catálogo.
- Venta con productos varios.
- Venta con descuento y pago combinado.
- Verificar que el PDF tenga una sola página de 72 mm, sin cortes ni página
  en blanco, y que se lea correctamente en Edge/Chrome y en un visor de PDF.
- Acentos y «ñ» en nombres de productos y descripciones.
- Venta larga con muchas líneas.
- Exportar sin impresora configurada y con impresora desconectada.
- Exportar dos veces la misma venta (sobrescritura) y con el PDF abierto
  (sufijo `(2)`).
- Verificar que se abra el Explorador con el archivo seleccionado y que el
  modal siga abierto.
- Imprimir antes y después de exportar; confirmar que no hay cambios en
  backend ni en la consola de red.
- En navegador (`ng serve`): mensaje claro de funcionalidad no disponible.

### Compilación

```bash
npm run build
npm run build-electron
```

## 11. Criterios de aceptación

1. Tras registrar una venta, el modal ofrece «Exportar como PDF».
2. El PDF se genera localmente con el mismo contenido y formato del ticket de
   72 mm.
3. Se guarda automáticamente en
   `Descargas\SistemaPDV\Comprobante_V-XXXXXX.pdf` y se abre la carpeta con el
   archivo seleccionado.
4. El modal permanece abierto e informa la ruta; se puede imprimir o cerrar.
5. Un error de exportación no afecta la venta registrada y permite reintentar.
6. La impresión existente, el historial, el backend y la base de datos no se
   ven afectados.

## 12. Fuera de alcance

- Envío automático por WhatsApp Business API o adjuntar archivos
  automáticamente.
- Reexportar el PDF desde el historial o el detalle de ventas.
- Generar el PDF en el backend o almacenarlo en el servidor.
- Cambios al diseño del ticket, logo, QR o datos fiscales.

## 13. Conclusión

La funcionalidad **EXPORTAR COMO PDF** es una mejora acotada a la aplicación de
escritorio. Reutiliza el HTML del ticket existente y las capacidades de
renderizado de Electron, sin cambios en el backend ni en la base de datos.

La implementación debe priorizar:

1. La fidelidad del PDF respecto al ticket impreso.
2. La simplicidad del flujo para el cajero (guardado automático y carpeta
   abierta).
3. La claridad ante errores, sin afectar la venta ya registrada.
4. No introducir regresiones en la impresión silenciosa actual.
