package com.list.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ObjectNode> handleException(Exception e) {
        log.error("Unhandled exception", e);
        ObjectNode body = objectMapper.createObjectNode();
        body.put("success", false);
        body.put("message", "服务器内部错误，请稍后重试");
        return ResponseEntity.internalServerError().body(body);
    }
}
