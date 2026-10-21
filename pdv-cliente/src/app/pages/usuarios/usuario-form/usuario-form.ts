import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
} from '@angular/core';
import {
  FormsModule,
  FormControl,
  ReactiveFormsModule,
  FormBuilder,
  FormGroup,
  Validators,
} from '@angular/forms';
import { CommonModule } from '@angular/common';
// Services
import { UsuarioService } from '../../../core/services/usuario-service';
import { ToastrService } from 'ngx-toastr';
// Others
import { Validadores } from '../../../validators/validadores';
// Models
import { UsuarioResponse } from '../../../models/Usuario';
import { UsuarioRequest } from '../../../models/Usuario';

@Component({
  selector: 'app-usuario-form',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './usuario-form.html',
  styleUrls: ['./usuario-form.css'],
})
export class UsuarioForm implements OnChanges {
  // Variables de entrada/salida del componente
  @Input() usuario: UsuarioResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() usuarioCreado = new EventEmitter<UsuarioResponse>();
  // Variables/estructuras del componente
  formUsuario!: FormGroup;
  mostrarPassword: boolean = false;
  mostrarConfirmPassword: boolean = false;

  constructor(
    private usuarioService: UsuarioService,
    private toastr: ToastrService,
    private fb: FormBuilder,
  ) {
    // Inicializar formulario
    this.formUsuario = this.fb.group(this.getControlesFormulario(), {
      validators: Validadores.passwordsIguales,
    });
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['visible'] && this.visible) {
      if (!this.usuario) {
        this.formUsuario.reset();

        this.formUsuario.markAsPristine();
        this.formUsuario.markAsUntouched();

        this.mostrarPassword = false;
        this.mostrarConfirmPassword = false;
      }
    }
  }

  private getControlesFormulario() {
    return {
      nombres: new FormControl<string>('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(3),
          Validators.pattern('^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$'),
          Validadores.validarPrimerLetra,
        ],
      }),
      apellido: new FormControl<string>('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(3),
          Validators.pattern('^[a-zA-ZáéíóúÁÉÍÓÚñÑ\\s]+$'),
          Validadores.validarPrimerLetra,
        ],
      }),
      username: new FormControl<string>('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(4),
          Validators.pattern('^[a-zA-Z0-9_]+$'),
        ],
      }),
      password: new FormControl<string>('', {
        nonNullable: true,
        validators: [
          Validators.required,
          Validators.minLength(8),
          Validadores.validarPassword,
        ],
      }),
      confirmPassword: new FormControl<string>('', {
        nonNullable: true,
        validators: [Validators.required],
      }),
      // Rol CAJERO por defecto
      rol: new FormControl<string>('CAJERO', {
        nonNullable: true,
        validators: [Validators.required],
      }),
    };
  }

  procesarFormulario() {
    if (this.formUsuario.invalid) {
      this.formUsuario.markAllAsTouched();
      return;
    }
    const request = this.asignarValores();
    this.crearUsuario(request);
  }

  asignarValores(): UsuarioRequest {
    // Carga los valores del formulario
    const valores = this.formUsuario.getRawValue();

    const request: UsuarioRequest = {
      nombre: valores.nombres,
      apellido: valores.apellido,
      username: valores.username,
      password: valores.password,
      rol: valores.rol,
    };

    return request;
  }

  crearUsuario(request: UsuarioRequest) {
    this.usuarioService.crearUsuario(request).subscribe({
      next: (result) => {
        this.usuarioCreado.emit(result);
        this.cerrarModal();
      },
      error: (error) => {
        this.toastr.error(error.error.mensaje, 'Error');
      },
    });
  }

  cerrarModal(): void {
    // Reinicia el form
    this.formUsuario.reset();

    // Hacen que el form vuelva a su estado inicial
    this.formUsuario.markAsPristine();
    this.formUsuario.markAsUntouched();

    this.mostrarPassword = false;
    this.mostrarConfirmPassword = false;
    this.cerrar.emit();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
