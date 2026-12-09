package gr.aueb.cf.galaxis.authentication;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MailTemplate {
    public static final String LOGO_ID = "logo";
    public static final String LOGO_PATH = "mail/galaxis-logo.png";

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
    private static final String LAYOUT = load("mail/layout.html");

    private MailTemplate() {
    }

    public static String page(String body, Map<String, String> values) {
        Map<String, String> all = new HashMap<>(values);
        all.put("body", fill(body, load(body), values));
        return fill("mail/layout.html", LAYOUT, all);
    }

    public static String escape(String value) {
        return HtmlUtils.htmlEscape(value, StandardCharsets.UTF_8.name());
    }

    private static String fill(String name, String template, Map<String, String> values) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder html = new StringBuilder();
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            if (value == null) {
                throw new IllegalStateException(name + ": no value for {{" + matcher.group(1) + "}}");
            }
            matcher.appendReplacement(html, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(html);
        return html.toString();
    }

    private static String load(String path) {
        try (var in = new ClassPathResource(path).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Missing mail template " + path, e);
        }
    }
}
