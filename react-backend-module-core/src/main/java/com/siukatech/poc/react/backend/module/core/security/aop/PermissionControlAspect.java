package com.siukatech.poc.react.backend.module.core.security.aop;

import com.siukatech.poc.react.backend.module.core.security.annotation.PermissionControl;
import com.siukatech.poc.react.backend.module.core.security.annotation.ResourceCheck;
import com.siukatech.poc.react.backend.module.core.security.evaluator.RbacPermissionControlEvaluator;
import com.siukatech.poc.react.backend.module.core.security.evaluator.RlacResourceCheckEvaluator;
import com.siukatech.poc.react.backend.module.core.security.exception.PermissionControlNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;

@Slf4j
@Aspect
//@Component
//@Lazy
public class PermissionControlAspect {

    private final RbacPermissionControlEvaluator rbacPermissionControlEvaluator;
    private final RlacResourceCheckEvaluator rlacResourceCheckEvaluator;

    public PermissionControlAspect(
            RbacPermissionControlEvaluator rbacPermissionControlEvaluator
            , RlacResourceCheckEvaluator rlacResourceCheckEvaluator
    ) {
        this.rbacPermissionControlEvaluator = rbacPermissionControlEvaluator;
        this.rlacResourceCheckEvaluator = rlacResourceCheckEvaluator;
    }

    //    @Before("@annotation(com.siukatech.poc.react.backend.module.core.security.annotation.PermissionControl)")
//    public void evaluate(JoinPoint joinPoint) throws Throwable {
    @Before("@annotation(permissionControl)")
    public void evaluate(JoinPoint joinPoint, PermissionControl permissionControl) throws Throwable {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = authentication == null ? "NULL" : authentication.getName();
        log.debug("evaluate - userId: [{}], start", userId);

        String controllerName = joinPoint.getTarget().getClass().getName();
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
//        String methodName = method.getDeclaringClass().getSimpleName() + "." + method.getName();
        String methodName = method.getName();
//        PermissionControl permissionControl = AnnotationUtils.findAnnotation(
//                method, PermissionControl.class);
        Object[] args = joinPoint.getArgs();

        // ==========================================
        // 2. RBAC Evaluation (API-Level Permission)
        // ==========================================
        if (StringUtils.hasText(permissionControl.accessRight())) {
            log.info("evaluate - [Security-RBAC] Checking API [{}] accessRight [{}] for method [{}]"
                    , permissionControl.appResourceId(), permissionControl.accessRight(), methodName);
            boolean rbacPassed = false;
            rbacPassed = rbacPermissionControlEvaluator.evaluate(permissionControl, method, authentication);
            if (!rbacPassed) {
                log.warn("evaluate - [Security-RBAC] Denied! Method [{}] AppResourceId [{}] requires permission [{}]"
                        , methodName, permissionControl.appResourceId(), permissionControl.accessRight());
                throw new PermissionControlNotFoundException("RBAC Permission Denied");
            }
        }

        // ==========================================
        // 3. RLAC Evaluation (Resource-Level Control)
        // ==========================================
        ResourceCheck resourceCheck = permissionControl.resourceCheck();
        this.rlacResourceCheckEvaluator.evaluate(resourceCheck, args, permissionControl, authentication, controllerName, methodName);
        //
    }

}