const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("electronAPI", {
  imprimirTicket: (payload) => ipcRenderer.invoke("ticket:imprimir", payload),
  listarImpresoras: () => ipcRenderer.invoke("ticket:impresoras"),
  obtenerConfigImpresion: () => ipcRenderer.invoke("ticket:config:leer"),
  guardarConfigImpresion: (config) =>
    ipcRenderer.invoke("ticket:config:guardar", config),
  // [EXPORTAR COMO PDF] Exporta el ticket a PDF y devuelve { ruta, nombreArchivo }.
  exportarTicketPdf: (payload) =>
    ipcRenderer.invoke("ticket:exportar-pdf", payload),
});
