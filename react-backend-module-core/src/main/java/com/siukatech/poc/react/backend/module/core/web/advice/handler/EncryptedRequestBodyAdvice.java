package com.siukatech.poc.react.backend.module.core.web.advice.handler;

import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.business.dto.UserDossierDto;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedDetail;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;
import com.siukatech.poc.react.backend.module.core.security.model.MyAuthenticationToken;
import com.siukatech.poc.react.backend.module.core.web.advice.helper.EncryptedBodyAdviceHelper;
import com.siukatech.poc.react.backend.module.core.web.context.EncryptedBodyContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.lang.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.UUID;

/**
 * Reference:
 * https://medium.com/javarevisited/requestbodyadvice-implementation-springboot-cc687a915646
 */
@Slf4j
@Component
@RestControllerAdvice
public class EncryptedRequestBodyAdvice extends RequestBodyAdviceAdapter {

    private final EncryptedBodyContext encryptedBodyContext;
    private final EncryptedBodyAdviceHelper encryptedBodyAdviceHelper;

    private EncryptedRequestBodyAdvice(EncryptedBodyContext encryptedBodyContext
            , EncryptedBodyAdviceHelper encryptedBodyAdviceHelper
    ) {
        this.encryptedBodyContext = encryptedBodyContext;
        this.encryptedBodyAdviceHelper = encryptedBodyAdviceHelper;
    }

    @Override
    public boolean supports(MethodParameter methodParameter, Type targetType
            , Class<? extends HttpMessageConverter<?>> converterType) {
        boolean resultFromAnnotation = this.encryptedBodyAdviceHelper.isEncryptedApiController(methodParameter);
        return resultFromAnnotation;
    }

    @Override
    public HttpInputMessage beforeBodyRead(HttpInputMessage inputMessage
            , MethodParameter methodParameter, Type targetType
            , Class<? extends HttpMessageConverter<?>> converterType) throws IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = authentication.getName();
        UserDossierDto userDossierDto = null;
        MyKeyDto myKeyDto = null;
        if (authentication instanceof MyAuthenticationToken myAuthenticationToken) {
            userDossierDto = myAuthenticationToken.getUserDossierDto();
            myKeyDto = userDossierDto.getMyKeyDto();
        }

        log.debug("beforeBodyRead - methodParameter.getMethod.getName: [" + methodParameter.getMethod().getName()
                + "], methodParameter.getParameterType.getName: [" + methodParameter.getParameterType().getName()
                + "], userId: [" + userId
                + "], myKeyDto.getUserId: [" + (myKeyDto == null ? "NULL" : myKeyDto.getUserId())
                + "], authentication.getName: [" + (authentication == null ? "NULL" : authentication.getName())
                + "], authentication.isAuthenticated: [" + (authentication == null ? "NULL" : authentication.isAuthenticated())
                + "]");
        //return inputMessage;

        try (InputStream inputStream = inputMessage.getBody()) {
            byte[] body = StreamUtils.copyToByteArray(inputStream);

            String encryptedRequestBody = new String(body);
            EncryptedDetail encryptedDetail = this.encryptedBodyAdviceHelper
                    .decryptDataBase64ToBodyDetail(encryptedRequestBody
                            , myKeyDto
                    );

            EncryptedInfo encryptedInfo = encryptedDetail.encryptedInfo();
            byte[] decryptedData = encryptedDetail.decryptedData();
            String decryptedDataStr = new String(decryptedData);

            log.debug("beforeBodyRead - userId: [" + userId
                    + "], encryptedInfo.key: [" + encryptedInfo.key()
//                    + "], encryptedInfo.iv: [" + encryptedInfo.iv()
                    + "], decryptedDataStr: [" + decryptedDataStr
                    + "]");

            this.encryptedBodyContext.setMyKeyDto(myKeyDto);
            this.encryptedBodyContext.setEncryptedDetail(encryptedDetail);
            this.encryptedBodyContext.setObjectId(UUID.randomUUID().toString());

//            this.prepareEncryptedBodyContextToRequestScope(myKeyDto, encryptedDetail);

            DecodeHttpInputMessage decodeHttpInputMessage =
                    new DecodeHttpInputMessage(inputMessage.getHeaders()
                            , new ByteArrayInputStream(decryptedData)
                    );
            return decodeHttpInputMessage;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Object afterBodyRead(Object body, HttpInputMessage inputMessage
            , MethodParameter methodParameter, Type targetType
            , Class<? extends HttpMessageConverter<?>> converterType) {
        log.debug("afterBodyRead - methodParameter.getMethod.getName: [" + methodParameter.getMethod().getName()
                + "], methodParameter.getParameterType.getName: [" + methodParameter.getParameterType().getName()
                + "]");
        return body;
    }

    @Override
    public Object handleEmptyBody(@Nullable Object body, HttpInputMessage inputMessage
            , MethodParameter methodParameter, Type targetType
            , Class<? extends HttpMessageConverter<?>> converterType) {
        log.debug("handleEmptyBody - methodParameter.getMethod.getName: [" + methodParameter.getMethod().getName()
                + "], methodParameter.getParameterType.getName: [" + methodParameter.getParameterType().getName()
                + "]");
        return body;
    }

    public void prepareEncryptedBodyContextToRequestScope(MyKeyDto myKeyDto, EncryptedDetail encryptedDetail) {
        EncryptedBodyContext encryptedBodyContext = new EncryptedBodyContext();
        encryptedBodyContext.setMyKeyDto(myKeyDto);
        encryptedBodyContext.setEncryptedDetail(encryptedDetail);
        encryptedBodyContext.setObjectId(UUID.randomUUID().toString());
        RequestAttributes currentRequestAttributes = RequestContextHolder.currentRequestAttributes();
        currentRequestAttributes.setAttribute(EncryptedBodyContext.CONTEXT_NAME, encryptedBodyContext, RequestAttributes.SCOPE_REQUEST);
        RequestContextHolder.setRequestAttributes(currentRequestAttributes);
    }

}
