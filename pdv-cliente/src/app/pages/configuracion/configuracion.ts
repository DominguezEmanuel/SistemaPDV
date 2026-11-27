import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
// Models
import { UsuarioResponse } from '../../models/Usuario';
import { CanalResponse } from '../../models/Canal';
import { ConfigImpresion, ImpresoraInfo } from '../../models/Impresion';
// Components
import { UsuarioForm } from '../usuarios/usuario-form/usuario-form';
import { CanalForm } from '../canales/canal-form/canal-form';
// Services
import { UsuarioService } from '../../core/services/usuario-service';
import { Auth } from '../../core/services/auth';
import { CanalService } from '../../core/services/canal-service';
import { PrintService } from '../../core/services/print-service';
import { ToastrService } from 'ngx-toastr';
import { AlertService } from '../../core/services/alert-service';

@Component({
  selector: 'app-configuracion',
  imports: [CommonModule, FormsModule, UsuarioForm, CanalForm],
  templateUrl: './configuracion.html',
  styleUrl: './configuracion.css',
})
export class Configuracion implements OnInit {
  // Variables del componente
  usuarios: UsuarioResponse[] = [];
  canales: CanalResponse[] = [];
  usuarioSeleccionado: UsuarioResponse | null = null;
  canalSeleccionado: CanalResponse | null = null;
  modalVisible = false;
  formularioCanal = false;

  // Configuración de impresión
  configImpresion: ConfigImpresion = {
    impresora: '',
    ajustarAlContenido: true,
  };
  impresoras: ImpresoraInfo[] = [];
  cargandoImpresoras = false;
  guardandoImpresion = false;
  imprimiendoPrueba = false;
  electronDisponible = false;

  constructor(
    private usuarioService: UsuarioService,
    private authService: Auth,
    private canalService: CanalService,
    private toastr: ToastrService,
    private alertService: AlertService,
    private printService: PrintService,
  ) {}

  ngOnInit() {
    this.electronDisponible = this.printService.electronDisponible;
    this.cargarUsuarios();
    this.cargarCanalesVentas();
    this.cargarConfigImpresion();
    this.cargarImpresoras();
  }

  get impresoraSeleccionadaNoListada(): boolean {
    return (
      !!this.configImpresion.impresora &&
      !this.impresoras.some(
        (impresora) => impresora.name === this.configImpresion.impresora,
      )
    );
  }

  private cargarConfigImpresion(): void {
    this.printService.obtenerConfig().then((config) => {
      this.configImpresion = config;
    });
  }

  cargarImpresoras(): void {
    if (!this.electronDisponible) {
      this.impresoras = [];
      return;
    }

    this.cargandoImpresoras = true;

    this.printService
      .listarImpresoras()
      .then((impresoras) => {
        this.impresoras = impresoras;
      })
      .finally(() => {
        this.cargandoImpresoras = false;
      });
  }

  async guardarConfigImpresion(mostrarMensaje = true): Promise<void> {
    if (!this.electronDisponible) {
      if (mostrarMensaje) {
        this.toastr.info(
          'La configuración de impresión se guarda en la aplicación de escritorio.',
          'Impresión',
        );
      }
      return;
    }

    this.guardandoImpresion = true;

    try {
      this.configImpresion = await this.printService.guardarConfig(
        this.configImpresion,
      );

      if (mostrarMensaje) {
        this.toastr.success(
          'Configuración de impresión guardada',
          'Impresión',
        );
      }
    } catch (error) {
      this.toastr.error(this.obtenerMensajeError(error), 'Error de impresión');
    } finally {
      this.guardandoImpresion = false;
    }
  }

  async imprimirPrueba(): Promise<void> {
    if (this.imprimiendoPrueba) {
      return;
    }

    this.imprimiendoPrueba = true;

    try {
      if (this.electronDisponible) {
        this.configImpresion = await this.printService.guardarConfig(
          this.configImpresion,
        );
      }

      await this.printService.imprimirPrueba();

      this.toastr.success(
        'Ticket de prueba enviado a la impresora',
        'Impresión',
      );
    } catch (error) {
      this.toastr.error(this.obtenerMensajeError(error), 'Error de impresión');
    } finally {
      this.imprimiendoPrueba = false;
    }
  }

  private obtenerMensajeError(error: unknown): string {
    return error instanceof Error
      ? error.message
      : 'No se pudo completar la operación.';
  }

  abrirModal(usuario?: UsuarioResponse): void {
    if (usuario) {
      this.usuarioSeleccionado = usuario;
    } else {
      this.usuarioSeleccionado = null;
    }
    this.modalVisible = true;
  }

  verFormularioCanal(canal?: CanalResponse): void {
    if (canal) {
      this.canalSeleccionado = canal;
    } else {
      this.canalSeleccionado = null;
    }
    this.formularioCanal = true;
  }

  cerrarModal(): void {
    if (this.modalVisible) {
      this.modalVisible = false;
      this.usuarioSeleccionado = null;
    } else {
      this.formularioCanal = false;
      this.canalSeleccionado = null;
    }
  }

  cargarUsuarios(): void {
    this.usuarioService.obtenerUsuarios().subscribe({
      next: (response) => {
        this.usuarios = response;
      },
      error: (error) => {
        this.toastr.error('Error al cargar los usuarios', 'Error');
      },
    });
  }

  cargarCanalesVentas(): void {
    this.canalService.obtenerCanales().subscribe({
      next: (response) => {
        this.canales = response;
      },
      error: (error) => {
        this.toastr.error('Error al cargar los canales de venta', 'Error');
      },
    });
  }

  getInitials(name: string, surname: string): string {
    // trim: Elimina espacios al inicio y al final de la cadena
    // charAt(0): Obtiene el primer carácter de la cadena
    // ?.: Evita errores si los datos son nulos o indefinidos
    const nameInitial = name?.trim().charAt(0).toUpperCase() || '';
    const surnameInitial = surname?.trim().charAt(0).toUpperCase() || '';
    return nameInitial + surnameInitial;
  }

  usuarioLogueado(username: string): boolean {
    const usuario = this.authService.getUserLogued();
    return username === usuario?.username;
  }

  onUsuarioCreado(usuario: UsuarioResponse): void {
    this.toastr.success('Usuario creado correctamente', 'Usuario creado');
    this.cargarUsuarios();
  }

  onCanalGuardado(event: {
    canal: CanalResponse;
    accion: 'crear' | 'editar';
  }): void {
    this.cargarCanalesVentas();

    if (event.accion === 'crear') {
      this.toastr.success('Canal creado correctamente', 'Canal creado');
    } else {
      this.toastr.success(
        'Canal actualizado correctamente',
        'Cambios guardados',
      );
    }
  }

  cambiarEstadoUsuario(
    idUsuario: number,
    username: string,
    activo: boolean,
  ): void {
    this.alertService
      .confirmarCambioEstado('usuario', username, activo)
      .then((result) => {
        if (result.isConfirmed) {
          this.usuarioService
            .cambiarEstadoUsuario(idUsuario, activo)
            .subscribe({
              next: (response) => {
                this.toastr.success(
                  'Estado del usuario actualizado correctamente',
                  'Éxito',
                );
                this.cargarUsuarios();
              },
              error: (error) => {
                this.toastr.error(error.error.mensaje, 'Error');
              },
            });
        }
      });
  }

  formatearIdRegistro(id: number): string {
    return `ID-${id.toString().padStart(3, '0')}`;
  }
}
