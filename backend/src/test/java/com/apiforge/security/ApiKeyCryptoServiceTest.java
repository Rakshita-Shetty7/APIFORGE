package com.apiforge.security;

import com.apiforge.entity.EnvironmentType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiKeyCryptoServiceTest {
    private final ApiKeyCryptoService service = new ApiKeyCryptoService();

    @Test
    void generatesPrefixedKeysAndVerifiesConstantTimeHash() {
        var dev = service.generateKey(EnvironmentType.DEVELOPMENT);
        assertThat(dev.rawKey()).startsWith("af_dev_");
        assertThat(dev.keyPrefix()).startsWith("af_dev_");
        assertThat(service.extractPrefix(dev.rawKey())).isEqualTo(dev.keyPrefix());
        assertThat(service.verifyKey(dev.rawKey(), dev.keyHash())).isTrue();
        assertThat(service.verifyKey(dev.rawKey() + "x", dev.keyHash())).isFalse();

        var prod = service.generateKey(EnvironmentType.PRODUCTION);
        assertThat(prod.rawKey()).startsWith("af_prod_");
    }
}
