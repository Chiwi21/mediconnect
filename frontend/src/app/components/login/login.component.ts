import { Component, EventEmitter, Output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../auth/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './login.component.html'
})
export class LoginComponent {

  email = '';
  password = '';
  loading = signal(false);
  errorMessage = signal<string | null>(null);

  @Output() switchToRegister = new EventEmitter<void>();

  constructor(private authService: AuthService) {}

  onSubmit(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.authService.login({ email: this.email, password: this.password }).subscribe({
      next: () => {
        this.loading.set(false);
        // isAuthenticated (signal) ya quedo en true dentro de AuthService;
        // el componente padre (App) reacciona a ese cambio para mostrar
        // la aplicacion en vez del formulario de login.
      },
      error: (err) => {
        this.errorMessage.set(err.message);
        this.loading.set(false);
      }
    });
  }
}
