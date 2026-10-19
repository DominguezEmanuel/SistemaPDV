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
import { CajaResponse, AperturaCajaRequest } from '../../../models/Caja';
// Services
import { CajaService } from '../../../core/services/caja-service';
import { ToastrService } from 'ngx-toastr';

@Component({
  selector: 'app-caja-apertura',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './caja-apertura.html',
  styleUrl: './caja-apertura.css',
})
export class CajaApertura {
  // Variables de entrada y salida del componente
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() cajaAbierta = new EventEmitter<{
    caja: CajaResponse;
    accion: string;
  }>();
  // Estructuras y variables del componente
  formCaja!: FormGroup;

  constructor(
    private fb: FormBuilder,
    private cajaService: CajaService,
    private toastr: ToastrService,
  ) {
    this.formCaja = this.fb.group(this.getControlesFormulario());
  }

  private getControlesFormulario() {
    return {
      montoInicial: new FormControl<number | null>(null, {
        validators: [Validators.required, Validators.min(0)],
      }),
    };
  }

  procesarFormulario(): void {
    if (this.formCaja.invalid) {
      this.formCaja.markAllAsTouched();
      return;
    }

    const request: AperturaCajaRequest = {
      montoInicial: this.formCaja.value.montoInicial,
    };

    this.cajaService.abrirCaja(request).subscribe({
      next: (response) => {
        this.cajaAbierta.emit({
          caja: response,
          accion: 'Caja abierta correctamente',
        });
        this.cerrarModal();
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error al abrir la caja');
      },
    });
  }

  private resetearFormulario(): void {
    this.formCaja.reset({
      montoInicial: null,
    });

    this.formCaja.markAsPristine();
    this.formCaja.markAsUntouched();
  }

  cerrarModal(): void {
    this.resetearFormulario();
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
