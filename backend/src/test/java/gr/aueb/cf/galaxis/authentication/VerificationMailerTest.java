package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.VerificationPurpose;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class VerificationMailerTest {

    private final HtmlMailSender mailSender = mock(HtmlMailSender.class);
    private final VerificationMailer mailer = new VerificationMailer(mailSender,
            Clock.fixed(Instant.parse("2026-12-09T10:00:00Z"), ZoneId.of("Europe/Athens")));
    private final VerificationCodeIssued event = new VerificationCodeIssued(UUID.randomUUID(),
            VerificationPurpose.SIGNUP, "maria@example.com", "48213", "el");

    @Test
    void sendsTheCodeToTheAddressInTheLanguageOfTheScreen() {
        mailer.onCodeIssued(event);

        verify(mailSender).send(eq("maria@example.com"), eq("GalAxis: ο κωδικός της εγγραφής σου"),
                contains("48213"), contains("Κωδικός εκτόξευσης"));
    }

    @Test
    void aFailedSendIsLoggedNotThrown() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(), any(), any(), any());

        assertThatCode(() -> mailer.onCodeIssued(event)).doesNotThrowAnyException();
    }
}
