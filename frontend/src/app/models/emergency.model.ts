export type Severity = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export interface EmergencyEventRequest {
  patientId: number;
  description: string;
  severity: Severity;
  latitude?: number;
  longitude?: number;
  sourceChannel: string;
}

export interface EmergencyEvent {
  id?: string;
  patientId: number;
  description: string;
  severity: Severity;
  flaggedAsCritical: boolean;
  reportedAt: string;
  latitude?: number;
  longitude?: number;
  sourceChannel: string;
  processedInBatch: boolean;
}

export interface IncidentReport {
  id?: string;
  generatedAt: string;
  periodStart: string;
  periodEnd: string;
  totalEvents: number;
  countBySeverity: Record<Severity, number>;
  criticalEventsCount: number;
}
