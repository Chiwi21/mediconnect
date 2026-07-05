# emergency-alert-lambda

Función serverless (AWS Lambda, Java 17) que procesa alertas críticas de emergencia detectadas
por el Speed Layer (Kafka Streams) de `emergency-service`, y "notifica" al personal médico de
guardia.

## Por qué es una Lambda real (no solo un microservicio con otro nombre)

- Implementa `com.amazonaws.services.lambda.runtime.RequestHandler<Input, Output>`, el contrato
  oficial de AWS Lambda para Java — el mismo que se usaría en una función desplegada en AWS real.
- No tiene un servidor HTTP propio, ni framework web, ni proceso persistente escuchando puertos:
  solo existe cuando se invoca, y termina cuando responde (modelo de ejecución efímero).
- Se empaqueta como un JAR autocontenido y se despliega en un runtime Lambda (`java17`), no se
  ejecuta con `java -jar` directamente como los microservicios Spring Boot del proyecto.
- Corre sobre **LocalStack** (emulación 100% local de AWS) para evitar cuenta/costo en la nube,
  pero el código es idéntico al que se desplegaría en AWS real — solo cambia el endpoint de
  invocación.

## Estructura

```
emergency-alert-lambda/
├── src/main/java/com/mediconnect/lambda/
│   ├── handler/EmergencyAlertHandler.java   # La función Lambda en sí
│   ├── model/                                # Input/Output de la función
│   └── client/KafkaAlertBridge.java          # Puente auxiliar Kafka -> invocación Lambda
├── scripts/
│   ├── deploy-lambda.ps1     # Compila y despliega en LocalStack
│   ├── invoke-lambda.ps1     # Invoca manualmente con un evento de prueba
│   └── sample-event.json     # Evento de ejemplo
└── pom.xml
```

## Guía completa de uso

Ver `docs/LAMBDA-TESTING-GUIDE.md` en la raíz del proyecto.
