export const environment = {
  production: false,
  // Todo pasa ahora por el API Gateway, no directo a los microservicios.
  // El Gateway enruta /auth -> auth-service, /patients -> patient-service,
  // /doctors y /appointments -> medical-service, /emergencies -> emergency-service.
  apiUrl: 'http://localhost:8080/api/v1'
};
