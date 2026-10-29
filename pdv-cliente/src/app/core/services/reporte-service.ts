import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { Observable } from 'rxjs';
import { RankingResponse, ReporteVentasResponse } from '../../models/Reporte';
import { AlertasStock, StockResponse } from '../../models/Stock';
@Injectable({
  providedIn: 'root',
})
export class ReporteService {
  private hostBase!: string;

  constructor(private http: HttpClient) {
    this.hostBase = environment.apiUrl + '/reportes/';
  }

  consultarVentasDia(fecha: string): Observable<ReporteVentasResponse> {
    const params = new HttpParams().set('fecha', fecha);

    return this.http.get<ReporteVentasResponse>(`${this.hostBase}ventas-dia`, {
      params,
    });
  }

  consultarRankingProductos(periodo: string): Observable<RankingResponse> {
    const params = new HttpParams().set('periodo', periodo);

    return this.http.get<RankingResponse>(`${this.hostBase}ranking-productos`, {
      params,
    });
  }

  consultarAlertasStock(): Observable<StockResponse[]> {
    return this.http.get<StockResponse[]>(`${this.hostBase}alertas-stock`);
  }

  consultarCantidadAlertas(): Observable<AlertasStock> {
    return this.http.get<AlertasStock>(`${this.hostBase}cantidad-alertas`);
  }
}
