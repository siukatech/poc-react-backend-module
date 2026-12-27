package com.siukatech.poc.react.backend.module.core.web.advice.service.plaintext;

import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;

public record PlaintextEncryptedInfo(
        String key
) implements EncryptedInfo {
}
