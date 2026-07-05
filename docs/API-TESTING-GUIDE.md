# MediConnect — Pruebas end-to-end vía curl (o Postman)

Todas las peticiones pasan por el **API Gateway** (`http://localhost:8080`), nunca directo a los
microservicios, una vez que `docker compose up` esté corriendo.

## 1. Registrar un usuario (público, no requiere token)

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Admin MediConnect",
    "email": "admin@mediconnect.com",
    "password": "Admin1234!",
    "role": "ADMIN"
  }'
```

Respuesta esperada (201): un JSON con `token`, `email`, `role`, `expiresInMs`. **Guarda ese
token**, lo necesitas para todo lo demás.

## 2. Login (alternativa si el usuario ya existe)

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@mediconnect.com",
    "password": "Admin1234!"
  }'
```

## 3. Probar una ruta protegida SIN token (debe fallar con 401)

```bash
curl -i http://localhost:8080/api/v1/patients
```
Debe responder `401 Unauthorized` con un JSON explicando que falta el header `Authorization`.
Esto confirma que el Gateway está bloqueando correctamente el acceso no autenticado.

## 4. Probar la misma ruta CON token (debe funcionar)

Sustituye `<TOKEN>` por el valor recibido en el paso 1 o 2:

```bash
curl http://localhost:8080/api/v1/patients \
  -H "Authorization: Bearer <TOKEN>"
```

Debe responder `200 OK` con la lista de pacientes (vacía al inicio).

## 5. Crear un paciente (vía Gateway, con token)

```bash
curl -X POST http://localhost:8080/api/v1/patients \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "firstName": "Ana",
    "lastName": "Torres",
    "documentNumber": "1712345678",
    "birthDate": "1990-05-14",
    "email": "ana.torres@example.com",
    "phone": "0999999999",
    "bloodType": "O+"
  }'
```

## 6. Reportar una emergencia (dispara el Speed Layer)

```bash
curl -X POST http://localhost:8080/api/v1/emergencies \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "patientId": 1,
    "description": "Dolor toracico intenso",
    "severity": "CRITICAL",
    "latitude": -0.180653,
    "longitude": -78.467834,
    "sourceChannel": "MOBILE_APP"
  }'
```

Respuesta esperada (202): `{"eventId": "...", "status": "QUEUED"}`.

**Repite esta llamada 2 veces seguidas (mismo patientId, severity CRITICAL)** dentro de un
lapso de 5 minutos. Eso dispara la alerta del Speed Layer (Kafka Streams), visible en:
- Los logs del contenedor `mediconnect-emergency-service` (busca `ALERTA CRITICA detectada`)
- El topic `critical-alerts` en Kafdrop (`http://localhost:9000`)

## 7. Consultar el historial de emergencias de un paciente

```bash
curl http://localhost:8080/api/v1/emergencies/patient/1 \
  -H "Authorization: Bearer <TOKEN>"
```

## 8. Consultar los reportes del Batch Layer

El job corre automáticamente cada 5 minutos (`BATCH_FIXED_RATE_MS`). Espera ese tiempo tras
crear emergencias, luego:

```bash
curl http://localhost:8080/api/v1/emergencies/reports \
  -H "Authorization: Bearer <TOKEN>"
```

Debe devolver al menos un `IncidentReport` con `totalEvents`, `countBySeverity`, etc.

## 9. Verificar balanceo de carga entre réplicas de Patient Service

```bash
docker compose logs patient-service --tail=5 -f
```

Mientras esa consulta de logs sigue corriendo, dispara varias peticiones seguidas al paso 4 o 5
desde otra terminal. Deberías ver que las peticiones se reparten entre los **dos contenedores**
de `patient-service` (cada línea de log trae un prefijo distinto indicando el contenedor).
