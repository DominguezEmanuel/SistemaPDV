// [EXPORTAR COMO PDF] Se agrega `shell` para abrir la carpeta con el PDF.
const { app, BrowserWindow, ipcMain, shell } = require("electron");
const path = require("path");
const fs = require("fs");

const CONFIG_IMPRESION_POR_DEFECTO = {
  impresora: "",
  ajustarAlContenido: true,
};

function rutaConfigImpresion() {
  return path.join(app.getPath("userData"), "impresion.json");
}

function leerConfigImpresion() {
  try {
    const contenido = fs.readFileSync(rutaConfigImpresion(), "utf8");
    return { ...CONFIG_IMPRESION_POR_DEFECTO, ...JSON.parse(contenido) };
  } catch {
    return { ...CONFIG_IMPRESION_POR_DEFECTO };
  }
}

function guardarConfigImpresion(config) {
  const actual = leerConfigImpresion();

  const nueva = {
    impresora:
      typeof config?.impresora === "string"
        ? config.impresora
        : actual.impresora,
    ajustarAlContenido:
      typeof config?.ajustarAlContenido === "boolean"
        ? config.ajustarAlContenido
        : actual.ajustarAlContenido,
  };

  fs.writeFileSync(
    rutaConfigImpresion(),
    JSON.stringify(nueva, null, 2),
    "utf8",
  );

  return nueva;
}

let colaImpresion = Promise.resolve();

async function imprimirTicket(payload) {
  const tarea = async () => {
    const html = payload?.html;

    if (
      typeof html !== "string" ||
      html.length === 0 ||
      html.length > 1_000_000
    ) {
      throw new Error("El contenido del ticket no es válido.");
    }

    const config = leerConfigImpresion();

    const impresora =
      typeof payload?.deviceName === "string" && payload.deviceName
        ? payload.deviceName
        : config.impresora || undefined;

    const ajustarAlContenido =
      typeof payload?.ajustarAlContenido === "boolean"
        ? payload.ajustarAlContenido
        : config.ajustarAlContenido;

    const ventana = new BrowserWindow({
      show: false,
      width: 300, // algo más que 72 mm para evitar scroll horizontal
      height: 800,
      webPreferences: {
        sandbox: true,
        contextIsolation: true,
        nodeIntegration: false,
      },
    });

    try {
      await ventana.loadURL(
        "data:text/html;charset=utf-8," + encodeURIComponent(html),
      );

      const altoPx = await ventana.webContents.executeJavaScript(`
        (() => {
          const ticket = document.querySelector(".ticket");
          return ticket
            ? ticket.getBoundingClientRect().height
            : document.body.scrollHeight;
        })()
      `);

      const altoNumero = Number(altoPx);
      const altoValido =
        Number.isFinite(altoNumero) && altoNumero > 0 ? altoNumero : 800;

      const altoMicras = Math.min(
        Math.max(Math.ceil((altoValido * 25400) / 96) + 2000, 30000),
        2000000,
      );

      const opciones = {
        silent: true,
        copies: 1,
        margins: { marginType: "none" },
        printBackground: true,
        header: "",
        footer: "",
      };

      if (impresora) {
        opciones.deviceName = impresora;
      }

      if (ajustarAlContenido) {
        opciones.pageSize = { width: 72000, height: altoMicras };
      } else {
        opciones.usePrinterDefaultPageSize = true;
      }

      await new Promise((resolve, reject) => {
        const temporizador = setTimeout(() => {
          reject(new Error("La impresora no respondió a tiempo."));
        }, 20000);

        ventana.webContents.print(opciones, (exito, motivo) => {
          clearTimeout(temporizador);

          if (exito) {
            resolve();
          } else {
            reject(
              new Error(motivo || "No se pudo enviar el ticket a la impresora."),
            );
          }
        });
      });
    } finally {
      if (!ventana.isDestroyed()) {
        ventana.destroy();
      }
    }
  };

  const resultado = colaImpresion.then(tarea, tarea);
  colaImpresion = resultado.catch(() => {});
  return resultado;
}

ipcMain.handle("ticket:imprimir", (_evento, payload) =>
  imprimirTicket(payload ?? {}),
);

// [EXPORTAR COMO PDF] Inicio - Exportación del ticket a PDF.
// Cola independiente para que dos exportaciones no abran ventanas superpuestas.
let colaExportacionPdf = Promise.resolve();

// Da formato al ID de venta igual que en el ticket: V-000123.
function formatearIdVentaPdf(idVenta) {
  return `V-${String(idVenta).padStart(6, "0")}`;
}

// Guarda el PDF en la carpeta indicada. Si el archivo está abierto o bloqueado
// por un visor, reintenta con sufijo " (2)", " (3)", etc.
async function guardarPdfExportado(carpeta, nombreBase, contenido) {
  await fs.promises.mkdir(carpeta, { recursive: true });

  let intento = 0;

  while (true) {
    const sufijo = intento === 0 ? "" : ` (${intento + 1})`;
    const nombreArchivo = `${nombreBase}${sufijo}.pdf`;
    const ruta = path.join(carpeta, nombreArchivo);

    try {
      await fs.promises.writeFile(ruta, contenido);
      return { ruta, nombreArchivo };
    } catch (error) {
      const bloqueado = ["EBUSY", "EPERM", "EACCES"].includes(error?.code);

      if (!bloqueado || !fs.existsSync(ruta) || intento >= 100) {
        throw new Error(
          "No se pudo guardar el PDF en la carpeta de Descargas.",
        );
      }

      intento++;
    }
  }
}

async function exportarPdfTicket(payload) {
  const tarea = async () => {
    const html = payload?.html;
    const idVenta = payload?.idVenta;

    if (
      typeof html !== "string" ||
      html.length === 0 ||
      html.length > 1_000_000
    ) {
      throw new Error("El contenido del ticket no es válido.");
    }

    if (
      typeof idVenta !== "number" ||
      !Number.isInteger(idVenta) ||
      idVenta <= 0
    ) {
      throw new Error("El identificador de la venta no es válido.");
    }

    const ventana = new BrowserWindow({
      show: false,
      width: 300, // algo más que 72 mm para evitar scroll horizontal
      height: 800,
      webPreferences: {
        sandbox: true,
        contextIsolation: true,
        nodeIntegration: false,
      },
    });

    try {
      await ventana.loadURL(
        "data:text/html;charset=utf-8," + encodeURIComponent(html),
      );

      // Mide el alto real del ticket, igual que en la impresión.
      const altoPx = await ventana.webContents.executeJavaScript(`
        (() => {
          const ticket = document.querySelector(".ticket");
          return ticket
            ? ticket.getBoundingClientRect().height
            : document.body.scrollHeight;
        })()
      `);

      const altoNumero = Number(altoPx);
      const altoValido =
        Number.isFinite(altoNumero) && altoNumero > 0 ? altoNumero : 800;

      // [EXPORTAR COMO PDF] printToPDF recibe las medidas en pulgadas:
      // 72 mm = 2.8346 in; el alto se obtiene de los píxeles CSS (96 px/in).
      const anchoPulgadas = 72 / 25.4;
      const altoPulgadas = Math.min(
        Math.max(altoValido / 96 + 0.05, 1),
        200,
      );

      let temporizador;
      const pdf = await new Promise((resolve, reject) => {
        temporizador = setTimeout(() => {
          reject(new Error("La exportación del PDF no respondió a tiempo."));
        }, 20000);

        ventana.webContents
          .printToPDF({
            printBackground: true,
            margins: { top: 0, bottom: 0, left: 0, right: 0 },
            pageSize: { width: anchoPulgadas, height: altoPulgadas },
          })
          .then(resolve, reject);
      }).finally(() => clearTimeout(temporizador));

      const carpeta = path.join(app.getPath("downloads"), "SistemaPDV");
      const nombreBase = `Comprobante_${formatearIdVentaPdf(idVenta)}`;
      const { ruta, nombreArchivo } = await guardarPdfExportado(
        carpeta,
        nombreBase,
        pdf,
      );

      // Abre el Explorador con el archivo recién guardado seleccionado.
      shell.showItemInFolder(ruta);

      return { ruta, nombreArchivo };
    } finally {
      if (!ventana.isDestroyed()) {
        ventana.destroy();
      }
    }
  };

  const resultado = colaExportacionPdf.then(tarea, tarea);
  colaExportacionPdf = resultado.catch(() => {});
  return resultado;
}

ipcMain.handle("ticket:exportar-pdf", (_evento, payload) =>
  exportarPdfTicket(payload ?? {}),
);
// [EXPORTAR COMO PDF] Fin - Exportación del ticket a PDF.

ipcMain.handle("ticket:impresoras", async (evento) => {
  const impresoras = await evento.sender.getPrintersAsync();

  return impresoras.map((impresora) => ({
    name: impresora.name,
    displayName: impresora.displayName,
    isDefault: impresora.isDefault,
  }));
});

ipcMain.handle("ticket:config:leer", () => leerConfigImpresion());

ipcMain.handle("ticket:config:guardar", (_evento, config) =>
  guardarConfigImpresion(config),
);

function createWindow() {
  const mainWindow = new BrowserWindow({
    width: 1280,
    height: 800,

    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      nodeIntegration: false,
      contextIsolation: true,
    },

    icon: path.join(__dirname, "/assets/logo.ico"),
  });

  if (!app.isPackaged) {
    // Desarrollo
    mainWindow.loadURL("http://localhost:4200");
  } else {
    // Produccion
    mainWindow.loadFile(
      path.join(
        __dirname,
        "..",
        "dist",
        "pdv-cliente",
        "browser",
        "index.html",
      ),
    );
  }
}

app.whenReady().then(() => {
  createWindow();
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") {
    app.quit();
  }
});
