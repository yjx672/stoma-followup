package com.hospital.stoma.security;

import com.hospital.stoma.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Date;

@Service
public class JwtService {
    private final AppProperties props;
    private final SecretKey key;

    public JwtService(AppProperties props) {
        this.props = props;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(props.getJwtSecret().getBytes(StandardCharsets.UTF_8));
            this.key = Keys.hmacShaKeyFor(Arrays.copyOf(digest, 32));
        } catch (Exception e) {
            throw new IllegalStateException("JWT 密钥初始化失败", e);
        }
    }

    public String createToken(Long userId, String role, Long deptId, Integer tokenVersion) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + props.getJwtExpireMinutes() * 60_000L);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("userId", String.valueOf(userId))
                .claim("role", role)
                .claim("deptId", deptId == null ? null : String.valueOf(deptId))
                .claim("tokenVersion", tokenVersion == null ? 1 : tokenVersion)
                .issuedAt(now)
                .expiration(exp)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public long expiresInSeconds() {
        return props.getJwtExpireMinutes() * 60L;
    }

    public boolean shouldRenew(Claims claims) {
        Date exp = claims.getExpiration();
        if (exp == null) return false;
        long remainMs = exp.getTime() - System.currentTimeMillis();
        return remainMs > 0 && remainMs < props.getJwtRenewThresholdMinutes() * 60_000L;
    }
}