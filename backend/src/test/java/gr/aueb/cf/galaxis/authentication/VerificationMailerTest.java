package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.model.VerificationPurpose;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class VerificationMailerTest {

    private final MailSender mailSender = mock(MailSender.class);
    private final VerificationMailer mailer = new VerificationMailer(mailSender, "GalAxis <no-reply@galaxis.local>");

    private SimpleMailMessage sent(VerificationPurpose purpose, String language) {
        mailer.onCodeIssued(new VerificationCodeIssued(UUID.randomUUID(), purpose, "maria@example.com", "48213",
                language));
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        return message.getValue();
    }

    @Test
    void aGreekSignupEmail() {
        SimpleMailMessage mail = sent(VerificationPurpose.SIGNUP, "el");

        assertThat(mail.getFrom()).isEqualTo("GalAxis <no-reply@galaxis.local>");
        assertThat(mail.getTo()).containsExactly("maria@example.com");
        assertThat(mail.getSubject()).isEqualTo("GalAxis: ο κωδικός της εγγραφής σου");
        assertThat(mail.getText()).contains("48213").contains("10 λεπτά").contains("εγγραφή");
    }

    @Test
    void anEnglishResetEmailAndEnglishWhenTheLanguageIsMissing() {
        SimpleMailMessage mail = sent(VerificationPurpose.PASSWORD_RESET, null);

        assertThat(mail.getSubject()).isEqualTo("GalAxis: your password reset code");
        assertThat(mail.getText()).contains("48213").contains("10 minutes").contains("does not change");
    }

    @Test
    void aFailedSendIsLoggedNotThrown() {
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> mailer.onCodeIssued(new VerificationCodeIssued(UUID.randomUUID(),
                VerificationPurpose.SIGNUP, "maria@example.com", "48213", "en"))).doesNotThrowAnyException();
    }
}
