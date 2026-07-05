package com.mediconnect.authservice.config;

import com.mediconnect.authservice.security.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuracion de seguridad del Auth Service.
 *
 * Este servicio en si mismo NO valida JWT (no lo necesita: es quien los
 * EMITE). Sus unicos endpoints publicos son /auth/register y /auth/login;
 * todo lo demas queda bloqueado. La proteccion via JWT del resto de la
 * plataforma (Patient/Medical Service) ocurre en el API Gateway.
 *
 * Las contrasenas se almacenan siempre con BCrypt (hash con salt
 * aleatorio incorporado, resistente a ataques de fuerza bruta y rainbow
 * tables), nunca en texto plano ni con hashes reversibles como MD5/SHA1.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        // Factor de trabajo 10 (default): balance razonable entre
        // seguridad y tiempo de computo para un proyecto academico.
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
        .requestMatchers(
                "/api/v1/auth/register",
                "/api/v1/auth/login",
                "/v3/api-docs/**",
                "/swagger-ui/**",
                "/swagger-ui.html",
                "/actuator/**"
        ).permitAll()
        .anyRequest().authenticated()
)
                .authenticationProvider(authenticationProvider());

        return http.build();
    }
}
