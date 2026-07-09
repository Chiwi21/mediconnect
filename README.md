# MediConnect — Proyecto Integrador ISWZ2202

Solución de arquitectura de software desarrollada individualmente, cumpliendo los requisitos del
proyecto integrador de Diseño y Arquitectura de Software: microservicios, capas de datos en
Docker, funciones Serverless (Lambda), gestor de colas (Kafka), y API Gateway centralizado con
documentación Swagger.

## Frontend Angular

https://udlaec-my.sharepoint.com/:u:/g/personal/byron_chiguano_valladares_udla_edu_ec/IQAsFnidoaD5ToFyjWmYhPZsAbQ-SG3cFTujajeL9XnejIY?e=ed6nRU

## Componentes del ecosistema (más de 3 aplicaciones, según lo exigido)

| # | Componente | Puerto | Tecnología | Rol |
|---|---|---|---|---|
| 1 | **api-gateway** | 8080 | Spring Cloud Gateway | Único punto de entrada, valida JWT, enruta, balancea carga, centraliza Swagger |
| 2 | **auth-service** | 8083 | Spring Boot 3 + Spring Security | Registro, login, emisión de JWT (BCrypt) |
| 3 | **patient-service** | 8081 (×2 réplicas) | Spring Boot 3 | CRUD de pacientes |
| 4 | **medical-service** | 8082 | Spring Boot 3 | CRUD de médicos y citas; publica eventos en Kafka |
| 5 | **emergency-service** | 8084 | Spring Boot 3 + Kafka Streams + Spring Batch | Speed Layer (tiempo real) + Batch Layer (reportes) |
| 6 | **emergency-alert-lambda** | — | **AWS Lambda (Java 17) sobre LocalStack** | Función serverless: notifica alertas críticas |
| 7 | **frontend** | 4200 | Angular 20 | SPA: login, pacientes, citas, panel de emergencias |

## Infraestructura (todas las capas de datos en Docker)

| Servicio | Puerto | Propósito |
|---|---|---|
| PostgreSQL | 5432 | 3 bases: `mediconnect_auth`, `mediconnect_patients`, `mediconnect_medical` |
| MongoDB | 27017 | `mediconnect_emergencies` (eventos + reportes) |
| Apache Kafka + Zookeeper | 9092 | Gestor de colas: `appointment-created-event`, `emergency-events`, `critical-alerts` |
| Kafdrop | 9000 | UI de inspección de Kafka |
| LocalStack | 4566 | Emulación local de AWS Lambda |
| Prometheus | 9090 | Recolección de métricas |
| Grafana | 3000 | Dashboards de monitoreo |

## Estructura del repositorio

```
mediconnect/
├── api-gateway/                 # Gateway + filtro JWT + Swagger centralizado
├── auth-service/                # Autenticación (JWT, BCrypt)
├── patient-service/             # CRUD Pacientes
├── medical-service/             # CRUD Médicos/Citas + productor Kafka
├── emergency-service/           # Kafka Streams (Speed) + Spring Batch (Batch) + MongoDB
├── emergency-alert-lambda/      # Función AWS Lambda (Java 17) sobre LocalStack
├── frontend/                    # Piezas Angular (models/services/components)
├── infra/
│   ├── init-db.sql              # Crea las 3 bases PostgreSQL
│   ├── prometheus/prometheus.yml
│   └── grafana/provisioning/    # Datasource + dashboard auto-provisionados
├── .github/workflows/ci.yml     # CI: build + test + docker build (matrix), 4 jobs
├── docker-compose.yml           # Orquestación completa (14 contenedores)
└── docs/
    ├── C4-PlantUML.md              # Modelo C4 completo (4 niveles)
    ├── ICEPANEL-GUIDE.md           # Cómo recrear el C4 en Icepanel paso a paso
    ├── DEPLOYMENT-DIAGRAM.md       # Diagrama de infraestructura y despliegue
    ├── architecture-analysis.md    # Análisis: caché, balanceo, indexación, redundancia, etc.
    ├── cicd-monitoring.md          # CI/CD y monitoreo (puntos extra)
    ├── LAMBDA-TESTING-GUIDE.md     # Cómo desplegar/probar la función Lambda
    ├── MONITORING-GUIDE.md         # Cómo usar Prometheus + Grafana
    ├── API-TESTING-GUIDE.md        # Flujo end-to-end vía curl
    └── GUIA-DE-PRUEBAS.md          # Guía de instalación de herramientas (Windows)
```

## Notas de integración importantes

- **JWT compartido**: `auth-service` y `api-gateway` usan la misma variable `JWT_SECRET`. Si se
  cambia en uno, hay que cambiarla en ambos o los tokens dejan de validar.
- **CORS centralizado en el Gateway**: configurado en `globalcors` (`api-gateway/application.yml`).
  `patient-service` y `medical-service` **ya no tienen** `CorsConfig` propio — se eliminó tras
  detectar en pruebas reales que, al tenerlo duplicado con el del Gateway, el navegador recibía
  el header `Access-Control-Allow-Origin` con el mismo valor repetido dos veces
  (`http://localhost:4200, http://localhost:4200`), lo cual Chrome rechaza por política de CORS
  (un header CORS debe tener un único valor, no una lista). `auth-service` y `emergency-service`
  nunca tuvieron `CorsConfig` propio, por eso no mostraban el problema. Ahora los 4 microservicios
  son consistentes: CORS se maneja exclusivamente en el Gateway.
- **Frontend sin control de acceso por rol**: cualquier usuario autenticado (ADMIN, DOCTOR o
  PATIENT) ve las mismas pantallas (pacientes, citas, emergencias). El backend sí distingue
  roles (el JWT lleva el claim `role` y el Gateway lo propaga como header `X-User-Role`), pero
  los microservicios de negocio actuales no lo usan aún para autorización de grano fino — queda
  como extensión natural fuera del alcance de tiempo de este proyecto.
- **Bases de datos**: 3 bases PostgreSQL separadas (`mediconnect_auth`, `mediconnect_patients`,
  `mediconnect_medical`) + 1 MongoDB (`mediconnect_emergencies`). `infra/init-db.sql` crea las 3
  de Postgres automáticamente la primera vez que se levanta el volumen del contenedor — si el
  volumen ya existía de una prueba anterior, hay que borrarlo (`docker volume rm mediconnect_pgdata`)
  para que el script se re-ejecute.

## Tests unitarios

Cada uno de los 6 componentes Java tiene al menos un test unitario con Mockito (sin depender de
bases de datos/Kafka/LocalStack reales, por lo que corren rápido y de forma confiable tanto
localmente como en el pipeline de CI):

| Componente | Test | Qué verifica |
|---|---|---|
| patient-service | `PatientServiceTest` | CRUD, manejo de `ResourceNotFoundException` |
| medical-service | `AppointmentServiceTest` | Que crear una cita publique el evento Kafka exactamente una vez |
| auth-service | `JwtServiceTest` | Generación/extracción de claims, rechazo de tokens con clave incorrecta |
| api-gateway | `JwtValidatorTest` | Aceptación de tokens válidos, rechazo de expirados/mal firmados/malformados |
| emergency-service | `EmergencyIngestServiceTest`, `EmergencyEventItemProcessorTest` | Publicación correcta a Kafka con partición por `patientId`; lógica del Batch Layer |
| emergency-alert-lambda | `EmergencyAlertHandlerTest` | Cálculo de prioridad/canal, manejo de eventos inválidos |

Ejecutar todos los tests de un servicio: `cd <servicio> && mvn test`

## Cómo levantar TODO el proyecto

Requiere Docker Desktop corriendo. **Nota de recursos**: son 14 contenedores en total; si tu
máquina tiene recursos limitados, levanta el núcleo primero y agrega monitoreo/Lambda solo
cuando los vayas a demostrar (ver notas en `docker-compose.yml`).

```bash
# Núcleo del sistema (10 contenedores: infra + 5 microservicios)
docker compose up -d postgres mongodb zookeeper kafka kafdrop \
  auth-service patient-service medical-service emergency-service api-gateway

# Monitoreo (opcional, +2 contenedores)
docker compose up -d prometheus grafana

# LocalStack, para la función Lambda (opcional, +1 contenedor)
docker compose up -d localstack
cd emergency-alert-lambda && .\scripts\deploy-lambda.ps1
```

O todo de una vez si tu máquina lo soporta:
```bash
docker compose up -d --build
```

Sigue `docs/API-TESTING-GUIDE.md` para el flujo completo (registro → login → JWT → pacientes →
emergencias) y `docs/LAMBDA-TESTING-GUIDE.md` para la función serverless.

## Mapeo contra la rúbrica del proyecto

| Requisito | Dónde está implementado |
|---|---|
| ≥3 aplicaciones | 7 aplicaciones (Gateway, Auth, Patient, Medical, Emergency, Lambda, Frontend) |
| Capas de datos en Docker | PostgreSQL×3, MongoDB — todas en `docker-compose.yml` |
| Serverless Functions (Lambda) | `emergency-alert-lambda/` — AWS Lambda real (Java 17) sobre LocalStack |
| Gestor de colas (MQ) | Apache Kafka — 3 tópicos, con Kafka Streams como consumidor avanzado |
| API Gateway con Swagger centralizado | `api-gateway` agrega los 4 Swagger de los microservicios en un solo Swagger UI |
| Diagramas de arquitectura | `docs/C4-PlantUML.md` |
| C4 en Icepanel | `docs/ICEPANEL-GUIDE.md` (guía paso a paso) |
| Swagger documentado | Anotaciones OpenAPI en los 4 microservicios REST |
| Diagrama de infraestructura/despliegue | `docs/DEPLOYMENT-DIAGRAM.md` |
| Análisis (caché, balanceo, indexación, etc.) | `docs/architecture-analysis.md` |
| CI/CD | `.github/workflows/ci.yml` (workflow real, 4 jobs) |
| Monitoreo | Prometheus + Grafana, `docs/MONITORING-GUIDE.md` |
