# Guía: Desplegar y Probar la Función Lambda (emergency-alert-lambda)

Esta guía asume que ya tienes el resto del proyecto (`docker-compose.yml`) corriendo o sabes
levantarlo. Aquí nos enfocamos **solo** en la pieza serverless.

---

## Qué es esto y por qué existe

El enunciado exige: *"Una de las aplicaciones debe estar implementada utilizando Lambdas (Server
Functions)"*. `emergency-alert-lambda/` es esa pieza: una función serverless real (mismo modelo
de programación de AWS Lambda: `RequestHandler<Input, Output>` + `Context`), desplegada sobre
**LocalStack** (una emulación local y gratuita de AWS) en vez de una cuenta AWS real.

Flujo completo:
```
Emergency Service (Kafka Streams, Speed Layer)
        │ detecta 2+ eventos CRITICAL del mismo paciente
        ▼
   topic "critical-alerts" (Kafka)
        │
        ▼
KafkaAlertBridge (proceso puente, consume Kafka)
        │ invoca vía HTTP (API de LocalStack)
        ▼
  emergency-alert-lambda (función Lambda real, runtime java17)
        │
        ▼
  "Notificación" al personal médico (simulada, impresa en logs)
```

---

## Paso 1 — Instalar AWS CLI (necesario para desplegar/invocar la Lambda)

1. Descarga el instalador oficial para Windows: https://awscli.amazonaws.com/AWSCLIV2.msi
2. Ejecútalo, deja todo por defecto.
3. Verifica en una **nueva** ventana de PowerShell:
```
aws --version
```
Debe mostrar algo como `aws-cli/2.x.x`.

No necesitas una cuenta AWS real ni credenciales verdaderas — LocalStack acepta cualquier
credencial falsa (`test`/`test`), que ya está preconfigurada en los scripts.

---

## Paso 2 — Levantar LocalStack

Si ya tienes todo el proyecto corriendo, solo agrega LocalStack:

```
cd C:\ruta\a\mediconnect
docker compose up -d localstack
```

Si tu máquina va justa de recursos, considera detener temporalmente algo que no estés usando en
este momento (por ejemplo, la réplica extra de patient-service) mientras pruebas la Lambda:
```
docker compose stop patient-service
```
(luego `docker compose start patient-service` para reactivarlo).

Espera unos 20-30 segundos y verifica que LocalStack responde:
```
curl.exe http://localhost:4566/_localstack/health
```
Debe responder un JSON con `"lambda": "available"` (o `"running"`).

---

## Paso 3 — Compilar y desplegar la función

```
cd emergency-alert-lambda
.\scripts\deploy-lambda.ps1
```

Este script:
1. Compila la función con Maven (`mvn clean package`), generando un "fat jar" con todas las
   dependencias incluidas (requisito del runtime de AWS Lambda).
2. Verifica que LocalStack esté disponible.
3. Crea (o reemplaza) la función `emergency-alert-lambda` en LocalStack, indicando el runtime
   (`java17`) y el handler exacto (`com.mediconnect.lambda.handler.EmergencyAlertHandler::handleRequest`).

Al final debe mostrar un JSON confirmando la función creada, con `"State": "Active"`.

---

## Paso 4 — Prueba de humo: invocar la Lambda manualmente

Sin depender de Kafka todavía, solo para confirmar que la función en sí responde:

```
.\scripts\invoke-lambda.ps1
```

Debe mostrar algo como:
```json
{"status":"NOTIFIED","patientId":1,"channel":"PUSH+LLAMADA","priority":"URGENTE","message":"Personal medico de guardia notificado: paciente #1 registro 3 evento(s) CRITICAL en Ventana de 5 minutos."}
```

Si ves esto, **la función Lambda está desplegada y funcionando correctamente.** Esto ya por sí
solo demuestra el requisito de "Serverless Functions" de la rúbrica.

---

## Paso 5 — Conectar la Lambda al flujo real de Kafka

Ahora probemos el flujo completo, disparado por una emergencia real desde el sistema.

1. Abre una **nueva terminal**, entra a `emergency-alert-lambda/`, y deja corriendo el puente:
```
mvn exec:java "-Dexec.mainClass=com.mediconnect.lambda.client.KafkaAlertBridge"
```
Debe mostrar `Escuchando topico 'critical-alerts'...` y quedarse esperando.

2. Desde Swagger del API Gateway (o directo a `emergency-service` en `localhost:8084` si pruebas
   sin Gateway), reporta **2 emergencias seguidas** con el mismo `patientId` y `"severity": "CRITICAL"`,
   dentro de un lapso de 5 minutos (ver `docs/API-TESTING-GUIDE.md`, sección 6).

3. En la terminal del `KafkaAlertBridge`, en unos segundos debe aparecer:
```
[KafkaAlertBridge] Alerta recibida de Kafka: {"patientId":1,"criticalEventCount":2,...}
[KafkaAlertBridge] Lambda invocada -> status=200, respuesta={"status":"NOTIFIED",...}
```

Esto confirma el flujo end-to-end: **Kafka Streams detecta el patrón → publica en Kafka → el
puente consume → invoca la función Lambda real → la Lambda "notifica"**. Es la pieza más
avanzada de todo el proyecto y demuestra en conjunto: mensajería (Kafka), procesamiento por
streams (Speed Layer) y cómputo serverless (Lambda).

---

## Solución de problemas

| Síntoma | Causa | Solución |
|---|---|---|
| `aws: command not found` | AWS CLI no instalado o no reiniciaste la terminal | Instala (Paso 1) y abre una ventana nueva |
| LocalStack no responde en el health check | El contenedor aún está arrancando | Espera 30s más, o revisa `docker logs mediconnect-localstack` |
| `deploy-lambda.ps1` falla en `create-function` | La función ya existe con conflicto, o el jar no se generó | Revisa que exista `target\emergency-alert-lambda.jar`; el script ya intenta borrar la función previa primero |
| El puente no recibe nada de Kafka | No se cumplió el umbral (2+ CRITICAL del mismo paciente en 5 min) | Revisa `docs/API-TESTING-GUIDE.md` paso 6; usa el mismo `patientId` dos veces seguidas |
| `invoke-lambda.ps1` se queda "colgado" o tarda mucho | LocalStack ejecuta cada invocación en un contenedor Docker efímero (Docker-in-Docker); en Windows esto puede ser lento la primera vez (descarga la imagen base del runtime) | Espera 1-2 minutos en la primera invocación; las siguientes son más rápidas. Si tu máquina ya está saturada con los otros 13 contenedores, considera detener temporalmente algo no esencial (`docker compose stop grafana prometheus`) mientras pruebas la Lambda |
| LocalStack falla repetidamente por falta de recursos | Docker-in-Docker es pesado; tu máquina puede no tener margen | Alternativa: cambia `SERVICES: lambda` y agrega `LAMBDA_RUNTIME_EXECUTOR: local` en el `docker-compose.yml` (ejecuta la Lambda como proceso local dentro del propio contenedor LocalStack, sin crear contenedores adicionales — más liviano, aunque menos fiel al comportamiento real de AWS) |
