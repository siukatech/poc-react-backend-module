package com.siukatech.poc.react.backend.module.core.web.advice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;
import com.siukatech.poc.react.backend.module.core.web.advice.service.aes.cbc.AesCbcEncryptedInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public abstract class AbstractPayloadEncryptionService<T extends EncryptedInfo> implements PayloadEncryptionService<T> {

    protected final ObjectMapper objectMapper;

    protected abstract Class<T> getEncryptedInfoClass();

    @Override
    public String serializeInfo(T encryptedInfo) throws Exception {
        String encodedStr = this.objectMapper.writeValueAsString(encryptedInfo);
        return encodedStr;
    }

    @Override
    public T deserializeInfo(String decryptedRsaInfoStr) throws Exception {
        T encryptedInfo = this.objectMapper
                .readValue(decryptedRsaInfoStr, this.getEncryptedInfoClass());
        return encryptedInfo;
    }

}
