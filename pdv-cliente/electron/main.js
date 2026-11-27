const { app, BrowserWindow, ipcMain } = require("electron");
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
