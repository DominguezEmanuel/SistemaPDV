import { Injectable } from '@angular/core';

@Injectable({
  providedIn: 'root',
})
export class ImageService {
  private readonly MAX_LADO = 1600;
  private readonly CALIDAD_INICIAL = 0.82;
  private readonly CALIDAD_MINIMA = 0.7;
  private readonly PESO_OBJETIVO = 2 * 1024 * 1024;

  async optimizar(archivo: File): Promise<File> {
    if (archivo.size <= 1.5 * 1024 * 1024) {
      return archivo;
    }

    const bitmap = await createImageBitmap(archivo, {
      imageOrientation: 'from-image',
    } as ImageBitmapOptions);

    const escala = Math.min(
      1,
      this.MAX_LADO / Math.max(bitmap.width, bitmap.height),
    );
    const ancho = Math.round(bitmap.width * escala);
    const alto = Math.round(bitmap.height * escala);

    const canvas = document.createElement('canvas');
    canvas.width = ancho;
    canvas.height = alto;

    const ctx = canvas.getContext('2d')!;
    // Fondo blanco: convierte transparencias PNG a JPEG sin bordes negros
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, ancho, alto);
    ctx.drawImage(bitmap, 0, 0, ancho, alto);
    bitmap.close();

    let calidad = this.CALIDAD_INICIAL;
    let blob = await this.aBlob(canvas, calidad);

    while (blob.size > this.PESO_OBJETIVO && calidad > this.CALIDAD_MINIMA) {
      calidad -= 0.04;
      blob = await this.aBlob(canvas, calidad);
    }

    const nombre = archivo.name.replace(/\.[^.]+$/, '') + '.jpg';
    const comprimida = new File([blob], nombre, { type: 'image/jpeg' });

    return comprimida.size < archivo.size ? comprimida : archivo;
  }

  private aBlob(canvas: HTMLCanvasElement, calidad: number): Promise<Blob> {
    return new Promise((resolve, reject) =>
      canvas.toBlob(
        (blob) =>
          blob ? resolve(blob) : reject(new Error('No se pudo comprimir')),
        'image/jpeg',
        calidad,
      ),
    );
  }
}
