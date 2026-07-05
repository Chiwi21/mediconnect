# Handoff — Lo que la Estudiante 1 (Infraestructura/Seguridad) necesita saber

Este documento resume el estado actual del Patient Service y Medical Service para que puedas
construir el API Gateway, el Auth Service y el Emergency Service sin tener que leer todo el
código fuente primero. Cualquier duda puntual, aquí tienes la referencia rápida.

---

## 1. Servicios ya construidos y probados

| Servicio | Puerto | Base de datos | Estado |
|---|---|---|---|
| `patient-service` | 8081 | PostgreSQL `mediconnect_patients` | Probado end-to-end (CRUD completo) |
| `medical-service` | 8082 | PostgreSQL `mediconnect_medical` | Probado end-to-end (CRUD + evento Kafka) |

Ambos están **sin seguridad** todavía (ningún endpoint pide token). Cuando tengas el Auth Service
listo, avísame para agregar la validación de JWT en sus filtros — no hace falta que lo agregues tú
directamente en mi código, mejor coordinamos ese cambio juntos para no pisarnos.

## 2. Endpoints disponibles (para que el Gateway los enrute)

### Patient Service — base `/api/v1/patients`
```
GET    /api/v1/patients          -> listar todos
GET    /api/v1/patients/{id}     -> obtener uno
POST   /api/v1/patients          -> crear
PUT    /api/v1/patients/{id}     -> actualizar
DELETE /api/v1/patients/{id}     -> eliminar
```

### Medical Service — base `/api/v1/doctors` y `/api/v1/appointments`
```
GET    /api/v1/doctors                    -> listar medicos
GET    /api/v1/doctors/{id}
POST   /api/v1/doctors
PUT    /api/v1/doctors/{id}
DELETE /api/v1/doctors/{id}

GET    /api/v1/appointments                     -> listar citas
GET    /api/v1/appointments/{id}
POST   /api/v1/appointments                     -> crea la cita Y publica evento Kafka
PATCH  /api/v1/appointments/{id}/status?status=X -> X: SCHEDULED|CONFIRMED|COMPLETED|CANCELLED
DELETE /api/v1/appointments/{id}
```

Documentación interactiva completa (Swagger) mientras cada servicio esté corriendo:
- `http://localhost:8081/swagger-ui.html`
- `http://localhost:8082/swagger-ui.html`

## 3. El evento de Kafka que publica Medical Service

Cuando se crea una cita (`POST /api/v1/appointments`), se publica automaticamente en el topic:

```
appointment-created-event
```

Payload (JSON):
```json
{
  "appointmentId": 1,
  "patientId": 1,
  "doctorId": 1,
  "scheduledAt": "2026-08-15T10:30:00",
  "status": "SCHEDULED",
  "emittedAt": "2026-07-01T16:04:04"
}
```

**Esto es lo que tu Emergency Service / Speed Layer probablemente quiera consumir** (o un topic
similar que tú definas para alertas de emergencia). Si necesitas que Medical Service también
publique un evento distinto (ej. `emergency-triggered-event`), dime y lo agregamos — o si prefieres
publicarlo tú desde tu propio servicio, también funciona, ya que Kafka no obliga a que sea el
mismo microservicio quien publique todo.

## 4. Variables de entorno que ya usan mis servicios (para tu Docker Compose real)

Ahora mismo pruebo todo con un `docker-compose.local-test.yml` casero (incluido en este paquete),
pero cuando armes el Docker Compose oficial del proyecto completo, mis dos servicios ya están
preparados para leer estas variables de entorno (no hay que tocar código, solo pasarlas):

```yaml
# patient-service
DB_HOST: postgres          # nombre del servicio de Postgres en tu compose
DB_PORT: 5432
DB_NAME: mediconnect_patients
DB_USER: mediconnect
DB_PASSWORD: mediconnect

# medical-service
DB_HOST: postgres
DB_PORT: 5432
DB_NAME: mediconnect_medical
DB_USER: mediconnect
DB_PASSWORD: mediconnect
KAFKA_BOOTSTRAP_SERVERS: kafka:29092   # o el nombre que le des al servicio de Kafka
```

Si usas nombres de servicio distintos en tu `docker-compose.yml` (por ejemplo `db` en vez de
`postgres`), solo ajusta el valor de `DB_HOST`/`KAFKA_BOOTSTRAP_SERVERS` al armar el compose, no
hace falta tocar el código Java.

## 5. Dockerfiles ya listos

Ambos servicios (`patient-service/Dockerfile` y `medical-service/Dockerfile`) ya están armados
como build multi-stage y exponen sus puertos (8081 y 8082) con `HEALTHCHECK` sobre
`/actuator/health`. Puedes referenciarlos directo en tu `docker-compose.yml` con:

```yaml
patient-service:
  build: ./patient-service
  ports:
    - "8081:8081"
  environment:
    DB_HOST: postgres
    # ...resto de variables de la seccion 4
  depends_on:
    - postgres

medical-service:
  build: ./medical-service
  ports:
    - "8082:8082"
  environment:
    DB_HOST: postgres
    KAFKA_BOOTSTRAP_SERVERS: kafka:29092
    # ...resto de variables
  depends_on:
    - postgres
    - kafka
```

## 6. Sobre la seguridad (JWT) — coordinación necesaria

Cuando tengas el Auth Service funcionando, para que mis endpoints queden protegidos vamos a
necesitar:

1. Que me pases el **formato del JWT** que emites (qué claims incluye: `sub`, `roles`, `exp`, etc.)
   y la clave/algoritmo usado para firmarlo (o el endpoint JWKS si usas RS256).
2. Yo agrego `spring-boot-starter-oauth2-resource-server` a mis dos `pom.xml` y configuro cada
   servicio como *resource server*, validando el token que reciban — pero **solo delegado por el
   Gateway**, es decir: mis microservicios seguirán confiando en que el Gateway ya validó el
   token antes de reenviar la petición (patrón común: el Gateway valida y opcionalmente reenvía
   el usuario/roles en un header interno, y cada microservicio hace una verificación ligera o
   directamente confía en la red interna).

Avísame cuando tengas el Auth Service andando y ajustamos esto juntos — no es necesario que lo
hagas tú directamente en mi código.

## 7. Frontend (para contexto, no es tu responsabilidad)

El Frontend Angular ya consume ambos servicios directamente (`localhost:8081` y `localhost:8082`)
mientras no existe el Gateway. Cuando tu Gateway esté listo, el cambio de mi lado es mínimo: solo
actualizar `src/environments/environment.ts` para que ambas URLs (`patientApiUrl` y
`medicalApiUrl`) apunten al puerto del Gateway en vez de directo a cada microservicio — y borrar
la configuración de CORS temporal que tengo en `CorsConfig.java` de ambos servicios (esa
configuración era solo un parche mientras no había Gateway; el CORS real debería vivir centralizado
ahí).
