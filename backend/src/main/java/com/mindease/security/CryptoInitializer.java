package com.mindease.security;

import com.mindease.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;

@Component
public class CryptoInitializer {
    private static final Logger log = LoggerFactory.getLogger(CryptoInitializer.class);

    public CryptoInitializer(AppProperties props) {
        String k = props.encryptionKey();
        if (k == null || k.isBlank()) {
            byte[] raw = new byte[32];
            new SecureRandom().nextBytes(raw);
            EncryptedStringConverter.setKey(raw);
            log.warn("MINDEASE_ENCRYPTION_KEY is not set: using a temporary key. Encrypted data will be unreadable after restart.");
        } else {
            EncryptedStringConverter.setKey(Base64.getDecoder().decode(k));
        }
    }
}
