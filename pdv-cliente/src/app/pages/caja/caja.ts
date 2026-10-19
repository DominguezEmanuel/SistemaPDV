import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { CajaResponse } from '../../models/Caja';
// Services
import { ToastrService } from 'ngx-toastr';
import { CajaService } from '../../core/services/caja-service';
// Others components
import { CajaApertura } from './caja-apertura/caja-apertura';
import { CajaCierre } from './caja-cierre/caja-cierre';
@Component({
  selector: 'app-caja',
  imports: [CommonModule, CajaApertura, CajaCierre],
  templateUrl: './caja.html',
  styleUrl: './caja.css',
})
export class Caja implements OnInit {
  // Variables para visibiidad de Modales
  modalAperturaCaja = false;
  modalCierreCaja = false;
  cajaActual: CajaResponse | null = null;
  cajas: CajaResponse[] = [];
  // Fechas para el historial de sesiones de cajas
  fechaInicio!: string;
  fechaFin!: string;

  constructor(
    private toastr: ToastrService,
    private cajaService: CajaService,
  ) {}

  ngOnInit(): void {
    this.obtenerCajaAbierta();
    this.obtenerHistorialCajas();
  }

  obtenerCajaAbierta(): void {
    this.cajaService.obtenerCajaAbierta().subscribe({
      next: (response) => {
        console.log('Sesión de caja: ', response);
        this.cajaActual = response;
      },
      error: () => {
        this.toastr.error('Error al consultar la caja', 'Error');
      },
    });
  }

  obtenerHistorialCajas(): void {
    this.cajaService.obtenerHistorial().subscribe({
      next: (response) => {
        this.cajas = response;
        this.fechaFin = this.cajas[0].fechaApertura.trim().split(' ')[0];
        this.fechaInicio = response[this.cajas.length - 1].fechaCierre
          .trim()
          .split(' ')[0];
      },
      error: (error) => {
        this.toastr.error('Error al obtener el historial de cajas', 'Error');
      },
    });
  }

  abrirCaja(): void {
    this.modalAperturaCaja = true;
  }

  onCajaAbierta(event: { caja: CajaResponse; accion: string }): void {
    this.toastr.success(event.accion, 'Éxito');
    this.obtenerCajaAbierta();
    this.obtenerHistorialCajas();
  }

  onCajaCerrada(event: { caja: CajaResponse; accion: string }): void {
    this.toastr.success(event.accion, 'Éxito');
    this.cajaActual = null;
    this.obtenerHistorialCajas();
  }

  cerrarCaja(): void {
    this.modalCierreCaja = true;
  }

  cerrarModal(): void {
    if (this.modalAperturaCaja) {
      this.modalAperturaCaja = false;
    } else {
      this.modalCierreCaja = false;
    }
  }

  formatearMoneda(valor: number): string {
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }

  formatearIdRegistro(id: number): string {
    return `CAJ-${id.toString().padStart(4, '0')}`;
  }
}
