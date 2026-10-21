import {
  Component,
  OnChanges,
  EventEmitter,
  Input,
  Output,
  SimpleChanges,
} from '@angular/core';
import {
  FormBuilder,
  FormControl,
  FormGroup,
  FormsModule,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { CommonModule } from '@angular/common';
// Models
import { CanalRequest, CanalResponse } from '../../../models/Canal';
// Services
import { CanalService } from '../../../core/services/canal-service';
import { ToastrService } from 'ngx-toastr';
// Others
import { finalize } from 'rxjs';

@Component({
  selector: 'app-canal-form',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './canal-form.html',
  styleUrl: './canal-form.css',
})
export class CanalForm implements OnChanges {
  // Variables de entrada/salida del componente
  @Input() canal: CanalResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() canalGuardado = new EventEmitter<{
    canal: CanalResponse;
    accion: 'crear' | 'editar';
  }>();

  // Variables/estructuras del componente
  formCanal!: FormGroup;
  modo: 'crear' | 'editar' = 'crear';
  guardando = false;

  private valoresIniciales: {
    nombre: string;
  } | null = null;

  constructor(
    private fb: FormBuilder,
    private canalService: CanalService,
    private toastr: ToastrService,
  ) {
    this.formCanal = this.fb.group(this.getControlesFormulario());
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['visible'] && !changes['visible'].currentValue) {
      this.resetearFormulario();
    }

    if (changes['canal']) {
      if (this.canal) {
        this.cargarDatosCanal();
      } else {
        this.resetearFormulario();
      }
    }
  }

  private getControlesFormulario() {
    return {
      nombre: new FormControl<string>('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(3),
          Validators.maxLength(50),
        ],
      }),
    };
  }

  private cargarDatosCanal(): void {
    if (!this.canal) {
      return;
    }

    this.modo = 'editar';

    const datosCanal = { nombre: this.canal.nombre };

    this.formCanal.patchValue(datosCanal);

    this.valoresIniciales = { ...datosCanal };

    this.formCanal.markAsPristine();
  }

  procesarFormulario(): void {
    if (this.formCanal.invalid) {
      this.formCanal.markAllAsTouched();
      return;
    }

    if (this.modo === 'editar' && !this.cambiosEnFormulario()) {
      this.toastr.warning(
        'No se realizaron cambios en el canal',
        'Sin cambios',
      );
      return;
    }

    this.guardando = true;

    const request = this.asignarValores();

    if (this.modo === 'crear') {
      this.crearCanal(request);
    } else {
      this.actualizarCanal(request);
    }
  }

  crearCanal(request: CanalRequest): void {
    this.canalService
      .crearCanal(request)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.canalGuardado.emit({ canal: response, accion: 'crear' });
          this.cerrarModal();
        },
        error: (error) => {
          this.toastr.error(error.error.mensaje, 'Error');
        },
      });
  }

  actualizarCanal(request: CanalRequest): void {
    if (!this.canal) {
      return;
    }
    this.canalService
      .actualizarCanal(this.canal.idCanalVenta, request)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.canalGuardado.emit({ canal: response, accion: 'editar' });
          this.cerrarModal();
        },
        error: (error) => {
          this.toastr.error(error.error.mensaje, 'Error');
        },
      });
  }

  asignarValores(): CanalRequest {
    const valores = this.formCanal.getRawValue();

    const request: CanalRequest = {
      nombre: valores.nombre,
    };

    return request;
  }

  private cambiosEnFormulario(): boolean {
    if (!this.valoresIniciales) {
      return false;
    }

    const valoresActuales = this.formCanal.getRawValue();

    return valoresActuales.nombre !== this.valoresIniciales.nombre;
  }

  cerrarModal(): void {
    this.resetearFormulario();
    this.cerrar.emit();
  }

  resetearFormulario(): void {
    this.formCanal.reset({
      nombre: '',
    });

    this.formCanal.markAsPristine();
    this.formCanal.markAsUntouched();
    this.guardando = false;
    this.modo = 'crear';
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
