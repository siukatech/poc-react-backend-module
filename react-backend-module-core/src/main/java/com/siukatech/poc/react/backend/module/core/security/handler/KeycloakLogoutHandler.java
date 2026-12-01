package com.siukatech.poc.react.backend.module.core.security.handler;


import com.siukatech.poc.react.backend.module.core.security.constant.CoreSecurityConstants;
import com.siukatech.poc.react.backend.module.core.security.oauth2.util.OAuth2UserUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Objects;


/**
 * Reference:
 * https://stackoverflow.com/q/76497592
 * https://stackoverflow.com/q/75910767
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "spring.security.oauth2.logout", name = "handler"
        , havingValue = CoreSecurityConstants.ClientRegistrationId.REGISTRATION_ID_KEYCLOAK)
public class KeycloakLogoutHandler implements LogoutHandler {

    //@Autowired @Qualifier("securityRestTemplate")
    private final RestTemplate restTemplate;

    private final ClientRegistrationRepository clientRegistrationRepository;

    @Value("${spring.security.oauth2.client.provider.keycloak.revoke-uri}")
    private String revokeUri;


    // This is not working, will cause a circular-dependencies - start
//    public KeycloakLogoutHandler(@Qualifier("securityRestTemplate") RestTemplate restTemplate) {
//        this.restTemplate = restTemplate;
//    }
    // This is not working - end

    public KeycloakLogoutHandler(RestTemplateBuilder restTemplateBuilder
            , ClientRegistrationRepository clientRegistrationRepository) {
        log.debug("KeycloakLogoutHandler - constructor");
        this.restTemplate = this.keycloakRestTemplate(restTemplateBuilder);
        this.clientRegistrationRepository = clientRegistrationRepository;
    }

    @Bean(name = "keycloakRestTemplate")
    public RestTemplate keycloakRestTemplate(
            RestTemplateBuilder restTemplateBuilder) {
        return new RestTemplate();
    }

    @Override
    public void logout(HttpServletRequest request, HttpServletResponse response
            , Authentication authentication) {
        String headerAuthorization = request.getHeader("Authorization");
        String accessToken = Objects.nonNull(headerAuthorization) ?
                StringUtils.replaceChars(headerAuthorization, "Bearer ", "") : null;
        log.debug("logout - authentication: [{}], accessToken: [{}]"
                , (authentication == null ? "NULL" : authentication.getName())
                , accessToken
        );
//        logoutFromKeycloak((OidcUser) authentication.getPrincipal());
        if (authentication != null) {
            OidcUser oidcUser = (OidcUser) authentication.getPrincipal();
            logoutFromKeycloak(oidcUser);
        }
        else if (Objects.nonNull(accessToken)) {
            logoutFromKeycloak(accessToken);
        }
        //
        response.setStatus(HttpStatus.OK.value());
    }

    protected void logoutFromKeycloak(OidcUser oidcUser) {
        String endSessionEndpoint = oidcUser.getIssuer() + "/protocol/openid-connect/logout";
        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(endSessionEndpoint)
                .queryParam("id_token_hint", oidcUser.getIdToken().getTokenValue());
        String uriComponentsStr = builder.toUriString();

        log.info("logoutFromKeycloak - endSessionEndpoint: [" + endSessionEndpoint
                + "], uriComponentsStr: [" + uriComponentsStr
                + "]");

        ResponseEntity<String> logoutResponse = restTemplate.getForEntity(
                uriComponentsStr, String.class);
        if (logoutResponse.getStatusCode().is2xxSuccessful()) {
            log.info("logoutFromKeycloak - Successfully logged out from Keycloak");
        }
        else {
            log.error("logoutFromKeycloak - Could not propagate logout to Keycloak");
        }
    }

    protected void logoutFromKeycloak(String accessToken) {
        ClientRegistration clientRegistration = this.clientRegistrationRepository
                .findByRegistrationId(CoreSecurityConstants.ClientRegistrationId
                        .REGISTRATION_ID_KEYCLOAK);
//        OAuth2User oAuth2User = OAuth2UserUtils.getUserInfoFromAccessToken(
//                clientRegistration, accessToken);
//        if (oAuth2User instanceof OidcUser oidcUser) {
//            this.logoutFromKeycloak(oidcUser);
//        }
        this.revokeKeycloakToken(clientRegistration.getClientId(), clientRegistration.getClientSecret(), accessToken);
    }
    public void revokeKeycloakToken(String clientId, String clientSecret, String accessToken) {
        String revocationUrl = this.revokeUri;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> reqBody = new LinkedMultiValueMap<>();
        reqBody.add("client_id", clientId);
        if (clientSecret != null && !clientSecret.isBlank()) {
            reqBody.add("client_secret", clientSecret);
        }
        reqBody.add("token", accessToken);
        reqBody.add("token_type_hint", "access_token");
        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(reqBody, headers);
        try {
            this.restTemplate.postForEntity(revocationUrl, request, Void.class);
        } catch (Exception e) {
            // Handle exception or log revocation warning
        }
    }
}

