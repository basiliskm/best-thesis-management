package gr.aueb.cf.galaxis.authentication;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.List;

@Service
public class JwtService {
    private static final String ISSUER = "galaxis";
    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_ROLES = "roles";

    @Value("${app.security.secret-key}")
    private String secretKey;

    @Value("${app.security.jwt-expiration}")
    private long jwtExpiration;

    public String generateToken(String subject, Long userId, List<String> roles) {
        return generateToken(subject, userId, roles, java.time.Instant.now());
    }

    // Μετά από αλλαγή κωδικού το token ξεκινά από το tokensValidAfter, που μπορεί να είναι ως 1″ μπροστά.
    public String generateToken(String subject, Long userId, List<String> roles, java.time.Instant issuedAt) {
        long now = Math.max(System.currentTimeMillis(), issuedAt.toEpochMilli());
        return Jwts.builder()
                .claim(CLAIM_USER_ID, userId)
                .claim(CLAIM_ROLES, roles)
                .setIssuer(ISSUER)
                .setSubject(subject)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + jwtExpiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .requireIssuer(ISSUER)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractSubject(String token) {
        return parse(token).getSubject();
    }

    public long getExpirationMillis() {
        return jwtExpiration;
    }

    private Key getSignInKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }
}
