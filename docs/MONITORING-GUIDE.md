# Guía: Monitoreo con Prometheus + Grafana

## Qué se implementó (no solo se describió)

- Los 5 microservicios Spring Boot (`api-gateway`, `auth-service`, `patient-service`,
  `medical-service`, `emergency-service`) exponen métricas en formato Prometheus vía
  `/actuator/prometheus` (dependencia `micrometer-registry-prometheus`).
- `infra/prometheus/prometheus.yml` configura el *scraping* (recolección) de esas métricas cada
  15 segundos.
- `infra/grafana/provisioning/` auto-configura Grafana al arrancar: agrega Prometheus como fuente
  de datos y carga un dashboard ya armado (`mediconnect-overview.json`) sin pasos manuales.

## Cómo levantarlo

```
docker compose up -d prometheus grafana
```

(si ya tienes el resto del proyecto corriendo, esto solo agrega estos 2 contenedores)

## Cómo revisarlo

### Prometheus (datos crudos)
```
http://localhost:9090
```
Ve a **Status → Targets** y confirma que los 5 microservicios aparecen en verde (`UP`). Si
alguno está en rojo (`DOWN`), significa que ese servicio no está corriendo o su endpoint
`/actuator/prometheus` no respondió.

### Grafana (visualización)
```
http://localhost:3000
```
Usuario: `admin` / Contraseña: `admin` (o entra sin login, el modo anónimo está habilitado como
viewer). Ve al dashboard **"MediConnect - Panel General"** (ya debería aparecer en la lista de
inicio, cargado automáticamente).

## Qué muestra el dashboard

| Panel | Qué indica |
|---|---|
| Servicios activos (UP/DOWN) | Salud básica de cada microservicio en tiempo real |
| Peticiones HTTP por segundo | Throughput — útil para ver el efecto del balanceo entre las 2 réplicas de patient-service |
| Latencia p95 | Tiempo de respuesta — el 95% de las peticiones responden en menos de este valor |
| Uso de memoria JVM (heap) | Consumo de memoria por servicio, útil para detectar fugas o sobrecarga |
| Tasa de errores HTTP 5xx | Errores del servidor — debe mantenerse en 0 en operación normal |

## Cómo generar tráfico para ver el dashboard "vivo"

Repite varias veces (o en un loop) alguna de las llamadas de `docs/API-TESTING-GUIDE.md` — por
ejemplo, listar pacientes con un token válido — y observa cómo se mueven los paneles de
"Peticiones por segundo" y "Latencia" en Grafana en tiempo casi real (refresco cada 10s).

## Alertas (extensión, no implementada por defecto)

Para un entorno de producción real, se agregarían **Alert Rules** en Grafana o Prometheus
Alertmanager sobre, por ejemplo: latencia p95 > 500ms sostenida, tasa de error 5xx > 5%, o un
servicio reportando `DOWN` por más de 1 minuto — quedó fuera del alcance de este proyecto
académico por tiempo, pero la infraestructura de métricas ya recolectada es la base necesaria
para implementarlas sin cambios adicionales.
