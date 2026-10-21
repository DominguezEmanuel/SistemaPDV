import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environment/environment';
import { UsuarioRequest, UsuarioResponse } from '../../models/Usuario';
import { Observable } from 'rxjs';

@Injectable({
  providedIn: 'root',
})
export class UsuarioService {
  private hostBase!: string;

  constructor(private http: HttpClient) {
    this.hostBase = environment.apiUrl + '/usuarios/';
  }

  obtenerUsuarios(): Observable<UsuarioResponse[]> {
    return this.http.get<UsuarioResponse[]>(`${this.hostBase}`);
  }

  cambiarEstadoUsuario(
    idUsuario: number,
    activo: boolean,
  ): Observable<UsuarioResponse> {
    const params = { activo: activo };

    return this.http.patch<UsuarioResponse>(
      `${this.hostBase}estado/${idUsuario}`,
      {},
      { params },
    );
  }

  crearUsuario(request: UsuarioRequest): Observable<UsuarioResponse> {
    return this.http.post<UsuarioResponse>(`${this.hostBase}`, request);
  }
}
