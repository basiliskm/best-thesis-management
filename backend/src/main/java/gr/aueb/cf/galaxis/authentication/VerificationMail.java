package gr.aueb.cf.galaxis.authentication;

import gr.aueb.cf.galaxis.dto.MailLanguage;
import gr.aueb.cf.galaxis.model.VerificationPurpose;

import java.util.HashMap;
import java.util.Map;

public record VerificationMail(String subject, String html, String text) {
    private static final Map<String, String> EL = Map.ofEntries(
            Map.entry("tagline", "Βρες τη θέση σου στο σύμπαν"),
            Map.entry("validity", "Ισχύει για %d λεπτά"),
            Map.entry("secretTitle", "Κράτησέ τον για τον εαυτό σου."),
            Map.entry("secretText", "Μην τον δώσεις σε κανέναν: το GalAxis δεν θα σου τον ζητήσει ποτέ με "
                    + "τηλέφωνο, μήνυμα ή email."),
            Map.entry("footer", "Έλαβες αυτό το email επειδή ζητήθηκε κωδικός στο GalAxis για αυτή τη διεύθυνση. "
                    + "Είναι αυτόματο μήνυμα: μην απαντήσεις σε αυτό."),
            // εγγραφή
            Map.entry("SIGNUP.subject", "GalAxis: ο κωδικός της εγγραφής σου"),
            Map.entry("SIGNUP.headline", "Ένα βήμα πριν την εκτόξευση"),
            Map.entry("SIGNUP.intro", "Επιβεβαίωσε ότι αυτό το email είναι δικό σου, και ο λογαριασμός σου "
                    + "στο GalAxis είναι σχεδόν έτοιμος."),
            Map.entry("SIGNUP.codeLabel", "Κωδικός εκτόξευσης"),
            Map.entry("SIGNUP.howTo", "Γράψε τον στο παράθυρο της εγγραφής, εκεί όπου τον ζήτησες."),
            Map.entry("SIGNUP.preheader", "Ο κωδικός της εγγραφής σου: %s"),
            Map.entry("SIGNUP.textIntro", "ο κωδικός για την εγγραφή σου στο GalAxis είναι:"),
            Map.entry("SIGNUP.ignore", "Αν δεν ζήτησες εσύ εγγραφή, αγνόησε αυτό το μήνυμα."),
            // «Ξέχασες τον κωδικό;»
            Map.entry("PASSWORD_RESET.subject", "GalAxis: κωδικός για νέο κωδικό πρόσβασης"),
            Map.entry("PASSWORD_RESET.headline", "Πίσω στην τροχιά σου"),
            Map.entry("PASSWORD_RESET.intro", "Ζητήθηκε νέος κωδικός πρόσβασης για τον λογαριασμό σου στο GalAxis. "
                    + "Με αυτόν τον κωδικό διαλέγεις καινούργιο."),
            Map.entry("PASSWORD_RESET.codeLabel", "Κωδικός επιβεβαίωσης"),
            Map.entry("PASSWORD_RESET.howTo", "Γράψε τον στο παράθυρο του «Ξέχασες τον κωδικό;», εκεί όπου τον "
                    + "ζήτησες."),
            Map.entry("PASSWORD_RESET.preheader", "Ο κωδικός επιβεβαίωσης: %s"),
            Map.entry("PASSWORD_RESET.textIntro", "ζητήθηκε νέος κωδικός πρόσβασης για τον λογαριασμό σου στο "
                    + "GalAxis. Ο κωδικός επιβεβαίωσης είναι:"),
            Map.entry("PASSWORD_RESET.ignore", "Αν δεν το ζήτησες εσύ, αγνόησε αυτό το μήνυμα: ο κωδικός "
                    + "πρόσβασής σου δεν αλλάζει."),
            // αλλαγή email
            Map.entry("EMAIL_CHANGE.subject", "GalAxis: επιβεβαίωσε το νέο σου email"),
            Map.entry("EMAIL_CHANGE.headline", "Νέα διεύθυνση στο σύμπαν"),
            Map.entry("EMAIL_CHANGE.intro", "Ζητήθηκε αυτό το email να γίνει το νέο email του λογαριασμού σου "
                    + "στο GalAxis."),
            Map.entry("EMAIL_CHANGE.codeLabel", "Κωδικός επιβεβαίωσης"),
            Map.entry("EMAIL_CHANGE.howTo", "Γράψε τον στη σελίδα «Ο λογαριασμός μου», εκεί όπου τον ζήτησες."),
            Map.entry("EMAIL_CHANGE.preheader", "Ο κωδικός επιβεβαίωσης: %s"),
            Map.entry("EMAIL_CHANGE.textIntro", "ζητήθηκε αυτό το email να γίνει το νέο email του λογαριασμού σου "
                    + "στο GalAxis. Ο κωδικός επιβεβαίωσης είναι:"),
            Map.entry("EMAIL_CHANGE.ignore", "Αν δεν το ζήτησες εσύ, αγνόησε αυτό το μήνυμα: κανένας "
                    + "λογαριασμός δεν αλλάζει."),
            Map.entry("hi", "Γεια σου,"),
            Map.entry("textValidity", "Ισχύει για %d λεπτά."));

    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("tagline", "Find Your Career Universe"),
            Map.entry("validity", "Valid for %d minutes"),
            Map.entry("secretTitle", "Keep it to yourself."),
            Map.entry("secretText", "Do not share it with anyone: GalAxis will never ask you for it by phone, "
                    + "message or email."),
            Map.entry("footer", "You received this email because a code was requested on GalAxis for this address. "
                    + "It is an automatic message: please do not reply."),
            Map.entry("SIGNUP.subject", "GalAxis: your sign-up code"),
            Map.entry("SIGNUP.headline", "One step before lift-off"),
            Map.entry("SIGNUP.intro", "Confirm that this email is yours, and your GalAxis account is almost ready."),
            Map.entry("SIGNUP.codeLabel", "Launch code"),
            Map.entry("SIGNUP.howTo", "Type it in the sign-up window, where you asked for it."),
            Map.entry("SIGNUP.preheader", "Your sign-up code: %s"),
            Map.entry("SIGNUP.textIntro", "your GalAxis sign-up code is:"),
            Map.entry("SIGNUP.ignore", "If you did not sign up, ignore this email."),
            Map.entry("PASSWORD_RESET.subject", "GalAxis: your password reset code"),
            Map.entry("PASSWORD_RESET.headline", "Back to your orbit"),
            Map.entry("PASSWORD_RESET.intro", "A new password was requested for your GalAxis account. "
                    + "With this code you choose a new one."),
            Map.entry("PASSWORD_RESET.codeLabel", "Confirmation code"),
            Map.entry("PASSWORD_RESET.howTo", "Type it in the \"Forgot your password?\" window, where you asked for it."),
            Map.entry("PASSWORD_RESET.preheader", "Your confirmation code: %s"),
            Map.entry("PASSWORD_RESET.textIntro", "a new password was requested for your GalAxis account. "
                    + "Your confirmation code is:"),
            Map.entry("PASSWORD_RESET.ignore", "If it was not you, ignore this email: your password does not change."),
            Map.entry("EMAIL_CHANGE.subject", "GalAxis: confirm your new email"),
            Map.entry("EMAIL_CHANGE.headline", "A new address in the universe"),
            Map.entry("EMAIL_CHANGE.intro", "This email was asked to become the new email of your GalAxis account."),
            Map.entry("EMAIL_CHANGE.codeLabel", "Confirmation code"),
            Map.entry("EMAIL_CHANGE.howTo", "Type it on the \"My account\" page, where you asked for it."),
            Map.entry("EMAIL_CHANGE.preheader", "Your confirmation code: %s"),
            Map.entry("EMAIL_CHANGE.textIntro", "this email was asked to become the new email of your GalAxis "
                    + "account. Your confirmation code is:"),
            Map.entry("EMAIL_CHANGE.ignore", "If it was not you, ignore this email: no account changes."),
            Map.entry("hi", "Hi,"),
            Map.entry("textValidity", "It is valid for %d minutes."));

    public static VerificationMail of(VerificationPurpose purpose, String code, String language, long minutes,
                                      int year) {
        boolean greek = MailLanguage.GREEK.equals(language);
        Map<String, String> words = greek ? EL : EN;
        String p = purpose.name() + ".";
        String subject = words.get(p + "subject");

        Map<String, String> values = new HashMap<>();
        values.put("lang", greek ? "el" : "en");
        values.put("subject", MailTemplate.escape(subject));
        values.put("preheader", MailTemplate.escape(words.get(p + "headline") + " · "
                + words.get(p + "preheader").formatted(code)));
        values.put("tagline", MailTemplate.escape(words.get("tagline")));
        values.put("headline", MailTemplate.escape(words.get(p + "headline")));
        values.put("intro", MailTemplate.escape(words.get(p + "intro")));
        values.put("codeLabel", MailTemplate.escape(words.get(p + "codeLabel")));
        values.put("code", MailTemplate.escape(code));
        values.put("validity", MailTemplate.escape(words.get("validity").formatted(minutes)));
        values.put("howTo", MailTemplate.escape(words.get(p + "howTo")));
        values.put("secretTitle", MailTemplate.escape(words.get("secretTitle")));
        values.put("secretText", MailTemplate.escape(words.get("secretText")));
        values.put("ignore", MailTemplate.escape(words.get(p + "ignore")));
        values.put("footer", MailTemplate.escape(words.get("footer")));
        values.put("year", String.valueOf(year));

        // Ο τίτλος είναι η πρώτη γραμμή και στο απλό κείμενο.
        String text = words.get(p + "headline") + "\n\n" + words.get("hi") + "\n\n" + words.get(p + "textIntro") + "\n\n    " + code + "\n\n"
                + words.get("textValidity").formatted(minutes) + " " + words.get(p + "ignore") + "\n"
                + words.get("secretTitle") + " " + words.get("secretText") + "\n\n"
                + "GalAxis · " + words.get("tagline") + "\n";

        return new VerificationMail(subject, MailTemplate.page("mail/code.html", values), text);
    }
}
