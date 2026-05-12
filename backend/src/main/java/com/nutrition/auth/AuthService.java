package com.nutrition.auth;

import com.nutrition.auth.dto.request.LoginRequest;
import com.nutrition.auth.dto.request.RegisterRequest;
import com.nutrition.auth.dto.response.AuthResponse;
import com.nutrition.common.security.JwtService;
import com.nutrition.user.User;
import com.nutrition.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private SecureRandom secureRandom = new SecureRandom();
    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    public AuthService(UserRepository userRepository,
                       JwtService jwtService,
                       PasswordEncoder passwordEncoder, UserSessionRepository userSessionRepository) {
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    public AuthResponse register(RegisterRequest registerRequest) {
        String email = registerRequest.getEmail();
        boolean isEmailTaken = userRepository.findByEmail(email).isPresent();

        if (isEmailTaken) {
            throw new RuntimeException("Invalid email or Password");
        }
        String hashedPassword = passwordEncoder.encode(registerRequest.getPassword());
        User user = new User();
        user.setEmail(registerRequest.getEmail());
        user.setPasswordHash(hashedPassword);
        user.setDisplayName(registerRequest.getDisplayName());
        user.setTimezone(registerRequest.getTimezone());
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(email);
        String refreshToken = generateRefreshToken();
        UserSession newUserSession = newUserSession(refreshToken, user.getId());
        userSessionRepository.save(newUserSession);

        return AuthResponse.builder().accessToken(accessToken).refreshToken(refreshToken).build();
    }

    public AuthResponse login(LoginRequest loginRequest) {
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {
            userSessionRepository.deleteByUserId(user.getId());

            String refreshToken = generateRefreshToken();
            UserSession newUserSession = newUserSession(refreshToken, user.getId());
            userSessionRepository.save(newUserSession);

            String accessToken = jwtService.generateAccessToken(user.getEmail());
            return AuthResponse.builder().accessToken(accessToken).refreshToken(refreshToken).build();
        } else {
            throw new RuntimeException("Invalid Password");
        }
    }

    public AuthResponse refresh(String refreshToken) {
        UserSession userSession = userSessionRepository.findByRefreshTokenHash(hashToken(refreshToken))
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (userSession.getExpiresAt().isBefore(Instant.now())){
            userSessionRepository.deleteByRefreshTokenHash(userSession.getRefreshTokenHash());
            throw new RuntimeException("Refresh token expired");
        } else {
            User user = userRepository.findById(userSession.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            String accessToken = jwtService.generateAccessToken(user.getEmail());
            userSessionRepository.deleteByRefreshTokenHash(userSession.getRefreshTokenHash());
            String newRefreshToken = generateRefreshToken();
            UserSession newUserSession = newUserSession(newRefreshToken, user.getId());
            userSessionRepository.save(newUserSession);
            return AuthResponse.builder().accessToken(accessToken).refreshToken(newRefreshToken).build();
        }
    }


    private String generateRefreshToken() {
        byte[] bytes = new byte[32];

        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String hashToken(String rawToken){
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashBytes);
        } catch( NoSuchAlgorithmException e){
            throw new RuntimeException("SHA-256 not available", e);
        }
    }

    private UserSession newUserSession(String refreshToken, Long userId) {
        UserSession newUserSession = new UserSession();
        newUserSession.setUserId(userId);
        newUserSession.setRefreshTokenHash(hashToken(refreshToken));
        newUserSession.setExpiresAt(new Date(System.currentTimeMillis() + refreshExpirationMs).toInstant());
        return newUserSession;
    }


}
