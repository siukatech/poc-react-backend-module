package com.siukatech.poc.react.backend.module.core.web.advice.helper;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedDetail;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;
import com.siukatech.poc.react.backend.module.core.global.config.AppCoreProp;
import com.siukatech.poc.react.backend.module.core.util.EncryptionUtils;
import com.siukatech.poc.react.backend.module.core.web.advice.service.EncryptionConstants;
import com.siukatech.poc.react.backend.module.core.web.advice.service.PayloadEncryptionService;
import com.siukatech.poc.react.backend.module.core.web.annotation.base.EncryptedController;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.lang.annotation.Annotation;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
public class EncryptedBodyAdviceHelper {

    private final ObjectMapper objectMapper;
    private final AppCoreProp appCoreProp;
    private final RestTemplate oauth2ClientRestTemplate;
    private final PayloadEncryptionService payloadEncryptionService;


    public EncryptedBodyAdviceHelper(ObjectMapper objectMapper
            , AppCoreProp appCoreProp
            , RestTemplate oauth2ClientRestTemplate
            , PayloadEncryptionService payloadEncryptionService
    ) {
        this.objectMapper = objectMapper;
        this.appCoreProp = appCoreProp;
        this.oauth2ClientRestTemplate = oauth2ClientRestTemplate;
        this.payloadEncryptionService = payloadEncryptionService;
    }

    public String encryptBodyToDataBase64(Object body
            , EncryptedInfo encryptedInfo) throws Exception {
        String bodyStr = this.objectMapper.writeValueAsString(body);
        String encryptedAesDataBase64 = this.payloadEncryptionService.encryptData(bodyStr, encryptedInfo);
        log.debug("encryptBodyToDataBase64 - encryptedDataBase64: [" + encryptedAesDataBase64
                + "]");
        return encryptedAesDataBase64;
    }

    public EncryptedDetail decryptDataBase64ToBodyDetail(
            String encryptedDataBase64
            , MyKeyDto myKeyDto
    ) throws Exception {
        String userId = myKeyDto.getUserId();
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], start");
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], encryptedDataBase64.length: [" + encryptedDataBase64.length()
                + "], encryptedDataBase64: [" + encryptedDataBase64
                + "]");
        byte[] encryptedData = Base64.getDecoder().decode(encryptedDataBase64.getBytes(StandardCharsets.UTF_8));
        String encryptedDataStr = new String(encryptedData);
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], encryptedDataStr: [" + encryptedDataStr
                + "]");
        String[] encryptedDataArr = this.resolveRsaInfoAesContent(
                encryptedDataStr
//                encryptedDataBase64
        );
        String encryptedRsaInfo = encryptedDataArr[0];
        String encryptedAesContent = null;
        if (encryptedDataArr.length > 1) {
            encryptedAesContent = encryptedDataArr[1];
        }
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], encryptedDataArr.length: [" + encryptedDataArr.length
                + "], encryptedRsaInfo: [" + encryptedRsaInfo
                + "], encryptedAesContent: [" + encryptedAesContent
                + "], myKeyDto.getPublicKey: [" + myKeyDto.getPublicKey()
                + "], myKeyDto.getPrivateKey: [" + myKeyDto.getPrivateKey()
                + "]");
        byte[] decryptedRsaInfoData = EncryptionUtils.decryptWithRsaPrivateKey(
                Base64.getDecoder().decode(encryptedRsaInfo)
                , myKeyDto.getPrivateKey()
        );
        String decryptedRsaInfoStr = new String(decryptedRsaInfoData);
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], decryptedRsaInfoStr: [" + decryptedRsaInfoStr
                + "]");
        EncryptedInfo encryptedInfo = this.payloadEncryptionService.deserializeInfo(decryptedRsaInfoStr);
        byte[] decryptedAesContentData = this.payloadEncryptionService.decryptData(encryptedAesContent, encryptedInfo);
        String decryptedAesContentStr = Objects.isNull(decryptedAesContentData) ? null : new String(decryptedAesContentData);
        log.debug("decryptDataBase64ToBodyDetail - userId: [" + userId
                + "], decryptedAesContentData.length: [" + (decryptedAesContentData == null ? "NULL" : decryptedAesContentData.length)
                + "], decryptedAesContentStr: [" + decryptedAesContentStr
                + "]");
        EncryptedDetail encryptedDetail = new EncryptedDetail(
                null, encryptedInfo, decryptedAesContentData);
        return encryptedDetail;
    }

    public boolean isEncryptedApiController(MethodParameter methodParameter) {
        boolean resultFromAnnotation = false;
        List<Annotation> annotationList = null;
        annotationList = Arrays.stream(methodParameter.getMethod().getDeclaringClass().getAnnotations())
                // The flatMap is added to collect the nested annotations from annotation.
                .flatMap(annotation -> Arrays.stream(annotation.annotationType().getAnnotations()))
                .collect(Collectors.toList());
        Annotation encryptedControllerAnnotation = AnnotationUtils.findAnnotation(
                methodParameter.getDeclaringClass(), EncryptedController.class);
        resultFromAnnotation = (encryptedControllerAnnotation != null);

        log.debug("isEncryptedApiController - methodParameter.getMethod.getName: [" + methodParameter.getMethod().getName()
                + "], methodParameter.getParameterType.getName: [" + methodParameter.getParameterType().getName()
                + "], methodParameter.getMember.getName: [" + methodParameter.getMember().getName()
                + "], methodParameter.getMethod.getDeclaringClass.getName: [" + methodParameter.getMethod().getDeclaringClass().getName()
                + "], encryptedControllerAnnotation: [" + encryptedControllerAnnotation
                + "], resultFromAnnotation: [" + resultFromAnnotation
                + "]");

        annotationList.stream().forEach(annotation -> {
            log.trace("isEncryptedApiController - annotationList - annotation: [" + annotation.annotationType().getName() + "]");
        });
        String annotationListStr = annotationList.stream().map(annotation -> annotation.annotationType().getName())
                .reduce((acc, name) -> acc + ", " + name)
                .orElse("");
        log.debug("isEncryptedApiController - annotationListStr: [{}]", annotationListStr);

        return resultFromAnnotation;
    }

    private String[] resolveRsaInfoAesContent(String encryptedDataStr) {
        List<String> encryptedDataList = new ArrayList<>();
        String[] encryptedDataArr = StringUtils.split(encryptedDataStr, EncryptionConstants.CIPHER_INFO_SEPARATOR);
//        String encryptedRsaInfo = encryptedDataStr.substring(0, CIPHER_INFO_LENGTH);
        String encryptedRsaInfo = encryptedDataArr[0];
        log.debug("resolveRsaInfoAesContent - CIPHER_INFO_LENGTH: [{}"
                        + "], encryptedDataArr.length: [{}"
                        + "], encryptedDataArr: [{}"
                        + "], encryptedDataStr: [{}"
                        + "], encryptedRsaInfo: [{}"
                        + "]"
                , EncryptionConstants.CIPHER_INFO_LENGTH
                , encryptedDataArr.length
                , encryptedDataArr
                , encryptedDataStr
                , encryptedRsaInfo
        );
//        String encryptedAesContent = encryptedDataStr.substring(CIPHER_INFO_LENGTH);
        String encryptedAesContent = (encryptedDataArr.length > 1 ? encryptedDataArr[1] : "");
        encryptedDataList.add(encryptedRsaInfo);
        encryptedDataList.add(encryptedAesContent);
        log.debug("resolveRsaInfoAesContent - CIPHER_INFO_LENGTH: [{}"
                        + "], encryptedDataStr: [{}"
                        + "], encryptedRsaInfo: [{}"
                        + "], encryptedAesContent: [{}"
                        + "]"
                , EncryptionConstants.CIPHER_INFO_LENGTH
                , encryptedDataStr
                , encryptedRsaInfo
                , encryptedAesContent
        );
        return encryptedDataList.toArray(new String[encryptedDataList.size()]);
    }

}

