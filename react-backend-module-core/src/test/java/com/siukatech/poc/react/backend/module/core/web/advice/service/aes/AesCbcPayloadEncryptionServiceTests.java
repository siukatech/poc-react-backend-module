package com.siukatech.poc.react.backend.module.core.web.advice.service.aes;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.global.config.AppCoreProp;
import com.siukatech.poc.react.backend.module.core.security.oauth2.client.OAuth2ClientExtProp;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionServiceTests;
import com.siukatech.poc.react.backend.module.core.web.advice.service.aes.cbc.AesCbcEncryptedInfo;
import com.siukatech.poc.react.backend.module.core.web.advice.service.aes.cbc.AesCbcPayloadEncryptionService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.nio.charset.StandardCharsets;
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
        "app.encryption.algorithm=AES_CBC"
})
public class AesCbcPayloadEncryptionServiceTests extends AbstractPayloadEncryptionServiceTests {

    @Spy
    protected ObjectMapper objectMapper;

    @InjectMocks
    private AesCbcPayloadEncryptionService aesCbcPayloadEncryptionService;

    private AesCbcEncryptedInfo prepareEncryptedInfo_aesCbc() {
        // Reference:
        // https://stackoverflow.com/a/29354222
        // aes key MUST be 16, 24, 32
        // iv MUST be 16
        // salt MUST be 16
        String key = EncryptionUtils.generateRandomToken(EncryptionUtils.AES_CBC_SECRET_LENGTH_MIN);
        String iv = EncryptionUtils.generateRandomToken(EncryptionUtils.AES_CBC_IV_LENGTH);
        String salt = EncryptionUtils.generateRandomToken(EncryptionUtils.AES_CBC_SALT_LENGTH);
        AesCbcEncryptedInfo aesCbcEncryptedInfo = new AesCbcEncryptedInfo(key, iv, salt);
        return aesCbcEncryptedInfo;
    }

    @BeforeEach
    void setUp() {
        log.debug("setUp - appCorePropForTests: [{}]", this.appCorePropForTests);
//        aesCbcPayloadEncryptionService = new AesCbcPayloadEncryptionService(appCoreProp);
    }

    @Test
    public void test_serializeInfo_aesCbc() throws Exception {
        // given
        AesCbcEncryptedInfo aesCbcEncryptedInfo = this.prepareEncryptedInfo_aesCbc();
        String encryptedInfoStr = this.objectMapper.writeValueAsString(aesCbcEncryptedInfo);

        // when
        String encodedStr = this.aesCbcPayloadEncryptionService.serializeInfo(aesCbcEncryptedInfo);

        // then
        assertThat(encryptedInfoStr).isEqualTo(encodedStr);
    }

    @Test
    public void test_deserializeInfo_aesCbc() throws Exception {
        // given
        AesCbcEncryptedInfo aesCbcEncryptedInfo = this.prepareEncryptedInfo_aesCbc();
        String decryptedRsaInfoStr = this.objectMapper.writeValueAsString(aesCbcEncryptedInfo);

        // when
        AesCbcEncryptedInfo encryptedInfo = this.aesCbcPayloadEncryptionService.deserializeInfo(decryptedRsaInfoStr);

        // then
        assertThat(aesCbcEncryptedInfo).isEqualTo(encryptedInfo);
    }

    @Test
    public void test_encryptData_aesCbc() throws Exception {
        // given
        MyKeyDto body = this.prepareMyKeyDto_basic();
        String bodyStr = this.objectMapper.writeValueAsString(body);
        AesCbcEncryptedInfo aesCbcEncryptedInfo = this.prepareEncryptedInfo_aesCbc();
        byte[] aesKey = EncryptionUtils.encryptWithRsaPublicKey(aesCbcEncryptedInfo.key(), body.getPublicKey());
        String aesKeyBase64 = Base64.getEncoder().encodeToString(aesKey);
        log.debug("test_encryptData_aesCbc - aesKeyBase64.length: [{}]"
                        + ", bodyStr: [{}]"
                , aesKeyBase64.length()
                , bodyStr
        );

        // when
        String cipherText = this.aesCbcPayloadEncryptionService.encryptData(bodyStr, aesCbcEncryptedInfo);

        // then
        log.debug("test_encryptData_aesCbc - cipherText: [{}]", cipherText);
        byte[] data = Base64.getDecoder().decode(cipherText);
        byte[] secret = Base64.getDecoder().decode(aesCbcEncryptedInfo.key());
        byte[] iv = Base64.getDecoder().decode(aesCbcEncryptedInfo.iv());
        byte[] content = EncryptionUtils.decryptWithAesCbcSecret(data, secret, iv);
        String contentStr = new String(content);
        log.debug("test_encryptData_aesCbc - contentStr: [{}]", contentStr);

        assertThat(bodyStr).isEqualTo(contentStr);
    }

    @Test
    public void test_decryptData_aesCbc() throws Exception {
        // given
        MyKeyDto userDto = this.prepareMyKeyDto_basic();
        String userDtoStr = this.objectMapper.writeValueAsString(userDto);
        AesCbcEncryptedInfo aesCbcEncryptedInfo = this.prepareEncryptedInfo_aesCbc();
        String encryptedInfoStr = this.objectMapper.writeValueAsString(aesCbcEncryptedInfo);
        byte[] secret = Base64.getDecoder().decode(aesCbcEncryptedInfo.key());
        byte[] iv = Base64.getDecoder().decode(aesCbcEncryptedInfo.iv());
        byte[] aesKey = EncryptionUtils.encryptWithRsaPublicKey(aesCbcEncryptedInfo.key(), userDto.getPublicKey());
        String aesKeyBase64 = Base64.getEncoder().encodeToString(aesKey);
        byte[] headerData = EncryptionUtils.encryptWithRsaPublicKey(encryptedInfoStr, userDto.getPublicKey());
        String headerDataBase64 = Base64.getEncoder().encodeToString(headerData);
        byte[] bodyData = EncryptionUtils.encryptWithAesCbcSecret(userDtoStr, secret, iv);
        String bodyDataBase64 = Base64.getEncoder().encodeToString(bodyData);
        String encryptedBody = headerDataBase64 + bodyDataBase64;
        String encryptedDataBase64 = Base64.getEncoder().encodeToString(encryptedBody.getBytes(StandardCharsets.UTF_8));
        log.debug("test_decryptData_aesCbc - aesKeyBase64: [{}], headerDataBase64.length: [{}]"
                        + ", bodyDataBase64.length: [{}], encryptedDataBase64: [{}]"
                , aesKeyBase64
                , headerDataBase64.length()
                , bodyDataBase64.length()
                , encryptedDataBase64.length()
        );

        // when
        byte[] decryptedData = this.aesCbcPayloadEncryptionService.decryptData(bodyDataBase64, aesCbcEncryptedInfo);

        // then
        String decryptedDataStr = new String(decryptedData);
        log.debug("test_decryptData_aesCbc - decryptedDataStr: [{}]"
                        + ", userDtoStr: [{}]"
                , decryptedDataStr, userDtoStr
        );
        assertThat(decryptedDataStr).isEqualTo(userDtoStr);
    }

}
