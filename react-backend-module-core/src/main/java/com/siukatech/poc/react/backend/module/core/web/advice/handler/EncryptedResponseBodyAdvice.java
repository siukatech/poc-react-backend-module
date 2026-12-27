package com.siukatech.poc.react.backend.module.core.web.advice.handler;

import com.siukatech.poc.react.backend.module.core.business.dto.MyKeyDto;
import com.siukatech.poc.react.backend.module.core.business.dto.UserDossierDto;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedDetail;
import com.siukatech.poc.react.backend.module.core.business.form.encrypted.EncryptedInfo;
import com.siukatech.poc.react.backend.module.core.security.model.MyAuthenticationToken;
import com.siukatech.poc.react.backend.module.core.web.context.EncryptedBodyContext;
import com.siukatech.poc.react.backend.module.core.web.advice.helper.EncryptedBodyAdviceHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * Reference:
 * http://www.javabyexamples.com/quick-guide-to-responsebodyadvice-in-spring-mvc
 */
@Slf4j
@Component
@RestControllerAdvice
public class EncryptedResponseBodyAdvice implements ResponseBodyAdvice {

    // Reference:
    // https://stackoverflow.com/a/3561399
    // Prefix "X-" IS NOT a recommendation for custom http header name.
    // Custom header name is just sensible without the "X-" prefix.
    private static final String HEADER_X_DATA_ENC_INFO = "X-Data-Enc-Info";
    private final EncryptedBodyContext encryptedBodyContext;
    private final EncryptedBodyAdviceHelper encryptedBodyAdviceHelper;

    private EncryptedResponseBodyAdvice(EncryptedBodyContext encryptedBodyContext
            , EncryptedBodyAdviceHelper encryptedBodyAdviceHelper
    ) {
        this.encryptedBodyContext = encryptedBodyContext;
        this.encryptedBodyAdviceHelper = encryptedBodyAdviceHelper;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class converterType) {
        boolean resultFromAnnotation = this.encryptedBodyAdviceHelper.isEncryptedApiController(returnType);
        return resultFromAnnotation;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType
            , MediaType selectedContentType, Class selectedConverterType
            , ServerHttpRequest request, ServerHttpResponse response) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = authentication.getName();

        log.debug("beforeBodyWrite - returnType.getMethod.getName: [" + returnType.getMethod().getName()
                + "], returnType.getParameterName: [" + returnType.getParameterName()
                + "], selectedContentType.getCharset: [" + (selectedContentType == null ? "NULL" : selectedContentType.getCharset())
                + "], selectedConverterType.getName: [" + selectedConverterType.getName()
                + "], object: [" + body.getClass().getName()
                + "], authentication.getName: [" + (authentication == null ? "NULL" : authentication.getName())
                + "], authentication.isAuthenticated: [" + (authentication == null ? "NULL" : authentication.isAuthenticated())
                + "], userId: [" + userId
                + "]");

        MyKeyDto myKeyDto = this.encryptedBodyContext.getMyKeyDto();
        EncryptedDetail encryptedDetail = this.encryptedBodyContext.getEncryptedDetail();
        String headerEncryptedRsaDataBase64 = request.getHeaders().getFirst(HEADER_X_DATA_ENC_INFO);
        EncryptedInfo encryptedInfo = null;
        log.debug("beforeBodyWrite - returnType.getMethod.getName: [" + returnType.getMethod().getName()
                + "], userId: [" + userId
                + "], myKeyDto.getUserId: [" + (myKeyDto == null ? "NULL" : myKeyDto.getUserId())
                + "], encryptedDetail.encryptedInfo.key: [" + (encryptedDetail == null ? "NULL" : encryptedDetail.encryptedInfo().key())
                + "], headerEncryptedRsaDataBase64.length: [" + (headerEncryptedRsaDataBase64 == null ? "NULL" : headerEncryptedRsaDataBase64.length())
                + "], headerEncryptedRsaDataBase64: [" + headerEncryptedRsaDataBase64
                + "]");

        EncryptedBodyContext encryptedBodyContextForDebug = this.resolveEncryptedBodyContext();
        log.debug("beforeBodyWrite - returnType.getMethod.getName: [" + returnType.getMethod().getName()
                        + "], userId: [" + userId
                        + "], myKeyDto: [" + (myKeyDto == null ? "NULL" : "NOT-NULL")
                        + "], encryptedDetail: [" + (encryptedDetail == null ? "NULL" : "NOT-NULL")
                        + "], encryptedBodyContextForDebug: [{}]"
                , encryptedBodyContextForDebug
        );

        // myKeyDto / encryptedDetail are NULL when it is GET / OPTION / HEAD methods
        if (myKeyDto == null) {
            if (authentication instanceof MyAuthenticationToken myAuthenticationToken) {
                UserDossierDto userDossierDto = myAuthenticationToken.getUserDossierDto();
                myKeyDto = userDossierDto.getMyKeyDto();
            }
        }
        if (encryptedDetail == null) {
            try {
                encryptedDetail = this.encryptedBodyAdviceHelper.decryptDataBase64ToBodyDetail(
                        headerEncryptedRsaDataBase64
                        , myKeyDto
                );
                encryptedInfo = encryptedDetail.encryptedInfo();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        } else {
            encryptedInfo = encryptedDetail.encryptedInfo();
        }

        try {
            String encryptedAesDataBase64 = this.encryptedBodyAdviceHelper
                    .encryptBodyToDataBase64(body, encryptedInfo);

            log.debug("beforeBodyWrite - returnType.getMethod.getName: [" + returnType.getMethod().getName()
                    + "], userId: [" + userId
                    + "], myKeyDto.getUserId: [" + (myKeyDto == null ? "NULL" : myKeyDto.getUserId())
                    + "], encryptedInfo.key: [" + (encryptedInfo == null ? "NULL" : encryptedInfo.key())
                    + "], encryptedAesDataBase64.length: [" + (encryptedAesDataBase64 == null ? "NULL" : encryptedAesDataBase64.length())
                    + "]");

            return encryptedAesDataBase64;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public EncryptedBodyContext resolveEncryptedBodyContext() {
        EncryptedBodyContext encryptedBodyContext = (EncryptedBodyContext) RequestContextHolder
                .currentRequestAttributes()
                .getAttribute(
                        EncryptedBodyContext.CONTEXT_NAME, RequestAttributes.SCOPE_REQUEST
                );
        return encryptedBodyContext;
    }

}
