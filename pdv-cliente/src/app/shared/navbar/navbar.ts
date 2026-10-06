import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { Router } from '@angular/router';
// Models
import { UsuarioResponse } from '../../models/Usuario';
// Services
import { Auth } from '../../core/services/auth';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, CommonModule, RouterLinkActive],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
})
export class Navbar implements OnInit {
  // Variables del componente
  usuario: UsuarioResponse | null = null;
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
      this.loadUserData();
    }
  }

  loadUserData() {
    if (!this.usuario) {
      return;
    }

    this.nombre = this.usuario.nombre;
    this.apellido = this.usuario.apellido;
    this.username = this.usuario.username;
    this.activo = this.usuario.activo;
    this.rol = this.usuario.rol;
  }

  logout() {
    this.authService.logout();
  }

  getInitials(name: string, surname: string): string {
    const nameInitial = name?.trim().charAt(0).toUpperCase() || '';
    const surnameInitial = surname?.trim().charAt(0).toUpperCase() || '';
    return nameInitial + surnameInitial;
  }
}
