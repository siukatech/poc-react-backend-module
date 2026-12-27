package com.siukatech.poc.react.backend.module.core.web.advice.service.plaintext;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.global.config.AppCoreProp;
import com.siukatech.poc.react.backend.module.core.security.oauth2.client.OAuth2ClientExtProp;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.AbstractPayloadEncryptionServiceTests;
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
        "app.encryption.algorithm=PLAINTEXT"
})
public class PlaintextPayloadEncryptionServiceTests extends AbstractPayloadEncryptionServiceTests {

    @Spy
    private ObjectMapper objectMapper;

    @InjectMocks
    private PlaintextPayloadEncryptionService plaintextPayloadEncryptionService;

    private PlaintextEncryptedInfo prepareEncryptedInfo_plaintext() {
        String key = "";
        PlaintextEncryptedInfo plaintextEncryptedInfo = new PlaintextEncryptedInfo(key);
        return plaintextEncryptedInfo;
    }

    @Test
    public void test_serializeInfo_plaintext() throws Exception {
        // given
        PlaintextEncryptedInfo plaintextEncryptedInfo = this.prepareEncryptedInfo_plaintext();
        String encryptedInfoStr = this.objectMapper.writeValueAsString(plaintextEncryptedInfo);

        // when
        String encodedStr = this.plaintextPayloadEncryptionService.serializeInfo(plaintextEncryptedInfo);

        // then
        assertThat(encryptedInfoStr).isEqualTo(encodedStr);
    }

    @Test
    public void test_deserializeInfo_plaintext() throws Exception {
        // given
        PlaintextEncryptedInfo plaintextEncryptedInfo = this.prepareEncryptedInfo_plaintext();
        String decryptedRsaInfoStr = this.objectMapper.writeValueAsString(plaintextEncryptedInfo);

        // when
        PlaintextEncryptedInfo encryptedInfo = this.plaintextPayloadEncryptionService.deserializeInfo(decryptedRsaInfoStr);

        // then
        assertThat(plaintextEncryptedInfo).isEqualTo(encryptedInfo);
    }

    @Test
    public void test_encryptData_plaintext() throws Exception {
        // given
        MyKeyDto body = this.prepareMyKeyDto_basic();
        String bodyStr = this.objectMapper.writeValueAsString(body);
        PlaintextEncryptedInfo plaintextEncryptedInfo = this.prepareEncryptedInfo_plaintext();

        // when
        String cipherText = this.plaintextPayloadEncryptionService.encryptData(bodyStr, plaintextEncryptedInfo);

        // then
        log.debug("test_encryptData_plaintext - cipherText: [{}]", cipherText);
        byte[] content = cipherText.getBytes(StandardCharsets.UTF_8);
        String contentStr = new String(content);
        log.debug("test_encryptData_plaintext - contentStr: [{}]", contentStr);

        assertThat(bodyStr).isEqualTo(contentStr);
    }

    @Test
    public void test_decryptData_plaintext() throws Exception {
        // given
        MyKeyDto userDto = this.prepareMyKeyDto_basic();
        String userDtoStr = this.objectMapper.writeValueAsString(userDto);
        PlaintextEncryptedInfo plaintextEncryptedInfo = this.prepareEncryptedInfo_plaintext();
        String encryptedInfoStr = this.objectMapper.writeValueAsString(plaintextEncryptedInfo);
        byte[] bodyData = userDtoStr.getBytes(StandardCharsets.UTF_8);
        String bodyDataBase64 = Base64.getEncoder().encodeToString(bodyData);
        log.debug("test_decryptData_plaintext - bodyData.length: [{}]"
                        + ", bodyDataBase64.length: [{}]"
                , bodyData.length
                , bodyDataBase64.length()
        );

        // when
        byte[] decryptedData = this.plaintextPayloadEncryptionService.decryptData(bodyDataBase64, plaintextEncryptedInfo);

        // then
        String decryptedDataStr = new String(decryptedData);
        log.debug("test_decryptData_plaintext - decryptedDataStr: [{}]"
                        + ", userDtoStr: [{}]"
                , decryptedDataStr, userDtoStr
        );
        assertThat(decryptedDataStr).isEqualTo(userDtoStr);
    }

}
