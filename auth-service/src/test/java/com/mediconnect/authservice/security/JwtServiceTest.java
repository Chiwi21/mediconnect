package com.mediconnect.authservice.security;

import com.mediconnect.authservice.entity.Role;
import com.mediconnect.authservice.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test unitario de JwtService: genera un token real, lo decodifica y
 * valida sus claims. No requiere levantar el contexto de Spring (no usa
 * @SpringBootTest) - los valores de @Value se inyectan manualmente con
 * ReflectionTestUtils, lo que mantiene el test rapido y sin dependencias
 * de base de datos ni de un application.yml cargado.
 */
class JwtServiceTest {

    private JwtService jwtService;

    private static final String TEST_SECRET = "test-secret-key-at-least-32-characters-long-for-hmac-sha256";
    private static final long TEST_EXPIRATION_MS = 3600000; // 1 hora

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtService, "expirationMs", TEST_EXPIRATION_MS);
    }

    private User buildUser(String email, Role role) {
        return User.builder()
                .id(1L)
                .fullName("Usuario de Prueba")
                .email(email)
                .password("hash-irrelevante-para-este-test")
                .role(role)
                .enabled(true)
                .build();
    }

    @Test
    void deberiaGenerarUnTokenNoVacio() {
        User user = buildUser("admin@mediconnect.com", Role.ADMIN);

        String token = jwtService.generateToken(user, Role.ADMIN.name());

        assertNotNull(token);
        assertFalse(token.isBlank());
        // Un JWT tiene 3 partes separadas por punto: header.payload.signature
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void deberiaExtraerElEmailCorrectoDelToken() {
        User user = buildUser("doctor@mediconnect.com", Role.DOCTOR);

        String token = jwtService.generateToken(user, Role.DOCTOR.name());
        String extractedUsername = jwtService.extractUsername(token);

        assertEquals("doctor@mediconnect.com", extractedUsername);
    }

    @Test
    void deberiaExtraerElRolCorrectoDelToken() {
        User user = buildUser("paciente@mediconnect.com", Role.PATIENT);

        String token = jwtService.generateToken(user, Role.PATIENT.name());
        String extractedRole = jwtService.extractRole(token);

        assertEquals("PATIENT", extractedRole);
    }

    @Test
    void deberiaValidarUnTokenCorrectoParaElMismoUsuario() {
        User user = buildUser("admin@mediconnect.com", Role.ADMIN);

        String token = jwtService.generateToken(user, Role.ADMIN.name());

        assertTrue(jwtService.isTokenValid(token, user));
    }

    @Test
    void noDeberiaValidarUnTokenParaUnUsuarioDistinto() {
        User original = buildUser("admin@mediconnect.com", Role.ADMIN);
        User otro = buildUser("otro@mediconnect.com", Role.PATIENT);

        String token = jwtService.generateToken(original, Role.ADMIN.name());

        assertFalse(jwtService.isTokenValid(token, otro));
    }

    @Test
    void noDeberiaValidarUnTokenFirmadoConOtraClave() {
        User user = buildUser("admin@mediconnect.com", Role.ADMIN);
        String token = jwtService.generateToken(user, Role.ADMIN.name());

        // Simula al API Gateway con una clave secreta DISTINTA (configuracion
        // incorrecta/desincronizada): la validacion debe fallar con una
        // excepcion de firma invalida, nunca pasar silenciosamente.
        JwtService gatewayWithWrongSecret = new JwtService();
        ReflectionTestUtils.setField(gatewayWithWrongSecret, "secretKey", "una-clave-completamente-diferente-de-32-caracteres");
        ReflectionTestUtils.setField(gatewayWithWrongSecret, "expirationMs", TEST_EXPIRATION_MS);

        assertThrows(Exception.class, () -> gatewayWithWrongSecret.extractUsername(token));
    }
}
