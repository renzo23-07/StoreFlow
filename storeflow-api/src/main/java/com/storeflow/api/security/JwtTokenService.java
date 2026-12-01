package com.storeflow.api.security;

import com.nimbusds.jwt.JWTClaimsSet;
import com.storeflow.api.identity.dto.AuthResponse;
import com.storeflow.api.identity.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final Duration expiration;

    public JwtTokenService(
            JwtEncoder jwtEncoder,
            @Value("${storeflow.jwt.issuer}") String issuer,
            @Value("${storeflow.jwt.expiration-minutes}") long expirationMinutes
    )
    {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expiration = Duration.ofMinutes(expirationMinutes);
    }

    public AuthResponse generateToken(User user)
    {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(expiration))
                .build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(claims)
        ).getTokenValue();

        return new AuthResponse(
                token,
                "Bearer",
                expiration.toSeconds(),
                user.getId(),
                user.getFullName()
        );
    }

}
