package com.siukatech.poc.react.backend.module.core.security.extractor;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;

import java.util.Map;

public class HandlerMethodArgsExtractor {

    @SuppressWarnings("unchecked")
    public static Object[] resolveArgsFromHandlerMethod(HandlerMethod handlerMethod) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return new Object[handlerMethod.getMethodParameters().length];
        }

        HttpServletRequest request = attributes.getRequest();
        MethodParameter[] methodParameters = handlerMethod.getMethodParameters();
        Object[] args = new Object[methodParameters.length];

        // 1. Extract Path Variables map prepared by HandlerMapping
        Map<String, String> pathVariables = (Map<String, String>) request
                .getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);

        // 2. Loop through each MethodParameter and match its annotation
        for (int i = 0; i < methodParameters.length; i++) {
            MethodParameter param = methodParameters[i];

            // Handle @PathVariable
            if (param.hasParameterAnnotation(PathVariable.class)) {
                PathVariable pathVariableAnno = param.getParameterAnnotation(PathVariable.class);
                String paramName = getParameterName(param, pathVariableAnno != null ? pathVariableAnno.value() : null);
                if (pathVariables != null && pathVariables.containsKey(paramName)) {
                    args[i] = convertType(pathVariables.get(paramName), param.getParameterType());
                }
            }
            // Handle @RequestParam
            else if (param.hasParameterAnnotation(RequestParam.class)) {
                RequestParam requestParamAnno = param.getParameterAnnotation(RequestParam.class);
                String paramName = getParameterName(param, requestParamAnno != null ? requestParamAnno.value() : null);
                String queryValue = request.getParameter(paramName);
                if (queryValue != null) {
                    args[i] = convertType(queryValue, param.getParameterType());
                }
            }
            // Handle @RequestHeader
            else if (param.hasParameterAnnotation(RequestHeader.class)) {
                RequestHeader headerAnno = param.getParameterAnnotation(RequestHeader.class);
                String headerName = getParameterName(param, headerAnno != null ? headerAnno.value() : null);
                String headerValue = request.getHeader(headerName);
                if (headerValue != null) {
                    args[i] = convertType(headerValue, param.getParameterType());
                }
            }
            // Fallback for unannotated simple parameters matching Path/Query
            else {
                String name = param.getParameterName();
                if (name != null && pathVariables != null && pathVariables.containsKey(name)) {
                    args[i] = convertType(pathVariables.get(name), param.getParameterType());
                } else if (name != null && request.getParameter(name) != null) {
                    args[i] = convertType(request.getParameter(name), param.getParameterType());
                }
            }
        }

        return args;
    }

    private static String getParameterName(MethodParameter param, String annotationValue) {
        if (annotationValue != null && !annotationValue.isBlank()) {
            return annotationValue;
        }
        param.initParameterNameDiscovery(new org.springframework.core.DefaultParameterNameDiscoverer());
        return param.getParameterName();
    }

    private static Object convertType(String value, Class<?> targetType) {
        if (value == null) return null;
        if (Long.class.equals(targetType) || long.class.equals(targetType)) return Long.parseLong(value);
        if (Integer.class.equals(targetType) || int.class.equals(targetType)) return Integer.parseInt(value);
        if (Boolean.class.equals(targetType) || boolean.class.equals(targetType)) return Boolean.parseBoolean(value);
        return value; // Default as String
    }

}
