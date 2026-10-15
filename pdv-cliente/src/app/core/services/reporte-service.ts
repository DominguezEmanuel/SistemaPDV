import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { Observable } from 'rxjs';
import { ReporteVentasResponse } from '../../models/Reporte';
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
}
