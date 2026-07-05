# MediConnect — Análisis Arquitectónico

**Proyecto:** MediConnect — Plataforma de gestión de servicios médicos
**Arquitectura:** Microservicios con mensajería asíncrona, seguridad centralizada (JWT) y
componente serverless real (AWS Lambda sobre LocalStack)
**Autor:** Desarrollo individual, 100% del proyecto

---

## 1. Introducción

MediConnect adopta una arquitectura de **microservicios desacoplados**: 4 microservicios de
negocio (Auth, Patient, Medical, Emergency), 1 **API Gateway** como único punto de entrada
(síncrono, REST, con validación JWT), 1 **bus de eventos Apache Kafka** (asíncrono) que conecta
los servicios entre sí, y 1 **función serverless real** (`emergency-alert-lambda`, AWS Lambda
Java 17 sobre LocalStack) para el último eslabón del flujo de emergencias. Esta decisión responde
a la necesidad de que un sistema de salud maneje simultáneamente flujos administrativos
predecibles (citas, historiales) y flujos críticos e impredecibles (emergencias), cada uno con
requisitos de disponibilidad, latencia y costo distintos.

A continuación se justifica cómo el diseño cumple con cada criterio exigido por la rúbrica del
curso: caché, balanceo, indexación, redundancia, disponibilidad, concurrencia, latencia, costo y
proyección, y performance/escalabilidad.

---

## 2. Estrategia de Caché

**Decisión:** caché en memoria por servicio (`spring.cache.type: simple`) con abstracción lista
para migrar a Redis distribuido sin tocar la capa de servicio.

El módulo de pacientes concentra operaciones de lectura mucho más frecuentes que de escritura
(consulta de perfil, verificación de datos antes de agendar una cita). Por ello,
`PatientService.findById()` está anotado con `@Cacheable(value = "patients", key = "#id")`, y las
operaciones de actualización/eliminación invalidan la entrada correspondiente con `@CacheEvict`.

**Justificación técnica y trade-off reconocido:**
- Con `patient-service` desplegado en 2 réplicas (balanceadas por el Gateway), una caché *local*
  (en memoria de cada instancia) no es consistente entre réplicas: cada una mantiene su propia
  copia, lo que puede servir datos ligeramente desactualizados si una réplica no se entera de una
  escritura procesada por la otra.
- La abstracción `spring-boot-starter-cache` permite resolver esto cambiando una sola línea de
  configuración (`spring.cache.type: redis`) sin modificar `PatientService`, migrando a una
  caché *distribuida* compartida entre réplicas cuando el proyecto pase a un entorno con más
  de una instancia de Redis disponible.
- Se aplica invalidación por escritura (*write-through*) en vez de solo TTL, priorizando
  consistencia sobre latencia mínima — apropiado para datos clínicos donde servir información
  desactualizada tiene mayor costo que una lectura ligeramente más lenta.

---

## 3. Balanceo de Carga

**Decisión:** el API Gateway (Spring Cloud Gateway) es el único punto de entrada; el balanceo
entre réplicas de un mismo microservicio se resuelve mediante DNS round-robin de Docker Compose.

`patient-service` se despliega con `deploy.replicas: 2` en `docker-compose.yml`. Docker asigna el
**mismo nombre DNS** (`patient-service`) a ambos contenedores, y responde con IPs distintas en
cada resolución (round-robin a nivel de red). El Gateway declara su ruta simplemente como
`uri: http://patient-service:8081` — no necesita conocer cuántas instancias existen ni sus IPs
individuales; Docker reparte el tráfico de forma transparente.

**Verificado en pruebas:** con los 2 contenedores `mediconnect-patient-service-1` y `-2`
corriendo, las peticiones entrantes al Gateway hacia `/api/v1/patients` se distribuyen entre
ambos (verificable con `docker compose logs patient-service -f` mientras se generan peticiones).

**Justificación técnica:** este patrón desacopla al cliente (Frontend) de la topología interna
del sistema — no necesita saber cuántas instancias de cada servicio existen, lo cual simplifica
el escalado horizontal sin cambios en el código del cliente. Además, el Gateway centraliza la
**autenticación** (validación de JWT) antes de balancear, por lo que ninguna réplica de
`patient-service` necesita implementar lógica de seguridad propia.

---

## 4. Indexación

**PostgreSQL (3 bases de datos separadas: `mediconnect_auth`, `mediconnect_patients`,
`mediconnect_medical` — patrón *Database per Service*):**
- `users` (Auth Service): índice único en `email`, la clave de búsqueda en cada login.
- `patients`: índice único en `document_number` (búsqueda por cédula, la consulta más frecuente
  en admisión) y un índice secundario en `last_name`.
- `doctors`: índice único en `license_number` y un índice en `specialty` (listar médicos por
  especialidad, consulta frecuente al agendar).
- `appointments`: índices en `patient_id`, `doctor_id` y `scheduled_at`, ya que las consultas
  típicas son "citas de un paciente", "agenda de un médico" y "citas en un rango de fechas".

**MongoDB (`mediconnect_emergencies`):**
- Índice compuesto `{ patientId: 1, reportedAt: -1 }` sobre `emergency_events`, implementado con
  `@CompoundIndex` en la entidad `EmergencyEvent`, para recuperar rápidamente el historial de
  emergencias más reciente de un paciente — la consulta que expone
  `GET /api/v1/emergencies/patient/{id}`.
- Índice simple sobre `patientId` y sobre `reportedAt` individualmente (vía `@Indexed`), que
  soportan además las consultas del Batch Layer (`findByProcessedInBatchFalse`) y las de eventos
  críticos (`findByFlaggedAsCriticalTrue`).
- La elección de MongoDB (frente a PostgreSQL) responde a que los eventos de emergencia tienen
  estructura más variable según el canal de origen (app móvil, botón de pánico, sensor IoT,
  llamada telefónica) y llegan en ráfagas impredecibles, donde un esquema flexible es más
  adecuado que uno relacional rígido.

---

## 5. Redundancia y Disponibilidad

- **Múltiples réplicas:** `patient-service` corre con 2 réplicas *stateless* (sin sesión en
  memoria); el estado vive exclusivamente en PostgreSQL. Esto permite que si una réplica falla,
  el Gateway sigue enrutando tráfico hacia la réplica sana sin intervención manual.
- **Bases de datos por servicio:** el patrón *Database per Service* (3 bases PostgreSQL + 1
  MongoDB, cada una exclusiva de su microservicio) asegura que un fallo o saturación en una base
  de datos no colapsa la disponibilidad de los demás dominios de negocio.
- **Desacoplamiento vía Kafka:** si `emergency-alert-lambda` o el puente `KafkaAlertBridge` están
  temporalmente caídos, los mensajes del tópico `critical-alerts` permanecen en Kafka (retención
  configurable) y se procesan al recuperarse el consumidor — no se pierden alertas por una caída
  puntual del componente serverless.
- **Health checks:** los `Dockerfile` de los microservicios Spring Boot incluyen `HEALTHCHECK`
  sobre `/actuator/health`. Postgres usa además `condition: service_healthy` en
  `docker-compose.yml` para que los servicios dependientes esperen a que la base esté realmente
  lista antes de intentar conectarse, reduciendo errores de arranque en cascada.
- **Reintentos de conexión:** Kafka y MongoDB no cuentan con un healthcheck de Compose (se
  verificó en pruebas que los healthchecks basados en `mongosh`/`kafka-topics` daban falsos
  negativos por timing); en su lugar, se confía en que Spring Kafka y Spring Data MongoDB
  reintentan la conexión automáticamente si el microservicio arranca antes de que la
  infraestructura esté completamente lista, patrón verificado funcionando en las pruebas del
  proyecto.

---

## 6. Concurrencia y Latencia

El punto más crítico del sistema es evitar que un pico de eventos (alta demanda de citas o una
oleada de emergencias) sature la base de datos relacional o bloquee al usuario final.

- **Separación síncrono/asíncrono:** crear una cita es una operación síncrona y transaccional
  contra PostgreSQL (`AppointmentService.create()`), pero la publicación del evento
  `appointment-created-event` en Kafka es asíncrona (`KafkaTemplate.send(...)` no bloqueante).
- **Arquitectura Lambda (Speed + Batch Layer) en Emergency Service:** el módulo de emergencias
  implementa el patrón *Lambda Architecture* de procesamiento de datos (no confundir con la
  función *AWS Lambda* serverless, aunque comparten nombre):
  - **Speed Layer** (Kafka Streams, `EmergencyStreamTopology`): procesa cada evento de emergencia
    al vuelo, agrupando eventos `CRITICAL` por paciente en ventanas de 5 minutos. Si detecta 2 o
    más eventos críticos del mismo paciente en esa ventana, emite una alerta en tiempo real
    (segundos de latencia) al tópico `critical-alerts`.
  - **Batch Layer** (Spring Batch, `EmergencyBatchJobConfig`): corre cada 5 minutos sobre el
    historial completo en MongoDB, generando un `IncidentReport` consolidado y exacto — mayor
    latencia, pero vista completa y corregida de cualquier inconsistencia del Speed Layer.
- **Cómputo serverless para el último eslabón:** la alerta generada por el Speed Layer dispara
  (vía el puente `KafkaAlertBridge`) la invocación de **`emergency-alert-lambda`**, una función
  AWS Lambda real (Java 17, `RequestHandler`) desplegada sobre LocalStack. Al ser serverless, esta
  pieza específica del sistema no consume recursos en reposo (costo/CPU cero cuando no hay
  alertas) y cada invocación es independiente y efímera, sin necesidad de mantener un servidor
  dedicado corriendo 24/7 solo para notificaciones que ocurren de forma esporádica.
- **Transacciones cortas:** las operaciones JPA están delimitadas con `@Transactional` a nivel de
  método de servicio (no de controlador), minimizando el tiempo que una conexión de base de datos
  permanece abierta.

---

## 7. Costo y Proyección

- **Serverless para el componente de notificación de emergencias:** `emergency-alert-lambda`
  implica, en un despliegue real sobre AWS, pago por invocación/tiempo de ejecución — sin
  necesidad de mantener un servidor encendido 24/7 dimensionado para un pico de notificaciones que
  puede no ocurrir en horas de baja actividad. En este proyecto se emula con **LocalStack** para
  evitar costo real en la nube durante el desarrollo/evaluación académica, manteniendo el mismo
  modelo de programación que se usaría en producción.
- **Contenedores para el core del negocio:** Auth, Patient, Medical y Emergency Service tienen un
  patrón de tráfico más predecible (autenticación, consultas administrativas, incluso el
  procesamiento continuo de streams), por lo que un modelo de contenedores con réplicas fijas
  resulta más económico y predecible que ejecutar cada request como una función serverless
  individual — además de evitar el *cold start* de Lambda en operaciones sensibles a latencia como
  el login o el CRUD de pacientes.
- **Proyección de crecimiento:** cada microservicio tiene su propio `Dockerfile` y ciclo de vida
  independiente, por lo que escalar solo el componente que lo necesita (ej. más réplicas de
  `patient-service` en temporada alta) es incremental y no obliga a escalar todo el sistema.

---

## 8. Performance y Escalabilidad

- **Escalabilidad horizontal:** servicios *stateless* con configuración externalizada por
  variables de entorno (`DB_HOST`, `KAFKA_BOOTSTRAP_SERVERS`, `JWT_SECRET`, etc.), permitiendo
  escalar `patient-service` con un cambio de `deploy.replicas` sin tocar código.
- **Independencia de despliegue:** cada uno de los 6 componentes (Gateway, Auth, Patient, Medical,
  Emergency, Lambda) tiene su propio `pom.xml`/`Dockerfile` y se puede desplegar una nueva versión
  de uno sin afectar la disponibilidad de los demás.
- **Desacoplamiento por eventos:** como los efectos secundarios de una acción (notificar tras una
  emergencia crítica) no bloquean la respuesta HTTP original, el tiempo de respuesta percibido por
  el usuario se mantiene estable incluso si el componente de notificación (Lambda) está bajo
  carga o temporalmente no disponible.
- **Autenticación centralizada de bajo costo:** la validación JWT en el Gateway es puramente
  local (verificación de firma HMAC-SHA256 con la clave compartida), sin necesidad de una llamada
  de red al Auth Service en cada petición — evita que Auth Service se vuelva un cuello de botella
  ni un punto único de fallo para el resto del tráfico autenticado.

---

## 9. Seguridad (JWT, BCrypt)

Aunque no es un punto explícito de la rúbrica de arquitectura, se documenta porque es central al
funcionamiento del sistema y fue verificado en pruebas:

- **BCrypt** para el hash de contraseñas (`SecurityConfig.passwordEncoder()`), con salt aleatorio
  incorporado por diseño del algoritmo — nunca se almacena ni compara contraseña en texto plano.
- **JWT firmado con HMAC-SHA256**, emitido por Auth Service tras login/registro exitoso, con
  claims `sub` (email) y `role`. La clave secreta (`jwt.secret`) es compartida exclusivamente
  entre Auth Service (quien firma) y API Gateway (quien verifica) — ningún otro componente
  necesita conocerla.
- **Filtro global en el Gateway** (`JwtAuthenticationFilter`): intercepta toda petición entrante,
  permite sin token únicamente las rutas públicas explícitas (login, registro, documentación
  Swagger, health checks), y para cualquier otra ruta exige y valida el header
  `Authorization: Bearer <token>`, respondiendo `401` inmediatamente si falta, es inválido o
  expiró — sin siquiera reenviar la petición al microservicio destino.
- **Propagación de identidad**: una vez validado el token, el Gateway agrega los headers internos
  `X-User-Email` y `X-User-Role` a la petición reenviada, para que los microservicios de negocio
  puedan usar esa identidad ya verificada sin tener que re-decodificar el JWT ellos mismos.

---

## 10. Conclusión

La combinación de **microservicios con base de datos independiente**, **API Gateway con
autenticación y balanceo centralizados**, **mensajería asíncrona vía Kafka**, **arquitectura
Lambda de procesamiento (Speed + Batch Layer)** y **cómputo serverless real** para el último
eslabón de notificación permite que MediConnect cumpla simultáneamente con los requisitos de un
sistema administrativo estable (autenticación, pacientes, citas) y con los de un módulo crítico
de alta variabilidad (emergencias), sin que ambos dominios compitan por los mismos recursos ni
comprometan la disponibilidad general de la plataforma. Cada decisión arquitectónica documentada
aquí fue, además, verificada en un despliegue real con Docker Compose durante el desarrollo del
proyecto, no solo diseñada en el papel.
