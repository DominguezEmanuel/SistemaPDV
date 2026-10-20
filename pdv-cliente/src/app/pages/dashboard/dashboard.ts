import { AfterViewInit, Component, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
// Models
import { DashboardVentas } from '../../models/Dashboard';
import { VentaResponse, PagoResponse } from '../../models/Venta';
import {
  ReporteVentasResponse,
  RankingResponse,
  RankingProducto,
} from '../../models/Reporte';
// Services
import { DashboardService } from '../../core/services/dashboard-service';
import { ReporteService } from '../../core/services/reporte-service';
import { ToastrService } from 'ngx-toastr';
// Others
import { Chart } from 'chart.js/auto';
import { StockResponse } from '../../models/Stock';

@Component({
  selector: 'app-dashboard',
  imports: [CommonModule, RouterLink],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css',
})
export class Dashboard implements AfterViewInit, OnDestroy {
  // Estructuras/variables utilizadas en el componente
  resumenDiario: DashboardVentas | null = null;
  hoy = new Date();
  fechaCompleta = this.obtenerFechaLarga(this.hoy);
  fechaStr = this.formatearFecha(this.hoy);
  // Reporte del día de hoy
  reporteVentas: ReporteVentasResponse | null = null;
  ventas: VentaResponse[] = [];
  // Ranking
  masVendidos: RankingProducto[] | [] = [];
  // Alertas de stock
  alertas: StockResponse[] = [];
  registrosConStockBajo: number = 0;
  registrosSinStock: number = 0;
  // Gráfico
  public chart?: Chart;

  constructor(
    private dashboardService: DashboardService,
    private reporteService: ReporteService,
    private toastr: ToastrService,
  ) {}

  ngAfterViewInit(): void {
    this.obtenerVentasDiarias();
    this.obtenerVentasDia();
    this.consultarRanking();
    this.consultarAlertasStock();
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
  }

  obtenerVentasDiarias(): void {
    this.dashboardService.obtenerVentasDiarias().subscribe({
      next: (response) => {
        //console.log('Ventas últimos 7 días: ', response);
        this.resumenDiario = response;
        this.crearGrafico(response);
      },
      error: (error) => {
        this.toastr.error('Error al obtener las ventas diarias', 'Error');
      },
    });
  }

  obtenerVentasDia(fecha: string = this.fechaStr): void {
    this.fechaStr = fecha;

    this.reporteService.consultarVentasDia(fecha).subscribe({
      next: (response) => {
        //console.log('Ventas de hoy: ', response.ventas);
        this.reporteVentas = response;
        this.ventas = response.ventas;
      },
      error: (error) => {
        this.toastr.error('Error al obtener las ventas del día', 'Error');
      },
    });
  }

  consultarRanking(): void {
    const periodo = 'HOY';
    this.reporteService.consultarRankingProductos(periodo).subscribe({
      next: (response) => {
        this.masVendidos = response.masVendidos;
      },
      error: (error) => {
        this.toastr.error('Error al obtener el ranking de productos', 'Error');
      },
    });
  }

  consultarAlertasStock(): void {
    this.reporteService.consultarAlertasStock().subscribe({
      next: (response) => {
        console.log('Alertas: ', response);
        this.alertas = response;
        this.registrosConStockBajo = response.filter(
          (a) => a.estado === 'STOCK_BAJO',
        ).length;
        this.registrosSinStock = response.filter(
          (a) => a.estado === 'SIN_STOCK',
        ).length;
      },
      error: (error) => {
        this.toastr.error('Error al obtener los registros de stock', 'Error');
      },
    });
  }

  obtenerPagos(): void {
    if (this.ventas.length === 0) {
      return;
    }
  }

  private crearGrafico(resumen: DashboardVentas): void {
    this.chart?.destroy();

    const etiquetas = resumen.ventasDiarias.map((venta) =>
      this.formatearDia(venta.fecha),
    );

    const importes = resumen.ventasDiarias.map((venta) => venta.totalVentas);

    this.chart = new Chart('chart', {
      type: 'line',

      data: {
        labels: etiquetas,
        datasets: [
          {
            label: 'Ventas diarias',
            data: importes,
            borderColor: '#3e93c7',
            backgroundColor: 'rgba(28, 90, 133, 0.5)',
            borderWidth: 3,
            pointRadius: 4,
            pointHoverRadius: 6,
            pointBackgroundColor: '#3e93c7',
            fill: true,
            tension: 0.3,
          },
        ],
      },

      options: {
        responsive: true,
        maintainAspectRatio: false,

        interaction: {
          intersect: false,
          mode: 'index',
        },

        plugins: {
          legend: {
            display: false,
          },

          tooltip: {
            callbacks: {
              label: (context) =>
                `Ventas: ${this.formatearMoneda(Number(context.raw))}`,
            },
          },
        },

        scales: {
          x: {
            grid: {
              display: false,
            },
          },

          y: {
            beginAtZero: true,

            ticks: {
              callback: (valor) => this.formatearMoneda(Number(valor)),
            },
          },
        },
      },
    });
  }

  /**
   * UTILIDADES
   */
  getSaludo(): string {
    const hora = this.hoy.getHours();
    const saludo =
      hora < 12 ? 'Buen día' : hora < 20 ? 'Buenas tardes' : 'Buenas noches';
    return saludo + ', bienvenido al sistema';
  }

  capitalizar(t: string): string {
    if (!t) {
      return '';
    }
    return t.charAt(0).toUpperCase() + t.slice(1).toLowerCase();
  }

  obtenerFechaLarga(d: Date): string {
    return this.capitalizar(
      d.toLocaleDateString('es-AR', {
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      }),
    );
  }

  formatearDia(fecha: string): string {
    const [anio, mes, dia] = fecha.split('-').map(Number);
    const fechaObj = new Date(anio, mes - 1, dia);

    // Obtenemos el día de la semana abreviado (ej. "mar") y capitalizamos la primera letra
    const nombreDia = fechaObj.toLocaleDateString('es-AR', {
      weekday: 'short',
    });
    const diaCapitalizado =
      nombreDia.charAt(0).toUpperCase() + nombreDia.slice(1);

    // Aseguramos que el día y el mes tengan dos dígitos
    const diaStr = String(dia).padStart(2, '0');
    const mesStr = String(mes).padStart(2, '0');

    return `${diaCapitalizado} ${diaStr}/${mesStr}`;
  }

  // Devuelve la fecha en formato yyyy-MM-dd
  formatearFecha(d: Date): string {
    return (
      d.getFullYear() +
      '-' +
      String(d.getMonth() + 1).padStart(2, '0') +
      '-' +
      String(d.getDate()).padStart(2, '0')
    );
  }

  formatearMoneda(valor: number): string {
    if (!valor) {
      return '$0';
    }

    return valor.toLocaleString('es-AR', {
      style: 'currency',
      currency: 'ARS',
    });
  }
}
