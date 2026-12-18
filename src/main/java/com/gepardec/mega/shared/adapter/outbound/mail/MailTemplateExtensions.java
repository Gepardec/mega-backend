package com.gepardec.mega.shared.adapter.outbound.mail;

import io.quarkus.qute.Escaper;
import io.quarkus.qute.RawString;
import io.quarkus.qute.TemplateExtension;

@TemplateExtension
public final class MailTemplateExtensions {

    private static final Escaper HTML_ESCAPER = Escaper.builder().add('<', "&lt;").add('>', "&gt;").add('&', "&amp;")
            .add('"', "&quot;").add('\'', "&#39;").build();

    private MailTemplateExtensions() {
    }

    /**
     * Escapes the text for HTML and turns line breaks into {@code <br>}.
     */
    static RawString lineBreaks(String text) {
        return new RawString(HTML_ESCAPER.escape(text).replace("\r\n", "\n").replace("\n", "<br>"));
    }
}
