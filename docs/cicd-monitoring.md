# MediConnect — CI/CD y Monitoreo (Puntos Extra)

## 1. Integración y Despliegue Continuo (CI/CD)

Implementado en `.github/workflows/ci.yml`, con 4 jobs:

1. **`build-services`** (matrix): compila y ejecuta `mvn verify` sobre los 6 proyectos Java
   (`api-gateway`, `auth-service`, `patient-service`, `medical-service`, `emergency-service`,
   `emergency-alert-lambda`) en paralelo, publicando cada `.jar` como artifact descargable de la
   ejecución.
2. **`build-docker-images`** (matrix, depende del anterior): construye la imagen Docker de cada
   uno de los 5 microservicios con `docker/build-push-action`, usando caché de capas de GitHub
   Actions para acelerar builds sucesivos. La publicación a un registro real (Docker Hub/GHCR)
   está comentada en el propio workflow — solo requiere agregar credenciales como *secrets* del
   repositorio para activarla, sin cambios de lógica.
3. **`validate-compose`**: valida que `docker-compose.yml` sea sintácticamente correcto
   (`docker compose config`), atrapando errores de configuración antes de que lleguen a producción.
4. **`build-frontend`**: instala dependencias npm y compila el frontend Angular.

El workflow se dispara automáticamente en cada `push`/`pull request` a `main` o `develop`, y
también puede lanzarse manualmente desde la pestaña Actions de GitHub
(`workflow_dispatch`). Si un job de compilación falla, el pull request queda bloqueado,
evitando que código roto llegue a la rama principal — el mismo mecanismo que se usó en este
proyecto para detectar (por ejemplo) el error de compilación de `EmergencyStreamTopology`
durante el desarrollo, antes de intentar desplegarlo.

## 2. Monitoreo

Implementado con **Prometheus + Grafana**, ambos en `docker-compose.yml`:

- Los 5 microservicios exponen métricas en formato Prometheus vía Spring Boot Actuator +
  Micrometer (`/actuator/prometheus`): latencia HTTP por endpoint, tasa de peticiones, errores
  4xx/5xx, uso de memoria JVM, threads, garbage collection.
- `infra/prometheus/prometheus.yml` recolecta (*scrapea*) esas métricas cada 15 segundos.
- Grafana se auto-configura al arrancar (sin pasos manuales): agrega Prometheus como fuente de
  datos y carga un dashboard pre-armado (`infra/grafana/provisioning/dashboards/mediconnect-overview.json`)
  con 5 paneles: estado UP/DOWN de cada servicio, throughput, latencia p95, memoria JVM y tasa de
  errores 5xx.
- Accesible en `http://localhost:3000` (modo anónimo habilitado como *viewer*, o
  `admin`/`admin`).

Para el componente serverless (`emergency-alert-lambda`), el monitoreo real en AWS se haría con
CloudWatch (captura automática de invocaciones, duración, errores y cold starts); en el entorno
de LocalStack usado para este proyecto, la observabilidad equivalente se obtiene de los logs del
contenedor `mediconnect-localstack` y de la salida del proceso `KafkaAlertBridge`, que imprime en
consola cada invocación y su resultado — suficiente para el alcance académico del proyecto, y
documentado como la ruta de extensión natural (`docs/LAMBDA-TESTING-GUIDE.md`) si se desplegara
sobre AWS real.

Ver `docs/MONITORING-GUIDE.md` para el paso a paso de cómo levantar y leer el dashboard.
