package com.truthlens.api.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;

@Service
public class JwtService {
    private final JwtEncoder encoder;
    private final String issuer;
    private final long accessTtlSeconds;

    public JwtService(@Value("${truthlens.jwt.secret}") String secret,
                      @Value("${truthlens.jwt.issuer}") String issuer,
                      @Value("${truthlens.jwt.access-ttl-seconds:900}") long accessTtlSeconds) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) throw new IllegalStateException("JWT_SECRET must contain at least 32 UTF-8 bytes.");
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        this.encoder = new org.springframework.security.oauth2.jwt.NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.issuer = issuer;
        this.accessTtlSeconds = accessTtlSeconds;
    }

    public IssuedToken issue(Long userId, Collection<String> roles) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessTtlSeconds);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .issuedAt(now)
            .expiresAt(expiresAt)
            .subject(userId.toString())
            .claim("roles", roles)
            .build();
        String token = encoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    public record IssuedToken(String value, Instant expiresAt) {}
}
