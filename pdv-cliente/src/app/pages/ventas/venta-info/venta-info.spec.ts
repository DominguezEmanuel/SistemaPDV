import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ToastrService } from 'ngx-toastr';

import { VentaResponse } from '../../../models/Venta';
import { PrintService } from '../../../core/services/print-service';
import { VentaInfo } from './venta-info';

// [EXPORTAR COMO PDF] Pruebas unitarias de la interfaz de exportación a PDF.
describe('VentaInfo - exportarPdf', () => {
  const venta: VentaResponse = {
    idVenta: 123,
    fechaHora: '30/12 - 10:30 a. m.',
    subtotal: 1000,
    descuento: 0,
    total: 1000,
    estado: 'COMPLETADA',
    detalles: [],
    pagos: [{ idPago: 1, medioPago: 'EFECTIVO', importe: 1000 }],
  };

  const rutaPdf =
    'C:\\Users\\cajero\\Downloads\\SistemaPDV\\Comprobante_V-000123.pdf';

  let fixture: ComponentFixture<VentaInfo>;
  let componente: VentaInfo;
  let printService: jasmine.SpyObj<PrintService>;
  let toastr: jasmine.SpyObj<ToastrService>;

  beforeEach(async () => {
    printService = jasmine.createSpyObj<PrintService>('PrintService', [
      'exportarPdf',
      'imprimir',
    ]);
    toastr = jasmine.createSpyObj<ToastrService>('ToastrService', [
      'success',
      'error',
    ]);

    await TestBed.configureTestingModule({
      imports: [VentaInfo],
      providers: [
        { provide: PrintService, useValue: printService },
        { provide: ToastrService, useValue: toastr },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(VentaInfo);
    componente = fixture.componentInstance;
    componente.venta = venta;
    componente.visible = true;
    fixture.detectChanges();
  });

  it('muestra el botón «Exportar como PDF» habilitado', () => {
    const boton = fixture.nativeElement.querySelector(
      '.btn-exportar-pdf',
    ) as HTMLButtonElement;

    expect(boton).not.toBeNull();
    expect(boton.textContent).toContain('Exportar como PDF');
    expect(boton.disabled).toBeFalse();
  });

  it('exporta, mantiene el modal abierto y muestra la ruta guardada', async () => {
    const cerrarSpy = spyOn(componente.cerrar, 'emit');
    printService.exportarPdf.and.resolveTo({
      ruta: rutaPdf,
      nombreArchivo: 'Comprobante_V-000123.pdf',
    });

    await componente.exportarPdf();
    fixture.detectChanges();

    expect(printService.exportarPdf).toHaveBeenCalledOnceWith(venta);
    expect(componente.rutaPdfExportado).toBe(rutaPdf);
    expect(componente.exportandoPdf).toBeFalse();
    expect(cerrarSpy).not.toHaveBeenCalled();
    expect(toastr.success).toHaveBeenCalledWith(
      `PDF guardado en ${rutaPdf}`,
      'PDF exportado',
    );

    const confirmacion = fixture.nativeElement.querySelector(
      '.ov-pdf-confirmacion',
    ) as HTMLElement;
    expect(confirmacion).not.toBeNull();
    expect(confirmacion.textContent).toContain(rutaPdf);
  });

  it('muestra el error y permite reintentar cuando falla la exportación', async () => {
    const cerrarSpy = spyOn(componente.cerrar, 'emit');
    printService.exportarPdf.and.rejectWith(
      new Error('No se pudo guardar el PDF en la carpeta de Descargas.'),
    );

    await componente.exportarPdf();
    fixture.detectChanges();

    expect(componente.rutaPdfExportado).toBeNull();
    expect(componente.exportandoPdf).toBeFalse();
    expect(cerrarSpy).not.toHaveBeenCalled();
    expect(toastr.error).toHaveBeenCalledWith(
      'No se pudo guardar el PDF en la carpeta de Descargas.',
      'Error al exportar PDF',
    );

    const boton = fixture.nativeElement.querySelector(
      '.btn-exportar-pdf',
    ) as HTMLButtonElement;
    expect(boton.disabled).toBeFalse();
  });

  it('deshabilita las acciones mientras se exporta el PDF', async () => {
    let resolver!: (valor: {
      ruta: string;
      nombreArchivo: string;
    }) => void;
    printService.exportarPdf.and.returnValue(
      new Promise((resolve) => {
        resolver = resolve;
      }),
    );

    const exportacion = componente.exportarPdf();
    fixture.detectChanges();

    expect(componente.exportandoPdf).toBeTrue();
    const botonExportar = fixture.nativeElement.querySelector(
      '.btn-exportar-pdf',
    ) as HTMLButtonElement;
    const botonImprimir = fixture.nativeElement.querySelector(
      '.btn-imprimir-comprobante',
    ) as HTMLButtonElement;
    expect(botonExportar.disabled).toBeTrue();
    expect(botonImprimir.disabled).toBeTrue();

    resolver({ ruta: rutaPdf, nombreArchivo: 'Comprobante_V-000123.pdf' });
    await exportacion;
    fixture.detectChanges();

    expect(componente.exportandoPdf).toBeFalse();
    expect(botonExportar.disabled).toBeFalse();
    expect(botonImprimir.disabled).toBeFalse();
  });

  it('no muestra confirmación si el modal se cierra durante la exportación', async () => {
    let resolver!: (valor: {
      ruta: string;
      nombreArchivo: string;
    }) => void;
    printService.exportarPdf.and.returnValue(
      new Promise((resolve) => {
        resolver = resolve;
      }),
    );

    const exportacion = componente.exportarPdf();
    componente.cerrarModal();
    fixture.componentRef.setInput('visible', false);
    fixture.componentRef.setInput('venta', null);
    fixture.detectChanges();

    resolver({ ruta: rutaPdf, nombreArchivo: 'Comprobante_V-000123.pdf' });
    await exportacion;
    fixture.detectChanges();

    expect(componente.rutaPdfExportado).toBeNull();
    expect(
      fixture.nativeElement.querySelector('.ov-pdf-confirmacion'),
    ).toBeNull();
    expect(toastr.success).toHaveBeenCalled();
  });

  it('limpia la confirmación cuando cambia la venta del modal', () => {
    componente.rutaPdfExportado = rutaPdf;

    fixture.componentRef.setInput('venta', { ...venta, idVenta: 124 });
    fixture.detectChanges();

    expect(componente.rutaPdfExportado).toBeNull();
  });

  it('no exporta si ya hay una impresión en curso', async () => {
    componente.imprimiendo = true;

    await componente.exportarPdf();

    expect(printService.exportarPdf).not.toHaveBeenCalled();
  });

  it('limpia la ruta de confirmación al cerrar el modal', () => {
    const cerrarSpy = spyOn(componente.cerrar, 'emit');
    componente.rutaPdfExportado = rutaPdf;

    componente.cerrarModal();

    expect(componente.rutaPdfExportado).toBeNull();
    expect(cerrarSpy).toHaveBeenCalled();
  });
});
