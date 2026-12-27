package com.siukatech.poc.react.backend.module.core.web.advice.service;

import com.siukatech.poc.react.backend.module.core.AbstractUnitTests;
import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.global.config.AppCoreProp;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;

import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Slf4j
@ExtendWith(MockitoExtension.class)
public abstract class AbstractPayloadEncryptionServiceTests extends AbstractUnitTests {

    @Autowired
    protected AppCoreProp appCorePropForTests;

    protected MyKeyDto prepareMyKeyDto_basic() throws NoSuchAlgorithmException {
        log.debug("prepareMyKeyDto_basic - appCorePropForTests: [{}]", appCorePropForTests);
        KeyPair keyPair = EncryptionUtils.generateRsaKeyPair();
        MyKeyDto myKeyDto = new MyKeyDto();
        myKeyDto.setUserId("app-user-01");
//        myKeyDto.setName("App User 01");
//        myKeyDto.setPublicKey("public-key");
//        myKeyDto.setPrivateKey("private-key");
        myKeyDto.setEncAlg(this.appCorePropForTests.getEncryption().getAlgorithm());
        String privateKeyBase64 = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
        String publicKeyBase64 = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        myKeyDto.setPrivateKey(privateKeyBase64);
        myKeyDto.setPublicKey(publicKeyBase64);
        return myKeyDto;
    }

}
