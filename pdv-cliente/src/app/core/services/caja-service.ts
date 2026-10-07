import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { Observable } from 'rxjs';
import { CajaResponse } from '../../models/Caja';
@Injectable({
  providedIn: 'root',
})
export class CajaService {
  private hostBase!: string;

  constructor(private http: HttpClient) {
    this.hostBase = environment.apiUrl + '/cajas/';
  }

  abrirCaja(montoInicial: number): Observable<CajaResponse> {
    const params = new HttpParams().set('montoInicial', montoInicial);
    return this.http.post<CajaResponse>(`${this.hostBase}apertura`, { params });
  }
}
