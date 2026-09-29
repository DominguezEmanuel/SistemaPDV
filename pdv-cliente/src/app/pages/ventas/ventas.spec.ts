import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { ToastrService } from 'ngx-toastr';

import { Ventas } from './ventas';
import { VentaService } from '../../core/services/venta-service';
import { CanalService } from '../../core/services/canal-service';
import { Auth } from '../../core/services/auth';

describe('Ventas', () => {
  let component: Ventas;
  let fixture: ComponentFixture<Ventas>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Ventas],
      providers: [
        {
          provide: VentaService,
          useValue: { obtenerVarianteParaVenta: () => of(null) },
        },
        { provide: CanalService, useValue: { obtenerCanales: () => of([]) } },
        {
          provide: ToastrService,
          useValue: { error: jasmine.createSpy(), info: jasmine.createSpy() },
        },
        { provide: Auth, useValue: { getUserLogued: () => null } },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Ventas);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('calcula el vuelto cuando el pago es en efectivo', () => {
    component.totalVenta = 1200;
    component.seleccionarMedioPago('EFECTIVO');
    component.actualizarMontoEfectivo(1500);

    expect(component.montoRecibido).toBe(1500);
    expect(component.vuelto).toBe(300);
    expect(component.saldoPendiente).toBe(0);
  });

  it('toma el total como recibido cuando el pago es por transferencia', () => {
    component.totalVenta = 1200;
    component.seleccionarMedioPago('TRANSFERENCIA');

    expect(component.montoRecibido).toBe(1200);
    expect(component.vuelto).toBe(0);
  });

  it('suma efectivo y transferencia y calcula el vuelto del pago combinado', () => {
    component.totalVenta = 1200;
    component.seleccionarMedioPago('AMBOS');
    component.actualizarMontoEfectivo(500);
    component.actualizarMontoTransferencia(800);

    expect(component.montoRecibido).toBe(1300);
    expect(component.vuelto).toBe(100);
    expect(component.saldoPendiente).toBe(0);
  });

  it('muestra el importe faltante como saldo pendiente', () => {
    component.totalVenta = 1200;
    component.seleccionarMedioPago('AMBOS');
    component.actualizarMontoEfectivo(300);
    component.actualizarMontoTransferencia(700);

    expect(component.montoRecibido).toBe(1000);
    expect(component.vuelto).toBe(0);
    expect(component.saldoPendiente).toBe(200);
  });

  it('reinicia los datos de la venta y conserva el canal seleccionado al cancelar', () => {
    component.idCanalVenta = 3;
    component.carrito = [
      {
        idVariante: 1,
        nombreVariante: 'Talle M',
        idProducto: 1,
        nombreProducto: 'Remera',
        codigoBarras: '123',
        codigoInterno: 'R-1',
        precioMinorista: 1200,
        precioMayorista: 1000,
        stockDisponible: 5,
        cantidad: 2,
      },
    ];
    component.contador = 2;
    component.subtotalVenta = 2400;
    component.totalVenta = 2200;
    component.descuento = 200;
    component.venta = {} as never;
    component.medioPago = 'AMBOS';
    component.descuentoMayorATotal = true;
    component.descuentoMenorACero = true;
    component.montoEfectivo = 1000;
    component.montoTransferencia = 1000;
    component.montoRecibido = 2000;
    component.vuelto = 0;
    component.saldoPendiente = 200;
    component.busquedaControl.setValue('123');

    component.cancelarVenta();

    expect(component.carrito).toEqual([]);
    expect(component.contador).toBe(0);
    expect(component.subtotalVenta).toBe(0);
    expect(component.totalVenta).toBe(0);
    expect(component.descuento).toBe(0);
    expect(component.venta).toBeNull();
    expect(component.medioPago).toBe('');
    expect(component.descuentoMayorATotal).toBeFalse();
    expect(component.descuentoMenorACero).toBeFalse();
    expect(component.montoEfectivo).toBe(0);
    expect(component.montoTransferencia).toBe(0);
    expect(component.montoRecibido).toBe(0);
    expect(component.vuelto).toBe(0);
    expect(component.saldoPendiente).toBe(0);
    expect(component.busquedaControl.value).toBe('');
    expect(component.idCanalVenta).toBe(3);
  });
});
