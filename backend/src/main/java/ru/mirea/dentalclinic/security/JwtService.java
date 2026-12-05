package ru.mirea.dentalclinic.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import ru.mirea.dentalclinic.config.AppProperties;
import ru.mirea.dentalclinic.domain.Role;
import ru.mirea.dentalclinic.domain.UserAccount;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/** Короткоживущий access JWT (HS256). Актуальные роли всегда берутся из базы. */
@Component
public class JwtService {

    private final SecretKey key;
    private final String issuer;
    private final Duration accessTtl;
    private final Clock clock;

    public JwtService(AppProperties props, Clock clock) {
        byte[] secret = Decoders.BASE64.decode(props.jwt().secretBase64());
        if (secret.length < 32) {
            throw new IllegalStateException("JWT_SECRET_BASE64 должен содержать не менее 32 байт (256 бит)");
        }
        this.key = Keys.hmacShaKeyFor(secret);
        this.issuer = props.jwt().issuer();
        this.accessTtl = Duration.ofMinutes(props.jwt().accessMinutes());
        this.clock = clock;
    }

    public String createAccessToken(UserAccount user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .issuer(issuer)
                .subject(user.getId().toString())
                .id(UUID.randomUUID().toString())
                .claim("roles", user.getRoles().stream().map(Role::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .signWith(key)
                .compact();
    }

    /** Проверяет подпись, издателя и срок действия. Бросает JwtException при любой проблеме. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long accessTtlSeconds() {
        return accessTtl.toSeconds();
    }
}
