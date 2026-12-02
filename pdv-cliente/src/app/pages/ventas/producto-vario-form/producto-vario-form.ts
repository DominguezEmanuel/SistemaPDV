import { Component, EventEmitter, HostListener, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

/**
 * NUEVO (PRODUCTOS VARIOS)
 * Datos que el modal entrega a la pantalla de ventas cuando el usuario
 * confirma un producto vario.
 */
export interface ProductoVarioFormValue {
  descripcion: string | null;
  precioUnitario: number;
  cantidad: number;
}

/**
 * NUEVO (PRODUCTOS VARIOS)
 * Modal sencillo para ingresar artículos que no están cargados en el catálogo.
 * El subtotal se calcula automáticamente mientras se completan los campos.
 */
@Component({
  selector: 'app-producto-vario-form',
  imports: [CommonModule, FormsModule],
  templateUrl: './producto-vario-form.html',
  styleUrl: './producto-vario-form.css',
})
export class ProductoVarioForm {
  @Output() cerrar = new EventEmitter<void>();
  @Output() agregar = new EventEmitter<ProductoVarioFormValue>();

  descripcion = '';
  precioUnitario: number | null = null;
  cantidad: number | null = 1;

  formularioEnviado = false;

  private static readonly PRECIO_MAXIMO = 99999999.99;

  /**
   * Subtotal calculado en el frontend solo para mostrar una vista previa.
   * El backend vuelve a calcularlo y es el valor que se persiste.
   */
  get subtotal(): number {
    const precio = this.precioUnitario ?? 0;
    const cantidad = this.cantidad ?? 0;

    return Math.round(precio * cantidad * 100) / 100;
  }

  get precioInvalido(): boolean {
    const precio = this.precioUnitario;

    return (
      this.formularioEnviado &&
      (precio === null ||
        !Number.isFinite(precio) ||
        precio <= 0 ||
        precio > ProductoVarioForm.PRECIO_MAXIMO)
    );
  }

  get cantidadInvalida(): boolean {
    const cantidad = this.cantidad;

    return (
      this.formularioEnviado &&
      (cantidad === null || !Number.isInteger(cantidad) || cantidad < 1)
    );
  }

  confirmar(): void {
    this.formularioEnviado = true;

    if (this.precioInvalido || this.cantidadInvalida) {
      return;
    }

    const precio = Math.round((this.precioUnitario ?? 0) * 100) / 100;

    this.agregar.emit({
      descripcion: this.descripcion.trim() || null,
      precioUnitario: precio,
      cantidad: this.cantidad ?? 1,
    });
  }

  cerrarModal(): void {
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }

  formatearMoneda(valor: number): string {
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }

  @HostListener('document:keydown.escape')
  cerrarConEscape(): void {
    this.cerrarModal();
  }
}
