export interface Patient {
  id?: number;
  firstName: string;
  lastName: string;
  documentNumber: string;
  birthDate: string; // formato ISO yyyy-MM-dd
  email?: string;
  phone?: string;
  bloodType?: string;
  createdAt?: string;
  updatedAt?: string;
}
