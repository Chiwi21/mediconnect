import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { EmergencyEvent, EmergencyEventRequest, IncidentReport } from '../models/emergency.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class EmergencyService {

  private readonly baseUrl = `${environment.apiUrl}/emergencies`;

  constructor(private http: HttpClient) {}

  reportEmergency(request: EmergencyEventRequest): Observable<{ eventId: string; status: string }> {
    return this.http
      .post<{ eventId: string; status: string }>(this.baseUrl, request)
      .pipe(catchError(this.handleError));
  }

  getAll(): Observable<EmergencyEvent[]> {
    return this.http.get<EmergencyEvent[]>(this.baseUrl).pipe(catchError(this.handleError));
  }

  getByPatient(patientId: number): Observable<EmergencyEvent[]> {
    return this.http
      .get<EmergencyEvent[]>(`${this.baseUrl}/patient/${patientId}`)
      .pipe(catchError(this.handleError));
  }

  getCritical(): Observable<EmergencyEvent[]> {
    return this.http.get<EmergencyEvent[]>(`${this.baseUrl}/critical`).pipe(catchError(this.handleError));
  }

  getReports(): Observable<IncidentReport[]> {
    return this.http.get<IncidentReport[]>(`${this.baseUrl}/reports`).pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    const message = error.error?.message ?? 'Ocurrio un error al comunicarse con el servicio de emergencias.';
    console.error('EmergencyService error:', error);
    return throwError(() => new Error(message));
  }
}
