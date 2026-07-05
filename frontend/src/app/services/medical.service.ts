import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { Doctor } from '../models/doctor.model';
import { Appointment, AppointmentStatus } from '../models/appointment.model';
import { environment } from '../../environments/environment';

/**
 * Servicio encargado de consumir los endpoints /doctors y /appointments del
 * Medical Service, siempre a traves del API Gateway (environment.apiUrl).
 * Se agrupan ambos recursos aqui porque pertenecen al mismo microservicio
 * backend y suelen usarse juntos (ej. al agendar una cita se necesita
 * primero la lista de medicos).
 */
@Injectable({
  providedIn: 'root'
})
export class MedicalService {

  private readonly doctorsUrl = `${environment.apiUrl}/doctors`;
  private readonly appointmentsUrl = `${environment.apiUrl}/appointments`;

  constructor(private http: HttpClient) {}

  // ---------- Doctors ----------

  getAllDoctors(): Observable<Doctor[]> {
    return this.http.get<Doctor[]>(this.doctorsUrl).pipe(catchError(this.handleError));
  }

  getDoctorById(id: number): Observable<Doctor> {
    return this.http.get<Doctor>(`${this.doctorsUrl}/${id}`).pipe(catchError(this.handleError));
  }

  createDoctor(doctor: Doctor): Observable<Doctor> {
    return this.http.post<Doctor>(this.doctorsUrl, doctor).pipe(catchError(this.handleError));
  }

  updateDoctor(id: number, doctor: Doctor): Observable<Doctor> {
    return this.http.put<Doctor>(`${this.doctorsUrl}/${id}`, doctor).pipe(catchError(this.handleError));
  }

  deleteDoctor(id: number): Observable<void> {
    return this.http.delete<void>(`${this.doctorsUrl}/${id}`).pipe(catchError(this.handleError));
  }

  // ---------- Appointments ----------

  getAllAppointments(): Observable<Appointment[]> {
    return this.http.get<Appointment[]>(this.appointmentsUrl).pipe(catchError(this.handleError));
  }

  getAppointmentById(id: number): Observable<Appointment> {
    return this.http.get<Appointment>(`${this.appointmentsUrl}/${id}`).pipe(catchError(this.handleError));
  }

  createAppointment(appointment: Appointment): Observable<Appointment> {
    return this.http.post<Appointment>(this.appointmentsUrl, appointment).pipe(catchError(this.handleError));
  }

  updateAppointmentStatus(id: number, status: AppointmentStatus): Observable<Appointment> {
    return this.http
      .patch<Appointment>(`${this.appointmentsUrl}/${id}/status`, null, { params: { status } })
      .pipe(catchError(this.handleError));
  }

  deleteAppointment(id: number): Observable<void> {
    return this.http.delete<void>(`${this.appointmentsUrl}/${id}`).pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    const message = error.error?.message ?? 'Ocurrio un error al comunicarse con el servicio medico.';
    console.error('MedicalService error:', error);
    return throwError(() => new Error(message));
  }
}
