package com.siukatech.poc.react.backend.module.core.web.advice.service.aes.gcm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionService;
import com.siukatech.poc.react.backend.module.core.web.advice.service.EncryptionConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

@Slf4j
@Component
@ConditionalOnProperty(
        name = "app.encryption.algorithm"
        , havingValue = EncryptionConstants.ALGORITHM_AES_GCM
)
public class AesGcmPayloadEncryptionService extends AbstractPayloadEncryptionService<AesGcmEncryptedInfo> {

    public AesGcmPayloadEncryptionService(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    protected Class<AesGcmEncryptedInfo> getEncryptedInfoClass() {
        return AesGcmEncryptedInfo.class;
    }

    @Override
    public String encryptData(String bodyStr, AesGcmEncryptedInfo encryptedInfo) throws Exception {
        byte[] decodedKey = Base64.getDecoder().decode(encryptedInfo.key());
        // Generate a fresh IV for this Response
        byte[] resIv = EncryptionUtils.generateRandomBytes(
                EncryptionUtils.AES_GCM_IV_LENGTH
        );
        byte[] cipherTextWithTag = EncryptionUtils.encryptWithAesGcmSecret(
                bodyStr, decodedKey, resIv
        );
        // IV || Ciphertext || Authentication Tag
        ByteBuffer buffer = ByteBuffer.allocate(resIv.length + cipherTextWithTag.length);
        buffer.put(resIv);
        buffer.put(cipherTextWithTag);
        String encryptedAesDataBase64 = Base64.getEncoder().encodeToString(buffer.array());
        log.debug("encryptData - decodedKey.length: [" + (decodedKey == null ? "NULL" : decodedKey.length)
                + "], cipherTextWithTag.length: [" + (cipherTextWithTag == null ? "NULL" : cipherTextWithTag.length)
                + "], encryptedDataBase64: [" + encryptedAesDataBase64
                + "], bodyStr: [" + (bodyStr == null ? "NULL" : "NOT-NULL")
                + "], encryptedInfo: [" + (encryptedInfo == null ? "NULL" : "NOT-NULL")
                + "]");
        return encryptedAesDataBase64;
    }

    @Override
    public byte[] decryptData(String encryptedAesContent, AesGcmEncryptedInfo encryptedInfo) throws Exception {
        byte[] decryptedAesContentData = null;
        String decryptedAesContentStr = null;
        boolean isNotEmptyEncryptedAesContent = StringUtils.isNotEmpty(encryptedAesContent);
        if (isNotEmptyEncryptedAesContent) {
            byte[] encryptedAesData = Base64.getDecoder().decode(encryptedAesContent);
            log.debug("decryptData - encryptedAesData.length: [{}], EncryptionUtils.AES_GCM_IV_LENGTH + 16: [{}]"
                    , encryptedAesData.length, (EncryptionUtils.AES_GCM_IV_LENGTH + 16));
            if (encryptedAesData.length < EncryptionUtils.AES_GCM_IV_LENGTH + 16) {
                throw new IllegalArgumentException("Invalid AES-GCM payload length");
            }
            byte[] reqIv = Arrays.copyOfRange(encryptedAesData, 0, EncryptionUtils.AES_GCM_IV_LENGTH);
            byte[] cipherTextWithTag = Arrays.copyOfRange(
                    encryptedAesData, EncryptionUtils.AES_GCM_IV_LENGTH, encryptedAesData.length
            );
            decryptedAesContentData = EncryptionUtils.decryptWithAesGcmSecret(
                    cipherTextWithTag
                    , Base64.getDecoder().decode(encryptedInfo.key())
                    , reqIv
            );
            decryptedAesContentStr = new String(decryptedAesContentData);
        }
        log.debug("decryptData - decryptedAesContentStr: [" + decryptedAesContentStr
                + "], decryptedAesContentData.length: [" + (decryptedAesContentData == null ? "NULL" : decryptedAesContentData.length)
                + "], isNotEmptyEncryptedAesContent: [" + isNotEmptyEncryptedAesContent
                + "], encryptedAesContent: [" + (encryptedAesContent == null ? "NULL" : "NOT-NULL")
                + "]");
        return decryptedAesContentData;
    }

}
