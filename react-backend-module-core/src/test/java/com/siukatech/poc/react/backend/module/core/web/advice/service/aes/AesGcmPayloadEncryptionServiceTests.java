package com.siukatech.poc.react.backend.module.core.web.advice.service.aes;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.global.config.AppCoreProp;
import com.siukatech.poc.react.backend.module.core.security.oauth2.client.OAuth2ClientExtProp;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionServiceTests;
import com.siukatech.poc.react.backend.module.core.web.advice.service.aes.gcm.AesGcmEncryptedInfo;
import com.siukatech.poc.react.backend.module.core.web.advice.service.aes.gcm.AesGcmPayloadEncryptionService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
@ExtendWith({MockitoExtension.class
        , SpringExtension.class
})
@EnableConfigurationProperties
@ContextConfiguration(classes = {OAuth2ClientExtProp.class, AppCoreProp.class, ObjectMapper.class})
@TestPropertySource(value = {"classpath:abstract-oauth2-tests.properties"
        , "classpath:global/app-core-config-tests.properties"
}
        , properties = {
        "app.encryption.algorithm=AES_GCM"
})
public class AesGcmPayloadEncryptionServiceTests extends AbstractPayloadEncryptionServiceTests {

    @Spy
    private ObjectMapper objectMapper;

    @InjectMocks
    private AesGcmPayloadEncryptionService aesGcmPayloadEncryptionService;

    private final SecureRandom secureRandom = new SecureRandom();

    private AesGcmEncryptedInfo prepareEncryptedInfo_aesGcm() {
        // Reference:
        // https://stackoverflow.com/a/29354222
        // aes key MUST be 16, 24, 32
        String key = EncryptionUtils.generateRandomToken(EncryptionUtils.AES_GCM_SECRET_LENGTH);
        AesGcmEncryptedInfo aesGcmEncryptedInfo = new AesGcmEncryptedInfo(key);
        return aesGcmEncryptedInfo;
    }

    @Test
    public void test_serializeInfo_aesGcm() throws Exception {
        // given
        AesGcmEncryptedInfo aesGcmEncryptedInfo = this.prepareEncryptedInfo_aesGcm();
        String encryptedInfoStr = this.objectMapper.writeValueAsString(aesGcmEncryptedInfo);

        // when
        String encodedStr = this.aesGcmPayloadEncryptionService.serializeInfo(aesGcmEncryptedInfo);

        // then
        assertThat(encryptedInfoStr).isEqualTo(encodedStr);
    }

    @Test
    public void test_deserializeInfo_aesGcm() throws Exception {
        // given
        AesGcmEncryptedInfo aesGcmEncryptedInfo = this.prepareEncryptedInfo_aesGcm();
        String decryptedRsaInfoStr = this.objectMapper.writeValueAsString(aesGcmEncryptedInfo);

        // when
        AesGcmEncryptedInfo encryptedInfo = this.aesGcmPayloadEncryptionService.deserializeInfo(decryptedRsaInfoStr);

        // then
        assertThat(aesGcmEncryptedInfo).isEqualTo(encryptedInfo);
    }

    @Test
    public void test_encryptData_aesGcm() throws Exception {
        // given
        MyKeyDto body = this.prepareMyKeyDto_basic();
        String bodyStr = this.objectMapper.writeValueAsString(body);
        AesGcmEncryptedInfo aesGcmEncryptedInfo = this.prepareEncryptedInfo_aesGcm();
        byte[] aesKey = EncryptionUtils.encryptWithRsaPublicKey(aesGcmEncryptedInfo.key(), body.getPublicKey());
        String aesKeyBase64 = Base64.getEncoder().encodeToString(aesKey);
        log.debug("test_encryptData_aesGcm - aesKeyBase64.length: [{}]"
                        + ", bodyStr: [{}]"
                , aesKeyBase64.length()
                , bodyStr
        );

        // when
        String cipherText = this.aesGcmPayloadEncryptionService.encryptData(bodyStr, aesGcmEncryptedInfo);

        // then
        log.debug("test_encryptData_aesGcm - cipherText: [{}]", cipherText);
        byte[] data = Base64.getDecoder().decode(cipherText);
        byte[] reqIv = Arrays.copyOfRange(data, 0, EncryptionUtils.AES_GCM_IV_LENGTH);
        byte[] cipherTextWithTag = Arrays.copyOfRange(
                data, EncryptionUtils.AES_GCM_IV_LENGTH, data.length
        );
        byte[] content = EncryptionUtils.decryptWithAesGcmSecret(
                cipherTextWithTag
                , Base64.getDecoder().decode(aesGcmEncryptedInfo.key())
                , reqIv
        );
        String contentStr = new String(content);
        log.debug("test_encryptData_aesGcm - contentStr: [{}]", contentStr);

        assertThat(bodyStr).isEqualTo(contentStr);
    }

    @Test
    public void test_decryptData_aesGcm() throws Exception {
        // given
        MyKeyDto userDto = this.prepareMyKeyDto_basic();
        String userDtoStr = this.objectMapper.writeValueAsString(userDto);
        AesGcmEncryptedInfo aesGcmEncryptedInfo = this.prepareEncryptedInfo_aesGcm();
        byte[] secret = Base64.getDecoder().decode(aesGcmEncryptedInfo.key());
        byte[] iv = new byte[EncryptionUtils.AES_GCM_IV_LENGTH];
        this.secureRandom.nextBytes(iv);
        byte[] bodyData = EncryptionUtils.encryptWithAesGcmSecret(userDtoStr, secret, iv);
        ByteBuffer buffer = ByteBuffer.allocate(iv.length + bodyData.length);
        buffer.put(iv);
        buffer.put(bodyData);
        String bufferDataBase64 = Base64.getEncoder().encodeToString(buffer.array());
        log.debug("test_decryptData_aesGcm - bufferDataBase64: [{}]"
                , bufferDataBase64.length()
        );

        // when
        byte[] decryptedData = this.aesGcmPayloadEncryptionService.decryptData(bufferDataBase64, aesGcmEncryptedInfo);

        // then
        String decryptedDataStr = new String(decryptedData);
        log.debug("test_decryptData_aesGcm - decryptedDataStr: [{}]"
                        + ", userDtoStr: [{}]"
                , decryptedDataStr, userDtoStr
        );
        assertThat(decryptedDataStr).isEqualTo(userDtoStr);
    }

}
