package com.siukatech.poc.react.backend.module.core.web.advice.service.aes.cbc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionService;
import com.siukatech.poc.react.backend.module.core.web.advice.service.EncryptionConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Base64;


@Slf4j
@Component
@ConditionalOnProperty(
        name = "app.encryption.algorithm"
        , havingValue = EncryptionConstants.ALGORITHM_AES_CBC
)
public class AesCbcPayloadEncryptionService extends AbstractPayloadEncryptionService<AesCbcEncryptedInfo> {

    public AesCbcPayloadEncryptionService(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    protected Class<AesCbcEncryptedInfo> getEncryptedInfoClass() {
        return AesCbcEncryptedInfo.class;
    }

    @Override
    public String encryptData(String bodyStr, AesCbcEncryptedInfo encryptedInfo) throws Exception {
        byte[] decodedKey = Base64.getDecoder().decode(encryptedInfo.key());
        byte[] decodedIv = Base64.getDecoder().decode(encryptedInfo.iv());
        byte[] encryptedAesData = EncryptionUtils.encryptWithAesCbcSecret(
                bodyStr, decodedKey, decodedIv
        );
        String encryptedAesDataBase64 = Base64.getEncoder().encodeToString(encryptedAesData);
        log.debug("encryptData - decodedKey.length: [" + (decodedKey == null ? "NULL" : decodedKey.length)
                + "], encryptedAesData.length: [" + (encryptedAesData == null ? "NULL" : encryptedAesData.length)
                + "], encryptedDataBase64: [" + encryptedAesDataBase64
                + "], bodyStr: [" + (bodyStr == null ? "NULL" : "NOT-NULL")
                + "]");
        return encryptedAesDataBase64;
    }

    @Override
    public byte[] decryptData(String encryptedAesContent, AesCbcEncryptedInfo encryptedInfo) throws Exception {
        byte[] decryptedAesContentData = null;
        String decryptedAesContentStr = null;
        boolean isNotEmptyEncryptedAesContent = StringUtils.isNotEmpty(encryptedAesContent);
        if (isNotEmptyEncryptedAesContent) {
            decryptedAesContentData = EncryptionUtils.decryptWithAesCbcSecret(
                    Base64.getDecoder().decode(encryptedAesContent)
                    , Base64.getDecoder().decode(encryptedInfo.key())
                    , Base64.getDecoder().decode(encryptedInfo.iv())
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
