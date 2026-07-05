export type UserRole = 'ADMIN' | 'DOCTOR' | 'PATIENT';

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
  role: UserRole;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  email: string;
  role: UserRole;
  expiresInMs: number;
}
