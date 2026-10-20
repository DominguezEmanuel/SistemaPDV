import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { Observable } from 'rxjs';
import { DashboardVentas } from '../../models/Dashboard';

@Injectable({
  providedIn: 'root',
})
export class DashboardService {
  private hostBase!: string;

  constructor(private http: HttpClient) {
    this.hostBase = environment.apiUrl + '/dashboard/';
  }

  obtenerVentasDiarias(): Observable<DashboardVentas> {
    return this.http.get<DashboardVentas>(`${this.hostBase}ventas-diarias`);
  }
}
