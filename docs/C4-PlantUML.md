# MediConnect — Modelo C4 (Versión 2 — Arquitectura Completa)

> Actualizado para reflejar la arquitectura final con 6 aplicaciones: API Gateway, Auth Service,
> Patient Service, Medical Service, Emergency Service (Kafka Streams + Spring Batch) y la función
> serverless `emergency-alert-lambda` (AWS Lambda sobre LocalStack).
>
> **Para Icepanel**: importa este documento como referencia y recrea cada nivel manualmente en
> la herramienta (Icepanel no importa PlantUML directamente); usa esta estructura como guion
> exacto de qué cajas, flechas y descripciones colocar en cada nivel.

---

## Nivel 1 — Diagrama de Contexto del Sistema

```plantuml
@startuml C4_Context_MediConnect
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Context.puml

LAYOUT_WITH_LEGEND()

Person(patient, "Paciente", "Solicita citas, consulta su historial y reporta emergencias.")
Person(doctor, "Médico", "Gestiona su agenda, atiende citas y actualiza historiales.")
Person(admin, "Administrador Clínico", "Gestiona usuarios, médicos y configuración de la plataforma.")
Person(medicalStaff, "Personal médico de guardia", "Recibe notificaciones automáticas ante emergencias críticas.")

System(mediconnect, "MediConnect", "Plataforma de gestión de servicios médicos: autenticación, pacientes, médicos, citas y emergencias.")

Rel(patient, mediconnect, "Se autentica, agenda citas, reporta emergencias", "HTTPS")
Rel(doctor, mediconnect, "Se autentica, gestiona agenda y pacientes", "HTTPS")
Rel(admin, mediconnect, "Administra la plataforma", "HTTPS")
Rel(mediconnect, medicalStaff, "Notifica alertas críticas en tiempo real", "Push/Llamada (simulado)")

@enduml
```

---

## Nivel 2 — Diagrama de Contenedores

```plantuml
@startuml C4_Container_MediConnect
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Container.puml

LAYOUT_WITH_LEGEND()

Person(patient, "Paciente / Médico / Admin")
Person(medicalStaff, "Personal médico de guardia")

System_Boundary(mediconnect, "MediConnect") {

    Container(spa, "Frontend Web (SPA)", "Angular 20", "Login, listado de pacientes/citas, panel de emergencias. Consume todo vía el Gateway.")

    Container(gateway, "API Gateway", "Spring Cloud Gateway (WebFlux)", "Único punto de entrada. Valida JWT en cada petición, enruta, balancea carga, agrega Swagger de los 4 microservicios.")

    Container(authSvc, "Auth Service", "Spring Boot 3 + Spring Security", "Registro, login, emisión de JWT (BCrypt + HMAC-SHA256).")

    Container(patientSvc, "Patient Service", "Spring Boot 3 (2 réplicas)", "CRUD de pacientes.")

    Container(medicalSvc, "Medical Service", "Spring Boot 3", "CRUD de médicos y citas. Publica eventos en Kafka.")

    Container(emergencySvc, "Emergency Service", "Spring Boot 3 + Kafka Streams + Spring Batch", "Speed Layer: detecta patrones críticos en tiempo real. Batch Layer: genera reportes consolidados cada 5 min.")

    Container(lambda, "emergency-alert-lambda", "AWS Lambda (Java 17) sobre LocalStack", "Función serverless: recibe alertas críticas y notifica al personal médico de guardia.")

    ContainerQueue(kafka, "Apache Kafka", "Message Broker", "Tópicos: appointment-created-event, emergency-events, critical-alerts.")

    ContainerDb(pgAuth, "PostgreSQL (Auth DB)", "Base de datos relacional", "Usuarios y roles.")
    ContainerDb(pgPatient, "PostgreSQL (Patients DB)", "Base de datos relacional", "Pacientes.")
    ContainerDb(pgMedical, "PostgreSQL (Medical DB)", "Base de datos relacional", "Médicos y citas.")
    ContainerDb(mongo, "MongoDB", "Base de datos NoSQL", "Eventos de emergencia crudos + reportes consolidados.")
}

Rel(patient, spa, "Usa", "HTTPS")
Rel(spa, gateway, "Consume API REST (con JWT)", "HTTPS/JSON")

Rel(gateway, authSvc, "Enruta /api/v1/auth/**", "HTTP")
Rel(gateway, patientSvc, "Enruta /api/v1/patients/** (balanceado)", "HTTP")
Rel(gateway, medicalSvc, "Enruta /api/v1/doctors/**, /api/v1/appointments/**", "HTTP")
Rel(gateway, emergencySvc, "Enruta /api/v1/emergencies/**", "HTTP")

Rel(authSvc, pgAuth, "Lee/Escribe", "JDBC")
Rel(patientSvc, pgPatient, "Lee/Escribe", "JDBC")
Rel(medicalSvc, pgMedical, "Lee/Escribe", "JDBC")

Rel(medicalSvc, kafka, "Publica appointment-created-event", "Kafka Protocol")
Rel(emergencySvc, kafka, "Consume/Publica emergency-events, critical-alerts", "Kafka Protocol")
Rel(emergencySvc, mongo, "Persiste eventos y reportes", "Driver MongoDB")

Rel(kafka, lambda, "critical-alerts dispara invocación (vía puente)", "HTTP Invoke (LocalStack)")
Rel(lambda, medicalStaff, "Notifica (simulado)", "Push/Llamada")

@enduml
```

---

## Nivel 3 — Diagrama de Componentes (Emergency Service — el más complejo)

```plantuml
@startuml C4_Component_EmergencyService
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

Container(gateway, "API Gateway")
ContainerQueue(kafka, "Apache Kafka")
ContainerDb(mongo, "MongoDB")
Container(lambda, "emergency-alert-lambda")

Container_Boundary(emergencySvc, "Emergency Service") {

    Component(controller, "EmergencyController", "@RestController", "POST /emergencies (reporta), GET /emergencies/patient/{id}, /critical, /reports.")

    Component(ingestSvc, "EmergencyIngestService", "@Service", "Publica el evento reportado en el tópico emergency-events (no persiste directo).")

    Component(topology, "EmergencyStreamTopology", "Kafka Streams (Speed Layer)", "Persiste cada evento en MongoDB; agrupa eventos CRITICAL por paciente en ventanas de 5 min; si >=2, emite alerta a critical-alerts.")

    Component(batchJob, "EmergencyBatchJobConfig + Scheduler", "Spring Batch (Batch Layer)", "Cada 5 min: Step 1 marca eventos como procesados (chunk-oriented); Step 2 (Tasklet) agrega todo el historial y genera IncidentReport.")

    Component(querySvc, "EmergencyQueryService", "@Service", "Lecturas: historial por paciente, eventos críticos, reportes consolidados.")
}

Rel(gateway, controller, "Enruta", "REST/JSON")
Rel(controller, ingestSvc, "Reportar emergencia")
Rel(controller, querySvc, "Consultas")
Rel(ingestSvc, kafka, "Publica emergency-events")
Rel(kafka, topology, "Consume emergency-events")
Rel(topology, mongo, "Persiste eventos crudos")
Rel(topology, kafka, "Publica critical-alerts")
Rel(kafka, lambda, "Dispara invocación (vía puente)")
Rel(batchJob, mongo, "Lee historial completo, escribe IncidentReport")
Rel(querySvc, mongo, "Lee")

@enduml
```

---

## Nivel 3b — Componentes de la función Lambda

```plantuml
@startuml C4_Component_Lambda
!include https://raw.githubusercontent.com/plantuml-stdlib/C4-PlantUML/master/C4_Component.puml

LAYOUT_WITH_LEGEND()

ContainerQueue(kafka, "Apache Kafka (critical-alerts)")
System_Ext(localstack, "LocalStack", "Emulación local de AWS Lambda")

Container_Boundary(lambdaProject, "emergency-alert-lambda") {
    Component(bridge, "KafkaAlertBridge", "Proceso auxiliar (main)", "Consume critical-alerts de Kafka; por cada mensaje, invoca la función Lambda vía la API HTTP de LocalStack.")
    Component(handler, "EmergencyAlertHandler", "RequestHandler<CriticalAlertEvent, NotificationResult>", "Función Lambda real: calcula prioridad/canal y 'notifica' al personal médico.")
}

Rel(kafka, bridge, "Consume")
Rel(bridge, localstack, "POST /2015-03-31/functions/.../invocations")
Rel(localstack, handler, "Ejecuta la función (runtime java17)")

@enduml
```

---

## Notas para recrear esto en Icepanel

1. Crea un **Landscape** llamado "MediConnect".
2. **Nivel 1 (System Context)**: 1 sistema ("MediConnect"), 4 actores (Paciente, Médico, Admin, Personal médico de guardia). Copia las relaciones tal cual del bloque PlantUML de arriba.
3. **Nivel 2 (Containers)**: dentro del sistema MediConnect, crea 7 contenedores de aplicación (Frontend, Gateway, Auth, Patient, Medical, Emergency, Lambda) + 1 cola de mensajería (Kafka) + 4 bases de datos. Usa exactamente los mismos nombres de tecnología que aparecen en cada `Container(...)` de arriba (Icepanel tiene un campo específico para "Technology").
4. **Nivel 3 (Components)**: abre el contenedor "Emergency Service" y descompón en los 5 componentes listados; repite para "emergency-alert-lambda" con sus 2 componentes.
5. Exporta cada nivel como imagen y agrégalas al informe final, junto con el link compartible de Icepanel.
