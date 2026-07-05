# MediConnect — Diagrama de Infraestructura y Despliegue

Este diagrama complementa el modelo C4 (que es lógico/arquitectónico) con la vista física de
despliegue: qué corre en qué contenedor Docker, en qué puerto, con qué dependencias de arranque.

```plantuml
@startuml Deployment_MediConnect

title MediConnect — Diagrama de Despliegue (Docker Compose)

node "Host: Windows + Docker Desktop" {

  node "Red Docker: mediconnect_default" {

    node "mediconnect-api-gateway\n:8080" as gw <<Spring Boot>>
    node "mediconnect-auth-service\n:8083" as auth <<Spring Boot>>
    node "mediconnect-patient-service-1\n:8081 (interno)" as pat1 <<Spring Boot>>
    node "mediconnect-patient-service-2\n:8081 (interno)" as pat2 <<Spring Boot>>
    node "mediconnect-medical-service\n:8082" as med <<Spring Boot>>
    node "mediconnect-emergency-service\n:8084" as emg <<Spring Boot>>

    node "mediconnect-postgres\n:5432" as pg <<PostgreSQL 16>> {
      database "mediconnect_auth"
      database "mediconnect_patients"
      database "mediconnect_medical"
    }

    node "mediconnect-mongodb\n:27017" as mongo <<MongoDB 7>> {
      database "mediconnect_emergencies"
    }

    node "mediconnect-zookeeper\n:2181" as zk <<Zookeeper>>
    node "mediconnect-kafka\n:9092 (host) / :29092 (docker)" as kafka <<Kafka 7.6>>
    node "mediconnect-kafdrop\n:9000" as kafdrop <<Kafdrop UI>>

    node "mediconnect-localstack\n:4566" as localstack <<LocalStack 3.4>> {
      component "emergency-alert-lambda\n(runtime java17)" as lambda
    }
  }

  node "Proceso local (fuera de Docker)\nKafkaAlertBridge" as bridge <<Java process>>

  node "Navegador\nAngular dev server :4200" as ng <<Angular 20>>
}

ng --> gw : HTTPS
gw --> auth : HTTP
gw --> pat1 : HTTP (balanceado)
gw --> pat2 : HTTP (balanceado)
gw --> med : HTTP
gw --> emg : HTTP

auth --> pg
pat1 --> pg
pat2 --> pg
med --> pg
med --> kafka : produce

emg --> kafka : produce/consume
emg --> mongo
zk --> kafka : coordina
kafdrop --> kafka : lee (solo lectura)

bridge --> kafka : consume critical-alerts
bridge --> localstack : invoca (HTTP)
localstack --> lambda : ejecuta

@enduml
```

## Tabla de puertos expuestos al host

| Servicio | Puerto host | Puerto interno | Expuesto externamente |
|---|---|---|---|
| api-gateway | 8080 | 8080 | Sí — único punto de entrada previsto |
| auth-service | 8083 | 8083 | Sí (para pruebas directas; en producción solo vía Gateway) |
| medical-service | 8082 | 8082 | Sí (ídem) |
| emergency-service | 8084 | 8084 | Sí (ídem) |
| patient-service ×2 | — | 8081 | **No** (sin mapeo a host; solo accesible internamente, vía Gateway) |
| postgres | 5432 | 5432 | Sí (para inspección con `psql`) |
| mongodb | 27017 | 27017 | Sí (para inspección con `mongosh`/Compass) |
| kafka | 9092 | 9092 / 29092 | Sí — doble listener: `9092` para procesos del host (ej. `KafkaAlertBridge`), `29092` para contenedores Docker |
| kafdrop | 9000 | 9000 | Sí — UI de inspección de Kafka |
| localstack | 4566 | 4566 | Sí — edge port de todas las APIs de AWS emuladas |
| frontend (Angular) | 4200 | — | Corre fuera de Docker, con `ng serve` |

## Notas de despliegue

- **Orden de arranque**: gestionado por `depends_on` en `docker-compose.yml`. Postgres usa
  `condition: service_healthy` (tiene healthcheck real); Kafka y MongoDB usan
  `condition: service_started` (sus healthchecks resultaron poco confiables en el entorno de
  pruebas, así que se confía en el reintento automático de conexión de Spring Kafka / Spring Data
  MongoDB en su lugar).
- **Balanceo de carga**: `patient-service` se despliega con `deploy.replicas: 2`. Docker Compose
  asigna el mismo nombre DNS (`patient-service`) a ambos contenedores; cuando el Gateway resuelve
  ese nombre, Docker responde en *round-robin* entre las IPs de ambas réplicas — el Gateway no
  necesita lógica de balanceo propia.
- **Volúmenes persistentes**: `pgdata` (PostgreSQL), `mongodata` (MongoDB), `localstack_data`
  (estado de LocalStack). Los datos sobreviven a un `docker compose down` normal; solo se pierden
  con `docker compose down -v`.
- **La función Lambda no es un servicio de `docker-compose.yml`**: se compila y despliega por
  separado (`emergency-alert-lambda/scripts/deploy-lambda.ps1`) *dentro* de LocalStack, una vez
  que el contenedor `localstack` está corriendo. Ver `docs/LAMBDA-TESTING-GUIDE.md`.
