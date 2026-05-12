package com.nutrition.common.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    @Value("${app.jwt.secret}")
    private String secret;
    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    public String generateAccessToken(String email) {
        return Jwts.builder().subject(email).signWith(getKey())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .compact();
    }

    public String extractEmail(String token) {
        return Jwts.parser().verifyWith(getKey()).build().parseSignedClaims(token)
                .getPayload().getSubject();
    }

    public Boolean isAccessTokenValid(String token, String email){
        try {
            var claims = Jwts.parser().
                    verifyWith(getKey()).
                    build().
                    parseSignedClaims(token).
                    getPayload();
            return claims.getSubject().equals(email);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

}
