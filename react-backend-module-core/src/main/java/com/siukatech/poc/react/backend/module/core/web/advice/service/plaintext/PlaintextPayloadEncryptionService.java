package com.siukatech.poc.react.backend.module.core.web.advice.service.plaintext;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionService;
import com.siukatech.poc.react.backend.module.core.web.advice.service.EncryptionConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;


@Slf4j
@Component
@ConditionalOnProperty(
        name = "app.encryption.algorithm"
        , havingValue = EncryptionConstants.ALGORITHM_PLAINTEXT
        , matchIfMissing = true
)
public class PlaintextPayloadEncryptionService extends AbstractPayloadEncryptionService<PlaintextEncryptedInfo> {

    public PlaintextPayloadEncryptionService(ObjectMapper objectMapper) {
        super(objectMapper);
    }

    @Override
    protected Class<PlaintextEncryptedInfo> getEncryptedInfoClass() {
        return PlaintextEncryptedInfo.class;
    }

    @Override
    public String encryptData(String bodyStr, PlaintextEncryptedInfo encryptedInfo) throws Exception {
        byte[] encryptedPlaintextData = bodyStr.getBytes(StandardCharsets.UTF_8);;
        String encryptedPlaintextDataStr = new String(encryptedPlaintextData);
        log.debug("encryptData - encryptedPlaintextData.length: [" + (encryptedPlaintextData == null ? "NULL" : encryptedPlaintextData.length)
                + "], encryptedPlaintextDataStr: [" + encryptedPlaintextDataStr
                + "], bodyStr: [" + bodyStr
                + "]");
        return encryptedPlaintextDataStr;
    }

    @Override
    public byte[] decryptData(String encryptedPlaintextContent, PlaintextEncryptedInfo encryptedInfo) throws Exception {
        byte[] decryptedPlaintextContentData = null;
        String decryptedPlaintextContentStr = null;
        if (encryptedPlaintextContent != null) {
            decryptedPlaintextContentData = Base64.getDecoder().decode(encryptedPlaintextContent);
            decryptedPlaintextContentStr = new String(decryptedPlaintextContentData);
        }
        log.debug("decryptData - decryptedPlaintextContentStr: [" + decryptedPlaintextContentStr
                + "], decryptedPlaintextContentData.length: [" + (decryptedPlaintextContentData == null ? "NULL" : decryptedPlaintextContentData.length)
                + "], encryptedPlaintextContent: [" + (encryptedPlaintextContent == null ? "NULL" : "NOT-NULL")
                + "]");
        return decryptedPlaintextContentData;
    }

}
