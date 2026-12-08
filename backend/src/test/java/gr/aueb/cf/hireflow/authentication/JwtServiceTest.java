package gr.aueb.cf.hireflow.authentication;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String KEY = Base64.getEncoder()
            .encodeToString("a-test-key-that-is-at-least-32-bytes-long!".getBytes());
    private static final String OTHER_KEY = Base64.getEncoder()
            .encodeToString("another-test-key-also-32-bytes-or-longer!!".getBytes());

    private static JwtService service(String key, long expirationMillis) {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secretKey", key);
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", expirationMillis);
        return jwtService;
    }

    @Test
    void theSubjectComesBackFromAValidToken() {
        JwtService jwtService = service(KEY, 60_000);

        String token = jwtService.generateToken("8f6c1c1e-0000-4000-8000-000000000001", "CANDIDATE");

        assertThat(jwtService.extractSubject(token)).isEqualTo("8f6c1c1e-0000-4000-8000-000000000001");
    }

    @Test
    void anExpiredTokenIsRejected() {
        JwtService jwtService = service(KEY, -1_000);   // έληξε πριν από ένα δευτερόλεπτο

        String token = jwtService.generateToken("any", "CANDIDATE");

        assertThatThrownBy(() -> jwtService.extractSubject(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void aTokenSignedWithAnotherKeyIsRejected() {
        String forged = service(OTHER_KEY, 60_000).generateToken("any", "ADMIN");

        assertThatThrownBy(() -> service(KEY, 60_000).extractSubject(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void aChangedPayloadBreaksTheSignature() {
        JwtService jwtService = service(KEY, 60_000);
        String[] parts = jwtService.generateToken("any", "CANDIDATE").split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1])).replace("CANDIDATE", "ADMIN");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes()) + "." + parts[2];

        assertThatThrownBy(() -> jwtService.extractSubject(tampered)).isInstanceOf(JwtException.class);
    }
}
