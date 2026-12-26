package com.medicare.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.medicare.entity.Role;
import com.medicare.entity.User;

class JwtTokenServiceTest {

    private final SecretKey secretKey = new SecretKeySpec(
            Base64.getDecoder().decode("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="),
            "HmacSHA256");

    @Test
    void createToken_shouldIncludeUserIdentityRoleAndExpiry() {
        JwtTokenService tokenService = new JwtTokenService(
                NimbusJwtEncoder.withSecretKey(secretKey).build(), Duration.ofMinutes(15));
        JwtDecoderFixture fixture = new JwtDecoderFixture(secretKey);

        User user = new User();
        user.setEmail("patient@example.com");
        Role role = new Role("PATIENT");
        user.setRole(role);

        Jwt decoded = fixture.decoder.decode(tokenService.createToken(user));

        assertEquals("patient@example.com", decoded.getSubject());
        assertEquals("PATIENT", decoded.getClaimAsStringList("roles").getFirst());
        assertEquals(Duration.ofMinutes(15).toSeconds(),
                decoded.getExpiresAt().getEpochSecond() - decoded.getIssuedAt().getEpochSecond());
    }

    @Test
    void decoder_shouldRejectTokenSignedByDifferentKey() {
        JwtTokenService tokenService = new JwtTokenService(
                NimbusJwtEncoder.withSecretKey(secretKey).build(), Duration.ofMinutes(15));
        User user = new User();
        user.setEmail("patient@example.com");
        user.setRole(new Role("PATIENT"));

        SecretKey otherKey = new SecretKeySpec(new byte[32], "HmacSHA256");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(otherKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        assertThrows(JwtException.class, () -> decoder.decode(tokenService.createToken(user)));
    }

    private static class JwtDecoderFixture {
        private final NimbusJwtDecoder decoder;

        private JwtDecoderFixture(SecretKey secretKey) {
            decoder = NimbusJwtDecoder.withSecretKey(secretKey)
                    .macAlgorithm(MacAlgorithm.HS256)
                    .build();
        }
    }
}
