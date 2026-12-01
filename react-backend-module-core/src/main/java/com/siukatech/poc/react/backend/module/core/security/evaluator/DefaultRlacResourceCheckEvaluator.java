package com.siukatech.poc.react.backend.module.core.security.evaluator;

import com.siukatech.poc.react.backend.module.core.security.annotation.PermissionControl;
import com.siukatech.poc.react.backend.module.core.security.annotation.ResourceCheck;
import com.siukatech.poc.react.backend.module.core.security.exception.PermissionControlExceptionRec;
import com.siukatech.poc.react.backend.module.core.security.exception.PermissionControlNotFoundException;
import com.siukatech.poc.react.backend.module.core.security.resourcechecker.NoneResourceChecker;
import com.siukatech.poc.react.backend.module.core.security.resourcechecker.ResourceCheckResult;
import com.siukatech.poc.react.backend.module.core.security.resourcechecker.ResourceChecker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.lang.NonNullApi;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
public class DefaultRlacResourceCheckEvaluator
        implements RlacResourceCheckEvaluator
//        , ApplicationContextAware
{

    private final ApplicationContext applicationContext;

    public DefaultRlacResourceCheckEvaluator(
            ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

//    @Override
//    public void setApplicationContext(ApplicationContext applicationContext)
//            throws BeansException {
//        this.applicationContext = applicationContext;
//    }

    @Override
    public void evaluate(ResourceCheck resourceCheck
            , Object[] args
            , PermissionControl permissionControl
            , Authentication authentication
            , String controllerName
            , String methodName
    ) throws Exception {

        if (Objects.nonNull(resourceCheck)) {
            Class<? extends ResourceChecker> resourceCheckerClazz = resourceCheck.resourceChecker();
            String checkMethod = resourceCheck.checkMethod();
            boolean skipChecker = resourceCheck.skipChecker();
            String appResourceId = Objects.nonNull(permissionControl)?permissionControl.appResourceId():null;
            String accessRight = Objects.nonNull(permissionControl)?permissionControl.accessRight():null;

            // Resolve method name: Use explicit name if provided, else default to controller method name
            String targetCheckMethodName = StringUtils.hasText(checkMethod)
                    ? resourceCheck.checkMethod()
                    : methodName;

            log.info("evaluate - [Security-RLAC] Checking appResourceId: [{}]"
                            + ", controllerName: [{}], methodName: [{}]"
                            + ", resourceCheckerClazz: [{}], checkMethod: [{}]"
                            + ", targetCheckMethodName: [{}]"
                            + ", skipChecker: [{}]"
                    , appResourceId
                    , controllerName, methodName
                    , resourceCheckerClazz.getSimpleName(), checkMethod
                    , targetCheckMethodName
                    , skipChecker
            );

            // 1. Bypass immediately if skipChecker is true
            if (skipChecker) {
                log.warn("evaluate - [Security-RLAC] skipChecker - controllerName: [{}], methodName: [{}]"
                                + ", resourceCheckerClazz: [{}], checkMethod: [{}], targetCheckMethodName: [{}]"
                        , controllerName, methodName
                        , resourceCheckerClazz.getSimpleName(), checkMethod
                        , targetCheckMethodName
                );
                return;
            }

            // 2. Validate that a real checker class was specified when skipChecker is false
            if (resourceCheckerClazz == NoneResourceChecker.class) {
                throw new IllegalArgumentException(
                        "A valid ResourceChecker class must be specified on @ResourceCheck unless 'skipChecker = true'."
                );
            }

//            Object[] args = joinPoint.getArgs();
            Object checkerBean = this.applicationContext.getBean(resourceCheckerClazz);

            // Find matching method on target bean using resolved method name
            Method targetCheckMethod = this.findMatchingMethod(resourceCheckerClazz, targetCheckMethodName, args);

            if (targetCheckMethod == null) {
                throw new IllegalStateException(
                        String.format("No matching method '%s' found in %s with %d arguments.",
                                methodName, resourceCheckerClazz.getName(), args.length)
                );
            }

            // 3. Invoke permission check
            ResourceCheckResult resourceCheckResult;
            try {
                resourceCheckResult = (ResourceCheckResult) targetCheckMethod.invoke(checkerBean, args);
            } catch (InvocationTargetException | IllegalAccessException e) {
                // Rethrow target exception if checker method throws custom exception
                throw e;
            }
            if (!resourceCheckResult.isHasAccess()) {
                // Format using Stream
                String outputMapStr = resourceCheckResult.getOutputMap().entrySet()
                        .stream()
                        .map(entry -> String.format("key: [%s], value: [%s]", entry.getKey(), entry.getValue()))
                        .collect(Collectors.joining(", "));
//                throw new AccessDeniedException(
//                        String.format("Access denied by %s.%s, outputMapStr: [%s]", resourceCheckerClazz.getSimpleName(), methodName, outputMapStr)
//                );
                PermissionControlExceptionRec permissionControlExceptionRec = new PermissionControlExceptionRec(
                        authentication
                        , controllerName, methodName
                        , Objects.nonNull(permissionControl) ? permissionControl.toString() : "NULL"
                        , appResourceId
                        , accessRight
                        , resourceCheckerClazz.getName()
                        , checkMethod
                        , String.valueOf(skipChecker)
                        , (mga) -> {}
                );
                throw PermissionControlNotFoundException.toPermissionControlNotFoundException(permissionControlExceptionRec);
            }
        }
        else {
            PermissionControlExceptionRec permissionControlExceptionRec = new PermissionControlExceptionRec(
                    authentication
                    , controllerName, methodName
                    , "NULL"
                    , "NULL", "NULL"
                    , "NULL", "NULL"
                    , "NULL"
                    , (mga) -> {}
            );
            throw PermissionControlNotFoundException.toPermissionControlNotFoundException(permissionControlExceptionRec);
        }
    }

    private Method findMatchingMethod(Class<?> clazz, String methodName, Object[] args) {
        for (Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName) && method.getParameterCount() == args.length) {
                if (isAssignable(method.getParameterTypes(), args)) {
                    return method;
                }
            }
        }
        return null;
    }

    private boolean isAssignable(Class<?>[] paramTypes, Object[] args) {
        for (int i = 0; i < paramTypes.length; i++) {
            if (args[i] != null) {
                // Handle primitive wrappers (e.g. Integer.TYPE vs java.lang.Integer)
                Class<?> paramType = wrapPrimitive(paramTypes[i]);
                if (!paramType.isAssignableFrom(args[i].getClass())) {
                    return false;
                }
            }
        }
        return true;
    }

    private Class<?> wrapPrimitive(Class<?> clazz) {
        if (!clazz.isPrimitive()) return clazz;
        if (clazz == int.class) return Integer.class;
        if (clazz == long.class) return Long.class;
        if (clazz == boolean.class) return Boolean.class;
        if (clazz == double.class) return Double.class;
        if (clazz == float.class) return Float.class;
        if (clazz == byte.class) return Byte.class;
        if (clazz == char.class) return Character.class;
        if (clazz == short.class) return Short.class;
        return clazz;
    }

}
