package com.mediconnect.authservice.entity;

/**
 * Roles soportados por la plataforma. Se incluyen en el JWT como "claim"
 * y el API Gateway/los microservicios pueden usarlos para autorizacion
 * de grano fino (ej. solo ADMIN puede eliminar pacientes).
 */
public enum Role {
    ADMIN,
    DOCTOR,
    PATIENT
}
