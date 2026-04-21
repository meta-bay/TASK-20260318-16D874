package com.petplatform.security;

import com.petplatform.security.service.EncryptionService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EncryptionServiceTest {

    @Test
    void shouldEncryptAndDecryptRoundTrip() {
        EncryptionService service = new EncryptionService("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
        String ciphertext = service.encrypt("13800138000");
        assertThat(ciphertext).isNotBlank();
        assertThat(service.decrypt(ciphertext)).isEqualTo("13800138000");
    }
}
