import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { EmergencyService } from '../../services/emergency.service';
import { EmergencyEvent, Severity } from '../../models/emergency.model';

/**
 * Panel de emergencias: permite reportar un nuevo evento (que dispara el
 * Speed Layer del Emergency Service) y lista los eventos ya marcados
 * como criticos por Kafka Streams.
 */
@Component({
  selector: 'app-emergency-panel',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './emergency-panel.component.html'
})
export class EmergencyPanelComponent implements OnInit {

  // Formulario de reporte
  patientId: number | null = null;
  description = '';
  severity: Severity = 'MEDIUM';
  sourceChannel = 'MOBILE_APP';

  submitting = signal(false);
  submitMessage = signal<string | null>(null);
  submitError = signal<string | null>(null);

  // Listado de eventos criticos
  criticalEvents = signal<EmergencyEvent[]>([]);
  loading = signal(false);
  loadError = signal<string | null>(null);

  constructor(private emergencyService: EmergencyService) {}

  ngOnInit(): void {
    this.loadCriticalEvents();
  }

  loadCriticalEvents(): void {
    this.loading.set(true);
    this.loadError.set(null);

    this.emergencyService.getCritical().subscribe({
      next: (events) => {
        this.criticalEvents.set(events);
        this.loading.set(false);
      },
      error: (err) => {
        this.loadError.set(err.message);
        this.loading.set(false);
      }
    });
  }

  onSubmit(): void {
    if (!this.patientId) {
      return;
    }

    this.submitting.set(true);
    this.submitMessage.set(null);
    this.submitError.set(null);

    this.emergencyService.reportEmergency({
      patientId: this.patientId,
      description: this.description,
      severity: this.severity,
      sourceChannel: this.sourceChannel
    }).subscribe({
      next: (response) => {
        this.submitMessage.set(`Evento encolado correctamente (id: ${response.eventId}).`);
        this.submitting.set(false);
        this.description = '';
        // Refresca la lista de criticos por si esta emergencia (o una
        // anterior reciente del mismo paciente) disparo una alerta.
        this.loadCriticalEvents();
      },
      error: (err) => {
        this.submitError.set(err.message);
        this.submitting.set(false);
      }
    });
  }

  severityBadgeClasses(severity: Severity): string {
    switch (severity) {
      case 'CRITICAL':
        return 'bg-red-100 text-red-700';
      case 'HIGH':
        return 'bg-orange-100 text-orange-700';
      case 'MEDIUM':
        return 'bg-amber-100 text-amber-700';
      case 'LOW':
      default:
        return 'bg-slate-100 text-slate-700';
    }
  }
}
