import {
  Component,
  OnChanges,
  EventEmitter,
  Input,
  Output,
  SimpleChanges,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import {
  FormGroup,
  FormBuilder,
  FormControl,
  Validators,
  FormsModule,
  ReactiveFormsModule,
} from '@angular/forms';
// Models
import { ProductoResponse } from '../../../models/Producto';
import { VarianteRequest, VarianteResponse } from '../../../models/Variante';
// Services
import { VarianteService } from '../../../core/services/variante-service';
import { ToastrService } from 'ngx-toastr';
// Others
import { finalize } from 'rxjs';

@Component({
  selector: 'app-variante-form',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './variante-form.html',
  styleUrl: './variante-form.css',
})
export class VarianteForm implements OnChanges {
  // Variables de entrada/salida del componente
  @Input() producto: ProductoResponse | null = null;
  @Input() variante: VarianteResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() varianteGuardada = new EventEmitter<{
    variante: VarianteResponse;
    accion: 'crear' | 'editar';
  }>();

  // Variables del formulario
  formVariante!: FormGroup;
  modo: 'crear' | 'editar' = 'crear';
  guardando = false;

  private valoresIniciales: {
    nombre: string;
    codigoBarras: string | null;
  } | null = null;

  constructor(
    private fb: FormBuilder,
    private varianteService: VarianteService,
    private toastr: ToastrService,
  ) {
    this.formVariante = this.fb.group(this.getControlesFormulario());
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['visible'] && !changes['visible'].currentValue) {
      this.resetearFormulario();
    }

    if (changes['variante']) {
      if (this.variante) {
        this.cargarDatosVariante();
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
          Validators.maxLength(150),
        ],
      }),
      codigoBarras: new FormControl<string>('', {
        nonNullable: true,
        validators: [Validators.required, Validators.maxLength(50)],
      }),
    };
  }

  private cargarDatosVariante(): void {
    if (!this.variante) {
      return;
    }

    this.modo = 'editar';

    const datosVariante = {
      nombre: this.variante.nombre,
      codigoBarras: this.variante.codigoBarras,
    };

    this.formVariante.patchValue(datosVariante);

    this.valoresIniciales = { ...datosVariante };

    this.formVariante.markAsPristine();
  }

  procesarFormulario(): void {
    if (this.formVariante.invalid) {
      this.formVariante.markAllAsTouched();
      return;
    }

    if (this.modo === 'editar' && !this.cambiosEnFormulario()) {
      this.toastr.info('No se realizaron cambios en los datos', 'Sin cambios');
      return;
    }

    this.guardando = true;

    const request = this.asignarValores();

    if (!request) {
      this.toastr.error('Error al cargar los datos de la variante', 'Error');
      return;
    }

    if (this.modo === 'crear') {
      this.crearVariante(request);
    } else {
      this.actualizarVariante(request);
    }
  }

  crearVariante(request: VarianteRequest): void {
    this.varianteService
      .crearVariante(request)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.varianteGuardada.emit({ variante: response, accion: 'crear' });
          this.cerrarModal();
        },
        error: (error) => {
          this.toastr.error(error.error.mensaje, 'Error');
        },
      });
  }

  actualizarVariante(request: VarianteRequest): void {
    if (!this.variante) {
      return;
    }

    this.varianteService
      .actualizarVariante(this.variante.idVariante, request)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.varianteGuardada.emit({ variante: response, accion: 'editar' });
          this.cerrarModal();
        },
        error: (error) => {
          this.toastr.error(error.error.mensaje, 'Error');
        },
      });
  }

  private asignarValores(): VarianteRequest | null {
    if (!this.producto) {
      return null;
    }

    const valores = this.formVariante.getRawValue();

    const request: VarianteRequest = {
      nombre: valores.nombre,
      codigoBarras: valores.codigoBarras,
      idProducto: this.producto.idProducto,
    };

    return request;
  }

  private cambiosEnFormulario(): boolean {
    if (!this.valoresIniciales) {
      return false;
    }

    const valoresActuales = this.formVariante.getRawValue();

    return (
      valoresActuales.nombre !== this.valoresIniciales.nombre ||
      valoresActuales.codigoBarras !== this.valoresIniciales.codigoBarras
    );
  }

  cerrarModal(): void {
    this.resetearFormulario();
    this.cerrar.emit();
  }

  // Limpia el formulario de variante
  private resetearFormulario(): void {
    this.formVariante.reset({
      nombre: '',
      codigoBarras: '',
    });

    this.formVariante.markAsPristine();
    this.formVariante.markAsUntouched();
    this.guardando = false;
    this.modo = 'crear';
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
