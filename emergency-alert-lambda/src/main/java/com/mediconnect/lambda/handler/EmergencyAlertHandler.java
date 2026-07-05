package com.mediconnect.lambda.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.mediconnect.lambda.model.CriticalAlertEvent;
import com.mediconnect.lambda.model.NotificationResult;

/**
 * FUNCION SERVERLESS (AWS Lambda, runtime java17).
 *
 * Implementa el contrato oficial com.amazonaws.services.lambda.runtime.RequestHandler,
 * el mismo que usaria cualquier Lambda desplegada en AWS real. Se ejecuta
 * sobre LocalStack (emulacion local de AWS Lambda) para efectos de este
 * proyecto academico, sin necesidad de una cuenta AWS real ni costo en la
 * nube - el codigo es identico al que se desplegaria en produccion; solo
 * cambia el endpoint contra el que se invoca (LocalStack en vez de
 * AWS real).
 *
 * Rol dentro de la arquitectura: es el ultimo eslabon del "Speed Layer"
 * del modulo de emergencias. Cuando Kafka Streams (dentro de
 * emergency-service) detecta un patron critico y publica una alerta en
 * el topico "critical-alerts", esta funcion se invoca (via el puente
 * KafkaAlertBridge, ver README) y "notifica" al personal medico de
 * guardia. Al ser serverless, esta pieza especifica del sistema:
 *  - No consume recursos cuando no hay alertas que procesar (costo cero
 *    en reposo).
 *  - Escala automaticamente si llegan muchas alertas a la vez (cada
 *    invocacion es independiente y efimera).
 *  - No requiere mantener un servidor corriendo 24/7 solo para esta
 *    tarea puntual, a diferencia de los microservicios REST del resto
 *    de la plataforma.
 */
public class EmergencyAlertHandler implements RequestHandler<CriticalAlertEvent, NotificationResult> {

    @Override
    public NotificationResult handleRequest(CriticalAlertEvent event, Context context) {
        LambdaLogger logger = context.getLogger();

        if (event == null || event.getPatientId() == null) {
            logger.log("ERROR: evento de alerta invalido o incompleto\n");
            return new NotificationResult(
                    "ERROR", null, null, null, "Evento de entrada invalido: falta patientId"
            );
        }

        String priority = resolvePriority(event.getCriticalEventCount());
        String channel = resolveChannel(priority);

        logger.log(String.format(
                "[EmergencyAlertLambda] ALERTA procesada -> patientId=%d, eventos=%d, ventana=%s, prioridad=%s, canal=%s%n",
                event.getPatientId(), event.getCriticalEventCount(), event.getWindowDescription(), priority, channel
        ));

        // Envio de notificacion SIMULADO deliberadamente (no se integra un
        // proveedor real de SMS/push/email): lo relevante para este
        // proyecto academico es demostrar el patron serverless
        // (invocacion por evento, sin servidor persistente), no operar
        // una pasarela de notificaciones real.
        String message = String.format(
                "Personal medico de guardia notificado: paciente #%d registro %d evento(s) CRITICAL en %s.",
                event.getPatientId(), event.getCriticalEventCount(), event.getWindowDescription()
        );

        return new NotificationResult("NOTIFIED", event.getPatientId(), channel, priority, message);
    }

    private String resolvePriority(long criticalEventCount) {
        if (criticalEventCount >= 4) {
            return "URGENTE";
        }
        if (criticalEventCount >= 2) {
            return "ALTA";
        }
        return "NORMAL";
    }

    private String resolveChannel(String priority) {
        // Regla simple de negocio: prioridad URGENTE escala a llamada
        // telefonica ademas de push, para asegurar que se atienda de
        // inmediato.
        return "URGENTE".equals(priority) ? "PUSH+LLAMADA" : "PUSH";
    }
}
