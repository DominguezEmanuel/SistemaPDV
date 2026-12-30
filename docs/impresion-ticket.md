# Impresión de Tickets - XPrinter XP-V320N

Guía de configuración de la impresión del ticket de venta en la aplicación de
escritorio (Electron).

## 1. Requisitos

- XPrinter XP-V320N conectada por USB.
- Driver oficial de XPrinter instalado en Windows.
- Aplicación empaquetada con Electron (`npm run build-electron`).

## Configuración en Windows (una sola vez por PC)

1. Instalar el driver de la XP-V320N.
2. Abrir **Configuración → Bluetooth y dispositivos → Impresoras y escáneres**.
3. Entrar en **Preferencias de impresión** de la XP-V320N.
4. Configurar el papel en **80 mm** (o la opción de papel continuo/recibo que
   ofrezca el driver).
5. Verificar que la impresora esté encendida, con papel y conectada por USB.

> El ancho imprimible real de una impresora de 80 mm es de aproximadamente
> 72 mm. El ticket se genera con ese ancho para evitar que se corte el borde
> derecho.

## 2. Configuración en la aplicación

1. Abrir **Configuración → Impresión de tickets**.
2. Seleccionar la **XPrinter XP-V320N** en el desplegable.
3. Dejar activo **Ajustar la página al contenido**.
4. Presionar **Guardar configuración**.
5. Presionar **Imprimir prueba** y verificar el resultado en papel.

## 3. Funcionamiento

- La impresión es **opcional**: se dispara únicamente cuando el cajero presiona
  **Imprimir comprobante** en el modal que aparece después de registrar la
  venta. Si no lo presiona, no se imprime nada.
- Al presionar el botón, Electron envía el ticket a la impresora en modo
  silencioso (`silent: true`), sin abrir el diálogo de impresión.
- Se imprime **una sola copia**.
- La impresión no genera ningún PDF ni archivo de ticket en el disco: la
  ventana de impresión es temporal y se destruye al terminar.
- Para obtener el ticket como archivo PDF se debe usar la acción **Exportar
  como PDF** del mismo modal, documentada en
  [`exportar-como-pdf.md`](exportar-como-pdf.md).
- Si la impresora falla, la venta queda registrada y se muestra un aviso. El
  modal permanece abierto para reintentar la impresión.
- Las impresiones se encolan para que dos tickets seguidos no se superpongan.

## 4. Posibles casos (si el ticket no sale como se espera)

### No aparece la impresora en la lista

- Verificar que el driver esté instalado y la impresora encendida.
- Presionar el botón de actualizar, al lado del desplegable.
- Probar con **Impresora predeterminada de Windows**.

### El ticket se corta a la derecha

- Verificar que el papel configurado en Windows sea de 80 mm.
- Mantener activo **Ajustar la página al contenido**.

### Sale demasiado papel después del ticket

- Desactivar **Ajustar la página al contenido** para usar el tamaño de papel
  predeterminado del driver.
- En el driver, elegir el papel continuo/rollo más largo disponible.

### El ticket sale en una hoja A4 o Letter

- El driver no está aplicando el tamaño de 80 mm. Revisar las preferencias de
  impresión de Windows.
- Alternativamente, desactivar **Ajustar la página al contenido** y configurar
  el papel por defecto del driver.

### Error "La impresora no respondió a tiempo"

- Verificar que la impresora esté encendida, con papel y sin trabajos
  trabados en la cola de Windows.
- Revisar la cola de impresión de Windows y reintentar.
