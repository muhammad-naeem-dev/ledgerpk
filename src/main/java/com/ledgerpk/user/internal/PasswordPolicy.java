package com.ledgerpk.user.internal;

import com.ledgerpk.user.WeakPasswordException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Password rules from NIST SP 800-63B: a minimum length (checked on the request) and a blocklist of common
 * passwords. No rules like "one capital, one digit, one symbol": they make passwords harder to remember,
 * not harder to guess.
 */
@Component
public class PasswordPolicy {

    private static final int MAX_BYTES = 72;   // BCrypt reads only the first 72 bytes

    private final Set<String> common;

    public PasswordPolicy() {
        this.common = load(new ClassPathResource("security/common-passwords.txt"));
    }

    public void check(String password, String phone) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new WeakPasswordException("This password is too long. Please use a shorter one.");
        }
        if (common.contains(password.toLowerCase(Locale.ROOT))) {
            throw new WeakPasswordException("This password is too common and easy to guess. Please choose another one.");
        }
        String number = phone.substring(3);   // "+923001234567" -> "3001234567", which "03001234567" also contains
        if (password.contains(number)) {
            throw new WeakPasswordException("Please do not use your phone number in your password.");
        }
    }

    private static Set<String> load(ClassPathResource resource) {
        try (InputStream in = resource.getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines()
                    .map(String::strip)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + resource.getPath(), e);
        }
    }
}
