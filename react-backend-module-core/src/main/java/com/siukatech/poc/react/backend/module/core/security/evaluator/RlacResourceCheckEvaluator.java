package com.siukatech.poc.react.backend.module.core.security.evaluator;

import com.siukatech.poc.react.backend.module.core.security.annotation.PermissionControl;
import com.siukatech.poc.react.backend.module.core.security.annotation.ResourceCheck;
import org.springframework.security.core.Authentication;

public interface RlacResourceCheckEvaluator {

    void evaluate(ResourceCheck resourceCheck
            , Object[] args
            , PermissionControl permissionControl
            , Authentication authentication
            , String controllerName
            , String methodName
    ) throws Exception;

}
