package com.siukatech.poc.react.backend.module.core.web.advice.service;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public class EncryptionConstants {

    public final static Integer CIPHER_INFO_LENGTH = 344;
    public final static String CIPHER_INFO_SEPARATOR = "|#|";

    public static final String ALGORITHM_PLAINTEXT = "PLAINTEXT";
    public static final String ALGORITHM_AES_CBC = "AES_CBC";
    public static final String ALGORITHM_AES_GCM = "AES_GCM";
}
