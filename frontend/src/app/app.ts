import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from './auth/auth.service';
import { LoginComponent } from './components/login/login.component';
import { RegisterComponent } from './components/register/register.component';
import { HeaderComponent } from './components/header/header.component';
import { PatientListComponent } from './components/patient-list/patient-list.component';
import { AppointmentListComponent } from './components/appointment-list/appointment-list.component';
import { EmergencyPanelComponent } from './components/emergency-panel/emergency-panel.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [
    CommonModule,
    LoginComponent,
    RegisterComponent,
    HeaderComponent,
    PatientListComponent,
    AppointmentListComponent,
    EmergencyPanelComponent
  ],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {
  protected title = 'mediconnect-web';

  // Controla si se muestra el formulario de login o el de registro,
  // mientras no haya sesion activa.
  showRegister = signal(false);

  constructor(public authService: AuthService) {}

  onSwitchToRegister(): void {
    this.showRegister.set(true);
  }

  onSwitchToLogin(): void {
    this.showRegister.set(false);
  }
}
