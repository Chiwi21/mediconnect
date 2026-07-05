package com.mediconnect.lambda.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.Properties;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;

/**
 * PUENTE Kafka -> Lambda (NO es parte de la funcion Lambda en si; es un
 * proceso auxiliar, corto y desechable, que demuestra el patron de
 * "invocacion por evento" sin necesitar infraestructura AWS real de
 * Event Source Mapping para Kafka/MSK, que LocalStack Community no
 * soporta de forma nativa).
 *
 * Que hace:
 *  1. Se conecta al mismo Kafka de Docker Compose y escucha el topico
 *     "critical-alerts" (el que publica el Speed Layer de Kafka Streams
 *     en emergency-service).
 *  2. Por cada mensaje que llega, invoca la funcion Lambda
 *     "emergency-alert-lambda" ya desplegada en LocalStack, mandandole
 *     el mensaje como "event" (Payload), exactamente como lo haria AWS
 *     si Kafka fuera un event source configurado nativamente.
 *  3. Imprime la respuesta de la Lambda en consola.
 *
 * Uso: se ejecuta como un proceso aparte (java -jar ... o mvn exec:java),
 * en su propia terminal, mientras generas eventos de emergencia desde el
 * frontend/Swagger. Ver docs/LAMBDA-TESTING-GUIDE.md para el paso a paso.
 */
public class KafkaAlertBridge {

    private static final String TOPIC = "critical-alerts";

    public static void main(String[] args) throws IOException, InterruptedException {
        String kafkaBootstrapServers = System.getenv().getOrDefault("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092");
        String localstackEndpoint = System.getenv().getOrDefault("LOCALSTACK_ENDPOINT", "http://localhost:4566");
        String functionName = System.getenv().getOrDefault("LAMBDA_FUNCTION_NAME", "emergency-alert-lambda");

        System.out.println("[KafkaAlertBridge] Conectando a Kafka en " + kafkaBootstrapServers);
        System.out.println("[KafkaAlertBridge] Invocara la Lambda '" + functionName + "' en " + localstackEndpoint);

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaBootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "emergency-alert-lambda-bridge");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(Collections.singletonList(TOPIC));
            System.out.println("[KafkaAlertBridge] Escuchando topico '" + TOPIC + "'... (Ctrl+C para detener)");

            while (true) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
                for (ConsumerRecord<String, String> record : records) {
                    System.out.println("[KafkaAlertBridge] Alerta recibida de Kafka: " + record.value());
                    invokeLambda(httpClient, localstackEndpoint, functionName, record.value());
                }
            }
        }
    }

    private static void invokeLambda(HttpClient httpClient, String endpoint, String functionName, String payload)
            throws IOException, InterruptedException {

        String invokeUrl = endpoint + "/2015-03-31/functions/" + functionName + "/invocations";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(invokeUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("[KafkaAlertBridge] Lambda invocada -> status=" + response.statusCode()
                + ", respuesta=" + response.body());
    }
}
