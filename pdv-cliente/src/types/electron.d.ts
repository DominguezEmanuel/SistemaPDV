import type { ElectronAPI } from "../app/models/Impresion";

declare global {
  interface Window {
    electronAPI?: ElectronAPI;
  }
}

export {};
