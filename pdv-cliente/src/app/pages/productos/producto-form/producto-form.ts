import {
  Component,
  OnInit,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  EventEmitter,
  Input,
  Output,
  ViewChild,
  ElementRef,
} from '@angular/core';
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
import { ProductoResponse } from '../../../models/Producto';
import { CategoriaResponse } from '../../../models/Categoria';
// Services
import { CategoriaService } from '../../../core/services/categoria-service';
import { ProductoService } from '../../../core/services/producto-service';
import { ToastrService } from 'ngx-toastr';
import { ImageService } from '../../../core/services/image-service';
// Others
import { finalize } from 'rxjs';
import { environment } from '../../../../environment/environment';

@Component({
  selector: 'app-producto-form',
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './producto-form.html',
  styleUrl: './producto-form.css',
})
export class ProductoForm implements OnInit, OnChanges, OnDestroy {
  // Variables de entrada y salida del componente
  @Input() productoForm: ProductoResponse | null = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();
  @Output() productoGuardado = new EventEmitter<{
    producto: ProductoResponse;
    accion: 'crear' | 'editar';
  }>();
  @ViewChild('inputImagen')
  inputImagen!: ElementRef<HTMLInputElement>;
  // Estructuras y variables internas del componente
  formProducto!: FormGroup;
  categorias: CategoriaResponse[] = [];
  //nuevoProducto: ProductoRequest | null = null;
  imagenSeleccionada: File | null = null;
  previewImagen: string | null = null;
  imagenOriginal: string | null = null;
  modo: 'crear' | 'editar' = 'crear';
  guardando = false;
  optimizando = false;

  constructor(
    private fb: FormBuilder,
    private categoriaService: CategoriaService,
    private productoService: ProductoService,
    private toastr: ToastrService,
    private imageService: ImageService,
  ) {
    this.formProducto = this.fb.group(this.getControlesFormulario());
  }

  ngOnInit(): void {
    this.cargarCategorias();
    this.limpiarCodigoBarras();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['visible'] && !changes['visible'].currentValue) {
      this.resetearFormulario();
    }

    if (changes['productoForm']) {
      if (this.productoForm) {
        this.cargarDatosProducto();
      } else {
        this.resetearFormulario();
      }
    }
  }

  private cargarDatosProducto(): void {
    if (!this.productoForm) {
      return;
    }

    this.modo = 'editar';

    this.formProducto.patchValue({
      nombre: this.productoForm.nombre,
      categoria: this.productoForm.categoria.idCategoria,
      imagen: this.productoForm.imagen,
      precioMinorista: this.productoForm.precioMinorista,
      precioMayorista: this.productoForm.precioMayorista,
      minimoMayorista: this.productoForm.minimoMayorista,
      tieneVariantes: this.productoForm.tieneVariantes,
    });

    // Deshabilitar el campo tieneVariantes en modo edición
    this.formProducto.get('tieneVariantes')?.disable();

    // Guardamos la imagen actual del producto
    this.imagenOriginal = this.productoForm.imagen;

    // La mostramos inicialmente
    this.liberarPreview();
    this.previewImagen = this.productoForm.imagen;

    // Todavía no se seleccionó una nueva imagen
    this.imagenSeleccionada = null;
  }

  private resetearFormulario(): void {
    this.formProducto.reset({
      nombre: '',
      categoria: null,
      imagen: null,
      precioMinorista: null,
      precioMayorista: null,
      minimoMayorista: null,
      tieneVariantes: false,
      codigoBarras: '',
    });

    // Re-habilitar el campo tieneVariantes para modo crear
    this.formProducto.get('tieneVariantes')?.enable();

    this.formProducto.get('codigoBarras')?.enable();

    this.formProducto.markAsPristine();
    this.formProducto.markAsUntouched();

    this.imagenSeleccionada = null;
    this.liberarPreview();
    this.imagenOriginal = null;
    this.guardando = false;
    this.modo = 'crear';

    if (this.inputImagen) {
      this.inputImagen.nativeElement.value = '';
    }
  }

  private getControlesFormulario() {
    return {
      nombre: new FormControl<string>('', {
        nonNullable: true,
        validators: [Validators.required, Validators.minLength(3)],
      }),

      categoria: new FormControl<number | null>(null, {
        validators: [Validators.required],
      }),

      // La imagen solo será obligatoria al crear
      // Al editar, el formulario no debería de exigirla
      imagen: new FormControl<string | null>(null),

      precioMinorista: new FormControl<number | null>(null, {
        validators: [Validators.required, Validators.min(0.01)],
      }),

      precioMayorista: new FormControl<number | null>(null, {
        validators: [Validators.required, Validators.min(0.01)],
      }),

      minimoMayorista: new FormControl<number | null>(null, {
        validators: [
          Validators.required,
          Validators.min(1),
          Validators.pattern(/^[0-9]+$/),
        ],
      }),
      tieneVariantes: new FormControl<boolean>(false, {
        validators: [Validators.required],
      }),
      codigoBarras: new FormControl<string>('', {
        nonNullable: true,
        validators: [Validators.maxLength(50)],
      }),
    };
  }

  procesarFormulario(): void {
    if (this.optimizando) {
      return;
    }

    if (this.formProducto.invalid) {
      this.formProducto.markAllAsTouched();
      return;
    }

    // La imagen solamente es obligatoria al crear
    if (this.modo === 'crear' && !this.imagenSeleccionada) {
      this.formProducto.get('imagen')?.markAsTouched();
      return;
    }

    this.guardando = true;

    const formData = this.crearFormData();

    // Mostrar contenido de FormData para depuración
    /*const formDataDebug: { [key: string]: any } = {};
    formData.forEach((value, key) => {
      formDataDebug[key] = value instanceof File ? value.name : value;
    });
    console.log('FormData contenido:', formDataDebug);*/

    if (this.modo === 'crear') {
      this.crearProducto(formData);
    } else {
      this.actualizarProducto(formData);
    }
  }

  crearProducto(formData: FormData): void {
    this.productoService
      .crearProducto(formData)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.productoGuardado.emit({ producto: response, accion: 'crear' });
          this.cerrarModal();
        },
        error: (error) => {
          const mensaje =
            error.error?.mensaje ??
            error.error?.errores?.join(', ') ??
            'No se pudo guardar el producto';
          this.toastr.error(mensaje, 'Error');
        },
      });
  }

  actualizarProducto(formData: FormData): void {
    if (!this.productoForm) {
      return;
    }

    this.productoService
      .actualizarProducto(this.productoForm.idProducto, formData)
      .pipe(
        finalize(() => {
          this.guardando = false;
        }),
      )
      .subscribe({
        next: (response) => {
          this.productoGuardado.emit({
            producto: response,
            accion: 'editar',
          });
          this.cerrarModal();
        },

        error: (error) => {
          const mensaje =
            error.error?.mensaje ??
            error.error?.errores?.join(', ') ??
            'No se pudo guardar el producto';
          this.toastr.error(mensaje, 'Error');
        },
      });
  }

  private crearFormData(): FormData {
    const formData = new FormData();

    // Usar getRawValue() para incluir controles deshabilitados (como tieneVariantes en edición)
    const formValues = this.formProducto.getRawValue();

    formData.append('nombre', formValues.nombre);
    formData.append('precioMinorista', formValues.precioMinorista);
    formData.append('precioMayorista', formValues.precioMayorista);
    formData.append('minimoMayorista', formValues.minimoMayorista);
    formData.append('idCategoria', formValues.categoria);
    formData.append('tieneVariantes', formValues.tieneVariantes);

    // Código de barras (opcional)
    const codigoBarras = (formValues.codigoBarras ?? '').trim();
    if (codigoBarras) {
      formData.append('codigoBarras', codigoBarras);
    }
    // Solamente enviar la imagen si el usuario seleccionó una nueva
    if (this.imagenSeleccionada) {
      formData.append('imagen', this.imagenSeleccionada);
    }

    return formData;
  }

  cargarCategorias(): void {
    this.categoriaService.obtenerCategorias().subscribe({
      next: (response) => {
        this.categorias = response;
      },
      error: (error) => {
        this.toastr.error('Error al cargar las categorías', 'Error');
      },
    });
  }

  limpiarCodigoBarras(): void {
    this.formProducto
      .get('tieneVariantes')
      ?.valueChanges.subscribe((tieneVariantes) => {
        const codigoBarras = this.formProducto.get('codigoBarras');

        if (tieneVariantes === false) {
          // Producto sin variantes
          codigoBarras?.enable();
        } else if (tieneVariantes === true) {
          // Producto con variantes
          codigoBarras?.reset();
          codigoBarras?.disable();
        }
      });
  }

  async handleImagenChange(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const archivo = input.files?.[0];

    if (!archivo) {
      return;
    }

    if (
      archivo.type === 'image/heic' ||
      archivo.type === 'image/heif' ||
      /\.(heic|heif)$/i.test(archivo.name)
    ) {
      this.toastr.warning(
        'El formato HEIC no está soportado. Convertí la imagen a JPG o PNG.',
        'Formato no válido',
      );
      input.value = '';
      return;
    }

    if (
      archivo.type &&
      !['image/jpeg', 'image/jpg', 'image/png'].includes(
        archivo.type.toLowerCase(),
      )
    ) {
      this.toastr.warning('La imagen debe ser JPG o PNG', 'Imagen no válida');
      input.value = '';
      return;
    }

    // Controla que el archivo no supere el tamaño máximo permitido
    if (archivo.size > environment.maxImagenMb * 1024 * 1024) {
      this.toastr.warning(
        `La imagen no puede superar los ${environment.maxImagenMb} MB`,
        'Imagen demasiado grande',
      );
      input.value = '';
      return;
    }

    this.optimizando = true;

    try {
      const optimizada = await this.imageService.optimizar(archivo);
      this.liberarPreview();

      this.imagenSeleccionada = optimizada;
      this.formProducto.get('imagen')?.setValue(optimizada.name);
      this.previewImagen = URL.createObjectURL(optimizada);

      this.formProducto.get('imagen')?.markAsTouched();
    } catch {
      this.toastr.error('No se pudo optimizar la imagen', 'Error');
      input.value = '';
    } finally {
      this.optimizando = false;
    }
  }

  private liberarPreview(): void {
    if (this.previewImagen?.startsWith('blob:')) {
      URL.revokeObjectURL(this.previewImagen);
    }
    this.previewImagen = null;
  }

  quitarImagen(event: Event): void {
    event.stopPropagation();

    // Cancelar la nueva imagen seleccionada
    this.imagenSeleccionada = null;

    // Volver a mostrar la imagen original
    this.liberarPreview();
    this.previewImagen = this.imagenOriginal;

    // Restaurar el valor original del formulario
    this.formProducto.get('imagen')?.setValue(this.imagenOriginal);

    // Limpiar el input file
    if (this.inputImagen) {
      this.inputImagen.nativeElement.value = '';
    }
  }

  cerrarModal(): void {
    this.resetearFormulario();
    this.cerrar.emit();
  }

  ngOnDestroy(): void {
    this.liberarPreview();
  }

  detenerPropagacion(evento: MouseEvent): void {
    evento.stopPropagation();
  }
}
