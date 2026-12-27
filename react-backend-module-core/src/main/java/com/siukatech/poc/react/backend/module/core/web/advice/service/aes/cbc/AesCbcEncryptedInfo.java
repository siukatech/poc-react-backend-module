package com.siukatech.poc.react.backend.module.core.web.advice.service.aes.cbc;

import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;

public record AesCbcEncryptedInfo (
        String key
        , String iv
        , String salt
) implements EncryptedInfo {
}
