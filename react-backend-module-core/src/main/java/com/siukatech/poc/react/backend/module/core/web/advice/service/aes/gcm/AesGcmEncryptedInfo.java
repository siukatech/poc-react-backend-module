package com.siukatech.poc.react.backend.module.core.web.advice.service.aes.gcm;

import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;

public record AesGcmEncryptedInfo (
        String key
) implements EncryptedInfo {
}
