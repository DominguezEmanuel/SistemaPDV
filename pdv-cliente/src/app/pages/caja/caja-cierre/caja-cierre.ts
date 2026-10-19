import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  ReactiveFormsModule,
  FormBuilder,
  FormGroup,
  FormsModule,
  FormControl,
  Validators,
} from '@angular/forms';
// Models
import { CajaResponse, CierreCajaRequest } from '../../../models/Caja';
// Services
import { CajaService } from '../../../core/services/caja-service';
import { ToastrService } from 'ngx-toastr';

@Component({
  selector: 'app-caja-cierre',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './caja-cierre.html',
  styleUrl: './caja-cierre.css',
})
export class CajaCierre {
  // Variables de entrada y salida del componente
  @Input() caja: CajaResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() cajaCerrada = new EventEmitter<{
    caja: CajaResponse;
    accion: string;
  }>();
  // Estructuras y variables del componente
  formCierreCaja!: FormGroup;

  constructor(
    private fb: FormBuilder,
    private cajaService: CajaService,
    private toastr: ToastrService,
  ) {
    this.formCierreCaja = this.fb.group(this.getControlesFormulario());
  }

  private getControlesFormulario() {
    return {
      montoFinal: new FormControl<number | null>(null, {
        validators: [Validators.required, Validators.min(0)],
      }),
    };
  }

  procesarFormulario(): void {
    if (this.formCierreCaja.invalid) {
      this.formCierreCaja.markAllAsTouched();
      return;
    }

    const request: CierreCajaRequest = {
      montoFinal: this.formCierreCaja.value.montoFinal,
    };

    this.cajaService.cerrarCaja(request).subscribe({
      next: (response) => {
        this.cajaCerrada.emit({
          caja: response,
          accion: 'Caja cerrada correctamente',
        });
        this.cerrarModal();
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error al cerrar la caja');
      },
    });
  }

  private resetearFormulario(): void {
    this.formCierreCaja.reset({
      montoFinal: null,
    });

    this.formCierreCaja.markAsPristine();
    this.formCierreCaja.markAsUntouched();
  }

  formatearMoneda(valor: number): string {
    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }

  obtenerTextoDiferencia(): string {
    const diferencia = this.calcularDiferencia();

    return diferencia === 0
      ? 'Caja cuadrada'
      : diferencia < 0
        ? 'Falta en caja'
        : 'Sobra en caja';
  }

  calcularDiferencia(): number {
    const montoFinal = this.formCierreCaja.get('montoFinal')?.value;

    if (montoFinal == null || this.caja === null) {
      return 0;
    }

    return montoFinal - this.caja.saldoEsperado;
  }

  obtenerClaseDiferencia(): 'ok' | 'falta' | 'sobra' | '' {
    if (
      this.caja === null ||
      this.formCierreCaja.get('montoFinal')?.value == null
    ) {
      return '';
    }

    const diferencia = this.calcularDiferencia();

    if (diferencia === 0) {
      return 'ok';
    }

    return diferencia < 0 ? 'falta' : 'sobra';
  }

  cerrarModal(): void {
    this.resetearFormulario();
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
