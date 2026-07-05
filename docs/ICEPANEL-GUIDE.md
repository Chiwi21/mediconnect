# Guía: Crear el Modelo C4 en Icepanel

El enunciado pide explícitamente "Documentar la solución en C4. Icepanel" — no basta con el
código PlantUML, hay que usar la herramienta. Esta guía te lleva paso a paso.

## Paso 1 — Crear la cuenta

1. Ve a https://icepanel.io/ y crea una cuenta gratuita (el plan free permite 1 landscape, más
   que suficiente para este proyecto).
2. Crea un nuevo **Landscape** llamado `MediConnect`.

## Paso 2 — Nivel 1 (System Context)

1. Dentro del landscape, ve a la pestaña **Model** → **App**.
2. Crea un **System** llamado `MediConnect`, descripción: "Plataforma de gestión de servicios
   médicos: autenticación, pacientes, médicos, citas y emergencias."
3. Crea 4 **Actors** (fuera del sistema):
   - `Paciente`
   - `Médico`
   - `Administrador Clínico`
   - `Personal médico de guardia`
4. Dibuja las flechas (relaciones) exactamente como en `docs/C4-PlantUML.md`, sección Nivel 1.
5. En la pestaña **Diagrams**, crea un diagrama tipo **"System Context"**, arrastra el sistema y
   los 4 actores, deja que Icepanel auto-organice las conexiones.

## Paso 3 — Nivel 2 (Containers)

1. Entra al sistema `MediConnect` (doble clic).
2. Crea 7 **Apps** (contenedores de aplicación) con su campo "Technology" completado:
   | Nombre | Technology |
   |---|---|
   | Frontend Web (SPA) | Angular 20 |
   | API Gateway | Spring Cloud Gateway (WebFlux) |
   | Auth Service | Spring Boot 3 + Spring Security |
   | Patient Service | Spring Boot 3 (2 réplicas) |
   | Medical Service | Spring Boot 3 |
   | Emergency Service | Spring Boot 3 + Kafka Streams + Spring Batch |
   | emergency-alert-lambda | AWS Lambda (Java 17) sobre LocalStack |
3. Crea 1 **Store** tipo "Queue": `Apache Kafka`.
4. Crea 4 **Stores** tipo "Database":
   - `PostgreSQL (Auth DB)`
   - `PostgreSQL (Patients DB)`
   - `PostgreSQL (Medical DB)`
   - `MongoDB`
5. Conecta todo según las relaciones de `docs/C4-PlantUML.md`, sección Nivel 2 (usa las
   descripciones de cada `Rel(...)` como etiqueta de la flecha en Icepanel).
6. Crea un diagrama tipo **"Container"** y organiza visualmente.

## Paso 4 — Nivel 3 (Components)

1. Entra al contenedor `Emergency Service`.
2. Crea 5 **Components**:
   - `EmergencyController`
   - `EmergencyIngestService`
   - `EmergencyStreamTopology` (Speed Layer)
   - `EmergencyBatchJobConfig + Scheduler` (Batch Layer)
   - `EmergencyQueryService`
3. Conecta según `docs/C4-PlantUML.md`, sección Nivel 3.
4. Repite lo mismo entrando al contenedor `emergency-alert-lambda`, con sus 2 componentes
   (`KafkaAlertBridge`, `EmergencyAlertHandler`).
5. Crea diagramas tipo **"Component"** para cada uno.

## Paso 5 — Exportar para el informe

1. En cada diagrama, usa el botón **Export → PNG** (o SVG para mejor calidad).
2. Ve a **Share** y genera un enlace público de solo lectura del landscape completo.
3. Incluye en tu informe final:
   - Las 4 imágenes exportadas (Context, Container, Component×2)
   - El enlace compartible de Icepanel

## Tiempo estimado

Con la estructura ya definida en `docs/C4-PlantUML.md`, recrear esto en Icepanel toma
aproximadamente 45-60 minutos (la mayoría del tiempo es acomodar visualmente los diagramas, no
decidir qué poner — eso ya está resuelto en este documento).
