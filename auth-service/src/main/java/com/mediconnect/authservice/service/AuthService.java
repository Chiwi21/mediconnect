package com.mediconnect.authservice.service;

import com.mediconnect.authservice.dto.AuthResponse;
import com.mediconnect.authservice.dto.LoginRequest;
import com.mediconnect.authservice.dto.RegisterRequest;
import com.mediconnect.authservice.entity.User;
import com.mediconnect.authservice.exception.EmailAlreadyExistsException;
import com.mediconnect.authservice.repository.UserRepository;
import com.mediconnect.authservice.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("Ya existe un usuario registrado con ese email");
        }

        User user = User.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                // BCrypt genera un hash con salt aleatorio; nunca se guarda la
                // contrasena en texto plano.
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .build();

        userRepository.save(user);

        String token = jwtService.generateToken(user, user.getRole().name());
        return buildAuthResponse(token, user.getEmail(), user.getRole().name());
    }

    public AuthResponse login(LoginRequest request) {
        // AuthenticationManager delega en CustomUserDetailsService +
        // PasswordEncoder para validar las credenciales. Si fallan,
        // lanza BadCredentialsException (manejada en GlobalExceptionHandler).
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalStateException("Usuario no encontrado tras autenticacion"));

        String token = jwtService.generateToken(user, user.getRole().name());
        return buildAuthResponse(token, user.getEmail(), user.getRole().name());
    }

    private AuthResponse buildAuthResponse(String token, String email, String role) {
        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .email(email)
                .role(role)
                .expiresInMs(expirationMs)
                .build();
    }
}
