package gr.aueb.cf.galaxis.authentication;

import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Clock;
import java.time.LocalDate;

@Component
@Slf4j
public class VerificationMailer {
    private final HtmlMailSender mailSender;
    private final Clock clock;

    public VerificationMailer(HtmlMailSender mailSender, Clock clock) {
        this.mailSender = mailSender;
        this.clock = clock;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCodeIssued(VerificationCodeIssued event) {
        VerificationMail mail = VerificationMail.of(event.purpose(), event.code(), event.language(),
                VerificationService.CODE_VALID_FOR.toMinutes(), LocalDate.now(clock).getYear());
        try {
            mailSender.send(event.email(), mail.subject(), mail.text(), mail.html());
            log.info("Verification email sent uuid={}", event.verificationId());
        } catch (MailException e) {
            log.error("Verification email failed uuid={}: {}", event.verificationId(), e.getMessage());
        }
    }
}
