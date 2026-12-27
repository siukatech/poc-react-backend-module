package com.siukatech.poc.react.backend.module.core.web.advice.service;

import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;

public interface PayloadEncryptionService<T extends EncryptedInfo> {

    String serializeInfo(T encryptedInfo) throws Exception;

    T deserializeInfo(String decryptedRsaInfoStr) throws Exception;

    String encryptData(String bodyStr, T encryptedInfo) throws Exception;

    byte[] decryptData(String encryptedAesContent, T encryptedInfo) throws Exception;

}
