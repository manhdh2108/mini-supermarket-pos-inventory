package com.pse.minisupermarket.security;

import com.pse.minisupermarket.config.AppProperties;
import com.pse.minisupermarket.entity.User;
import com.pse.minisupermarket.entity.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final AppProperties appProperties;
    private final Clock clock;

    public String generateToken(User user) {
        Instant now = clock.instant();
        Instant expiry = now.plusSeconds(appProperties.getJwt().getTtlSeconds());
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    public Optional<CurrentUser> parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String username = claims.getSubject();
            Number uid = claims.get("uid", Number.class);
            String roleStr = claims.get("role", String.class);
            if (username == null || uid == null || roleStr == null) {
                return Optional.empty();
            }
            return Optional.of(new CurrentUser(uid.longValue(), username, UserRole.valueOf(roleStr)));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getTtlSeconds() {
        return appProperties.getJwt().getTtlSeconds();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
