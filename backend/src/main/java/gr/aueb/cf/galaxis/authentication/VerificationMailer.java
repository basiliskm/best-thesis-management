package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.dto.MailLanguage;
import gr.aueb.cf.galaxis.model.VerificationPurpose;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
public class VerificationMailer {
    private final MailSender mailSender;
    private final String from;

    public VerificationMailer(MailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCodeIssued(VerificationCodeIssued event) {
        boolean greek = MailLanguage.GREEK.equals(event.language());
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject(subject(event.purpose(), greek));
        message.setText(body(event.purpose(), event.code(), greek));
        try {
            mailSender.send(message);
            log.info("Verification email sent uuid={}", event.verificationId());
        } catch (MailException e) {
            log.error("Verification email failed uuid={}: {}", event.verificationId(), e.getMessage());
        }
    }

    static String subject(VerificationPurpose purpose, boolean greek) {
        return switch (purpose) {
            case SIGNUP -> greek ? "GalAxis: ο κωδικός της εγγραφής σου" : "GalAxis: your sign-up code";
            case PASSWORD_RESET -> greek ? "GalAxis: κωδικός για νέο κωδικό πρόσβασης" : "GalAxis: your password reset code";
        };
    }

    static String body(VerificationPurpose purpose, String code, boolean greek) {
        long minutes = VerificationService.CODE_VALID_FOR.toMinutes();
        if (greek) {
            String intro = purpose == VerificationPurpose.SIGNUP
                    ? "ο κωδικός για την εγγραφή σου στο GalAxis είναι:"
                    : "ζητήθηκε νέος κωδικός πρόσβασης για τον λογαριασμό σου στο GalAxis. Ο κωδικός επιβεβαίωσης είναι:";
            String ignore = purpose == VerificationPurpose.SIGNUP
                    ? "Αν δεν ζήτησες εσύ εγγραφή, αγνόησε αυτό το μήνυμα."
                    : "Αν δεν το ζήτησες εσύ, αγνόησε αυτό το μήνυμα: ο κωδικός πρόσβασής σου δεν αλλάζει.";
            return "Γεια σου,\n\n" + intro + "\n\n    " + code + "\n\n"
                    + "Ισχύει για " + minutes + " λεπτά. " + ignore + "\n\n"
                    + "GalAxis · Βρες τη θέση σου στο σύμπαν\n";
        }
        String intro = purpose == VerificationPurpose.SIGNUP
                ? "your GalAxis sign-up code is:"
                : "a new password was requested for your GalAxis account. Your confirmation code is:";
        String ignore = purpose == VerificationPurpose.SIGNUP
                ? "If you did not sign up, ignore this email."
                : "If it was not you, ignore this email: your password does not change.";
        return "Hi,\n\n" + intro + "\n\n    " + code + "\n\n"
                + "It is valid for " + minutes + " minutes. " + ignore + "\n\n"
                + "GalAxis · Find Your Career Universe\n";
    }
}
