package gr.aueb.cf.galaxis.authentication;

import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class WelcomeMailerTest {

    private final HtmlMailSender mailSender = mock(HtmlMailSender.class);
    private final WelcomeMailer mailer = new WelcomeMailer(mailSender, "http://localhost:4200",
            Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneId.of("Europe/Athens")));
    private final CandidateRegistered event =
            new CandidateRegistered(UUID.randomUUID(), "maria@example.com", "Maria", "maria_p", List.of("Backend"), "el");

    @Test
    void sendsTheWelcomeToTheNewCandidate() {
        mailer.onCandidateRegistered(event);

        verify(mailSender).send(eq("maria@example.com"), eq("Καλώς ήρθες στο GalAxis, Maria!"),
                contains("maria_p"), contains("9 Δεκεμβρίου 2026"));
    }

    @Test
    void aFailedSendIsLoggedNotThrown() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(), any(), any(), any());

        assertThatCode(() -> mailer.onCandidateRegistered(event)).doesNotThrowAnyException();
    }
}
