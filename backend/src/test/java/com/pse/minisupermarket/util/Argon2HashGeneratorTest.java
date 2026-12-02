package com.pse.minisupermarket.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

class Argon2HashGeneratorTest {

    @Test
    void shouldEncodeAndMatchDevPasswordWithArgon2id() {
        Argon2PasswordEncoder encoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        String hash = encoder.encode("Dev@12345");

        assertThat(hash).startsWith("$argon2id$");
        assertThat(encoder.matches("Dev@12345", hash)).isTrue();
        assertThat(encoder.matches("wrong-password", hash)).isFalse();
    }
}
