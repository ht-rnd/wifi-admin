package com.luv2code.ht.wifiadmin.rest.handler.response;

public record ValidationErrorResponse(
        String object,
        String field,
        Object rejectedValue,
        String message
) {}