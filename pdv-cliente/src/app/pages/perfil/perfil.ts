import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
// Models
import { UsuarioResponse } from '../../models/Usuario';
// Services
import { Auth } from '../../core/services/auth';

@Component({
  selector: 'app-perfil',
  imports: [CommonModule],
  templateUrl: './perfil.html',
  styleUrl: './perfil.css',
})
export class Perfil implements OnInit {
  usuario!: UsuarioResponse;
  idUsuario!: number;
  nombre!: string;
  apellido!: string;
  username!: string;
  activo!: boolean;
  rol!: string;

  constructor(private authService: Auth) {}

  ngOnInit() {
    const usuario = this.authService.getUserLogued();
    if (usuario) {
      this.usuario = usuario;
      this.cargarUsuario();
    }
  }

  private cargarUsuario() {
    this.idUsuario = this.usuario.idUsuario || 0;
    this.nombre = this.usuario.nombre || '';
    this.apellido = this.usuario.apellido || '';
    this.username = this.usuario.username || '';
    this.activo = this.usuario.activo || false;
    this.rol =
      this.usuario.rol.charAt(0).toUpperCase() +
        this.usuario.rol.slice(1).toLowerCase() || '';
  }

  getInitials(name: string, surname: string): string {
    const nameInitial = name?.trim().charAt(0).toUpperCase() || '';
    const surnameInitial = surname?.trim().charAt(0).toUpperCase() || '';
    return nameInitial + surnameInitial;
  }

  formatearIdRegistro(id: number): string {
    return `ID-${id.toString().padStart(3, '0')}`;
  }
}
