import { Injectable, signal } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, tap, throwError } from 'rxjs';
import { AuthResponse, LoginRequest, RegisterRequest } from '../models/auth.model';
import { environment } from '../../environments/environment';

const TOKEN_STORAGE_KEY = 'mediconnect_token';
const EMAIL_STORAGE_KEY = 'mediconnect_email';
const ROLE_STORAGE_KEY = 'mediconnect_role';

/**
 * Servicio central de autenticacion. Guarda el JWT en localStorage (para
 * sobrevivir recargas de pagina) y expone un signal `isAuthenticated`
 * que los componentes/guards pueden leer reactivamente.
 *
 * El token se agrega automaticamente a cada peticion saliente por
 * AuthInterceptor (interceptors/auth.interceptor.ts) - los demas
 * servicios (PatientService, MedicalService, etc.) no necesitan saber
 * nada sobre JWT.
 */
@Injectable({
  providedIn: 'root'
})
export class AuthService {

  private readonly authUrl = `${environment.apiUrl}/auth`;

  isAuthenticated = signal<boolean>(this.hasStoredToken());
  currentEmail = signal<string | null>(localStorage.getItem(EMAIL_STORAGE_KEY));
  currentRole = signal<string | null>(localStorage.getItem(ROLE_STORAGE_KEY));

  constructor(private http: HttpClient) {}

  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.authUrl}/register`, request).pipe(
      tap((response) => this.storeSession(response)),
      catchError(this.handleError)
    );
  }

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.authUrl}/login`, request).pipe(
      tap((response) => this.storeSession(response)),
      catchError(this.handleError)
    );
  }

  logout(): void {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(EMAIL_STORAGE_KEY);
    localStorage.removeItem(ROLE_STORAGE_KEY);
    this.isAuthenticated.set(false);
    this.currentEmail.set(null);
    this.currentRole.set(null);
  }

  getToken(): string | null {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  }

  private storeSession(response: AuthResponse): void {
    localStorage.setItem(TOKEN_STORAGE_KEY, response.token);
    localStorage.setItem(EMAIL_STORAGE_KEY, response.email);
    localStorage.setItem(ROLE_STORAGE_KEY, response.role);
    this.isAuthenticated.set(true);
    this.currentEmail.set(response.email);
    this.currentRole.set(response.role);
  }

  private hasStoredToken(): boolean {
    return !!localStorage.getItem(TOKEN_STORAGE_KEY);
  }

  private handleError(error: HttpErrorResponse) {
    const message = error.error?.message ?? 'Ocurrio un error al comunicarse con el servicio de autenticacion.';
    console.error('AuthService error:', error);
    return throwError(() => new Error(message));
  }
}
