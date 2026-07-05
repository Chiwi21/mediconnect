export interface Doctor {
  id?: number;
  firstName: string;
  lastName: string;
  licenseNumber: string;
  specialty: string;
  phone?: string;
  active?: boolean;
}
