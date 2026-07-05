package com.mediconnect.lambda.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.LambdaLogger;
import com.mediconnect.lambda.model.CriticalAlertEvent;
import com.mediconnect.lambda.model.NotificationResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Test unitario puro del handler de la funcion Lambda. No requiere
 * Spring, Docker, ni LocalStack: es exactamente el tipo de prueba rapida
 * y aislada que el modelo de programacion serverless facilita (la
 * funcion no tiene dependencias de infraestructura embebidas).
 */
class EmergencyAlertHandlerTest {

    private final EmergencyAlertHandler handler = new EmergencyAlertHandler();

    /** Context "falso" minimo, solo con un logger que no hace nada. */
    private final Context fakeContext = new Context() {
        @Override public String getAwsRequestId() { return "test-request-id"; }
        @Override public String getLogGroupName() { return "test-log-group"; }
        @Override public String getLogStreamName() { return "test-log-stream"; }
        @Override public String getFunctionName() { return "emergency-alert-lambda"; }
        @Override public String getFunctionVersion() { return "1"; }
        @Override public String getInvokedFunctionArn() { return "arn:aws:lambda:local:000000000000:function:emergency-alert-lambda"; }
        @Override public com.amazonaws.services.lambda.runtime.CognitoIdentity getIdentity() { return null; }
        @Override public com.amazonaws.services.lambda.runtime.ClientContext getClientContext() { return null; }
        @Override public int getRemainingTimeInMillis() { return 30000; }
        @Override public int getMemoryLimitInMB() { return 512; }
@Override public LambdaLogger getLogger() {
            return new LambdaLogger() {
                @Override
                public void log(String message) {
                    // no-op en tests
                }

                @Override
                public void log(byte[] message) {
                    // no-op en tests
                }
            };
        }    };

    @Test
    void deberiaNotificarConPrioridadUrgenteSiHayCuatroOMasEventosCriticos() {
        CriticalAlertEvent event = new CriticalAlertEvent();
        event.setPatientId(1L);
        event.setCriticalEventCount(4);
        event.setWindowDescription("Ventana de 5 minutos");
        event.setDetectedAt("2026-07-02T22:00:00");

        NotificationResult result = handler.handleRequest(event, fakeContext);

        assertEquals("NOTIFIED", result.getStatus());
        assertEquals("URGENTE", result.getPriority());
        assertEquals("PUSH+LLAMADA", result.getChannel());
        assertEquals(1L, result.getPatientId());
    }

    @Test
    void deberiaNotificarConPrioridadAltaSiHayDosOTresEventosCriticos() {
        CriticalAlertEvent event = new CriticalAlertEvent();
        event.setPatientId(2L);
        event.setCriticalEventCount(2);
        event.setWindowDescription("Ventana de 5 minutos");

        NotificationResult result = handler.handleRequest(event, fakeContext);

        assertEquals("ALTA", result.getPriority());
        assertEquals("PUSH", result.getChannel());
    }

    @Test
    void deberiaRetornarErrorSiFaltaElPatientId() {
        CriticalAlertEvent event = new CriticalAlertEvent();
        event.setCriticalEventCount(3);
        // patientId deliberadamente sin asignar (null)

        NotificationResult result = handler.handleRequest(event, fakeContext);

        assertEquals("ERROR", result.getStatus());
        assertNull(result.getPatientId());
    }

    @Test
    void deberiaRetornarErrorSiElEventoEsNulo() {
        NotificationResult result = handler.handleRequest(null, fakeContext);

        assertEquals("ERROR", result.getStatus());
    }
}
