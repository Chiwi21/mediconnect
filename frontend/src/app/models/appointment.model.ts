/**
 * Debe coincidir exactamente con el enum AppointmentStatus del backend
 * (Medical Service, entity/AppointmentStatus.java).
 */
export type AppointmentStatus = 'SCHEDULED' | 'CONFIRMED' | 'COMPLETED' | 'CANCELLED';

export interface Appointment {
  id?: number;
  patientId: number;
  doctorId: number;
  scheduledAt: string; // formato ISO yyyy-MM-ddTHH:mm:ss
  status?: AppointmentStatus;
  reason?: string;
  createdAt?: string;
}
