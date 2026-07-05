import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Patient } from '../../models/patient.model';
import { PatientService } from '../../services/patient.service';

/**
 * Componente que lista los pacientes registrados consumiendo el
 * PatientService. Usa signal() en vez de propiedades planas porque este
 * proyecto corre en modo Zoneless (Angular 20+): sin Zone.js, Angular solo
 * repinta la vista cuando detecta cambios en un signal, no en una
 * asignacion normal dentro de un callback asincrono (ej. subscribe()).
 */
@Component({
  selector: 'app-patient-list',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './patient-list.component.html'
})
export class PatientListComponent implements OnInit {

  patients = signal<Patient[]>([]);
  loading = signal(false);
  errorMessage = signal<string | null>(null);

  constructor(private patientService: PatientService) {}

  ngOnInit(): void {
    this.loadPatients();
  }

  loadPatients(): void {
    this.loading.set(true);
    this.errorMessage.set(null);

    this.patientService.getAll().subscribe({
      next: (data) => {
        this.patients.set(data);
        this.loading.set(false);
      },
      error: (err) => {
        this.errorMessage.set(err.message);
        this.loading.set(false);
      }
    });
  }

  deletePatient(id?: number): void {
    if (!id) {
      return;
    }
    if (!confirm('¿Confirma que desea eliminar este paciente?')) {
      return;
    }
    this.patientService.delete(id).subscribe({
      next: () => this.loadPatients(),
      error: (err) => this.errorMessage.set(err.message)
    });
  }
}
