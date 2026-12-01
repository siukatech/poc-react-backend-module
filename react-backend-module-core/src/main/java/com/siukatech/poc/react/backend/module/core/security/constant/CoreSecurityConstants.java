package com.siukatech.poc.react.backend.module.core.security.constant;

public interface CoreSecurityConstants {

    // 1) Resource Type Constant
    interface ResourceType {
        String APPLICATION = "APPLICATION";
    }

    // 2) Access Right Constant
    interface AccessRight {
        String VIEW = "view";
    }

    interface ClientRegistrationId {
        String REGISTRATION_ID_KEYCLOAK = "keycloak";
    }

}