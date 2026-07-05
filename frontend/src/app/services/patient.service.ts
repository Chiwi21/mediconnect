import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { Patient } from '../models/patient.model';
import { environment } from '../../environments/environment';

/**
 * Servicio encargado de consumir el endpoint /patients del Patient Service,
 * siempre a traves del API Gateway (nunca directo al microservicio) para
 * que el balanceo de carga y el enrutamiento centralizado apliquen.
 */
@Injectable({
  providedIn: 'root'
})
export class PatientService {

  private readonly baseUrl = `${environment.apiUrl}/patients`;

  constructor(private http: HttpClient) {}

  getAll(): Observable<Patient[]> {
    return this.http.get<Patient[]>(this.baseUrl).pipe(catchError(this.handleError));
  }

  getById(id: number): Observable<Patient> {
    return this.http.get<Patient>(`${this.baseUrl}/${id}`).pipe(catchError(this.handleError));
  }

  create(patient: Patient): Observable<Patient> {
    return this.http.post<Patient>(this.baseUrl, patient).pipe(catchError(this.handleError));
  }

  update(id: number, patient: Patient): Observable<Patient> {
    return this.http.put<Patient>(`${this.baseUrl}/${id}`, patient).pipe(catchError(this.handleError));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`).pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    const message = error.error?.message ?? 'Ocurrio un error al comunicarse con el servicio de pacientes.';
    console.error('PatientService error:', error);
    return throwError(() => new Error(message));
  }
}
