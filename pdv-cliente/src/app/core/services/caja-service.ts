import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { Observable, of, throwError, catchError } from 'rxjs';
import {
  CajaResponse,
  AperturaCajaRequest,
  CierreCajaRequest,
} from '../../models/Caja';
@Injectable({
  providedIn: 'root',
})
export class CajaService {
  private hostBase!: string;
  private cajaActual: CajaResponse | null = null;

  constructor(private http: HttpClient) {
    this.hostBase = environment.apiUrl + '/cajas/';
  }

  abrirCaja(request: AperturaCajaRequest): Observable<CajaResponse> {
    return this.http.post<CajaResponse>(`${this.hostBase}abrir`, request);
  }

  cerrarCaja(request: CierreCajaRequest): Observable<CajaResponse> {
    return this.http.put<CajaResponse>(`${this.hostBase}cerrar`, request);
  }

  obtenerCajaAbierta(): Observable<CajaResponse | null> {
    return this.http.get<CajaResponse>(`${this.hostBase}abierta`).pipe(
      catchError((error: HttpErrorResponse) => {
        if (error.status === 404) {
          return of(null);
        }

        return throwError(() => error);
      }),
    );
  }

  obtenerHistorial(): Observable<CajaResponse[]> {
    return this.http.get<CajaResponse[]>(`${this.hostBase}historial`);
  }

  obtenerCajaActual(): CajaResponse | null {
    return this.cajaActual;
  }
}
