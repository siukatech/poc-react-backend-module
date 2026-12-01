package com.siukatech.poc.react.backend.module.core.security.oauth2.util;

import lombok.NoArgsConstructor;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.time.Instant;
import java.util.Set;

@NoArgsConstructor
public class OAuth2UserUtils {

    public static OAuth2User getUserInfoFromAccessToken(
            ClientRegistration clientRegistration, String accessToken) {
        OAuth2AccessToken oAuth2AccessToken = convertStringToOAuth2AccessToken(accessToken);
        OAuth2User oAuth2User = getUserInfoFromAccessToken(clientRegistration, oAuth2AccessToken);
        return oAuth2User;
    }

    public static OAuth2User getUserInfoFromAccessToken(
            ClientRegistration clientRegistration, OAuth2AccessToken oAuth2AccessToken) {
        // Wrap your access token in an OAuth2UserRequest
        OAuth2UserRequest userRequest = new OAuth2UserRequest(clientRegistration, oAuth2AccessToken);
        // DefaultOAuth2UserService handles fetching user details from the provider's UserInfo URI
        DefaultOAuth2UserService userService = new DefaultOAuth2UserService();
        OAuth2User oAuth2User = userService.loadUser(userRequest);
        return oAuth2User;
    }

    public static OAuth2AccessToken convertStringToOAuth2AccessToken(String tokenValue) {
        return new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER
                , tokenValue
                , Instant.now()  // Issued At
                , Instant.now().plusSeconds(3600)  // Expires At (e.g., 1 hour later)
                , Set.of("openid", "profile", "email") // Explicitly attach scopes required for UserInfo
        );
    }

    public static String getIdTokenValue(OAuth2User oauth2User) {
        if (oauth2User instanceof OidcUser oidcUser) {
            OidcIdToken idToken = oidcUser.getIdToken();
            return idToken.getTokenValue(); // Raw JWT string
        }
        return null; // Not an OIDC user or no ID Token present
    }

}
