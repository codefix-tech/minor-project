package com.smartgrievance.backend.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Standardized API response envelope matching the /api/v1/ contract:
 * { success, message, data?, error?, meta: { timestamp, path, ... } }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private final boolean success;
    private final String message;
    private final T data;
    private final Object error;
    private final Map<String, Object> meta;

    private ApiResponse(boolean success, String message, T data, Object error, Map<String, Object> meta) {
        this.success = success;
        this.message = message;
        this.data = data;
        this.error = error;
        this.meta = meta;
    }

    public static <T> ApiResponse<T> success(T data, String message, String path) {
        return success(data, message, path, null);
    }

    public static <T> ApiResponse<T> success(T data, String message, String path, Map<String, Object> extraMeta) {
        Map<String, Object> meta = baseMeta(path);
        if (extraMeta != null) {
            meta.putAll(extraMeta);
        }
        return new ApiResponse<>(true, message != null ? message : "Success", data, null, meta);
    }

    public static <T> ApiResponse<T> fail(String message, Object error, String path) {
        return new ApiResponse<>(false, message != null ? message : "An error occurred", null, error, baseMeta(path));
    }

    private static Map<String, Object> baseMeta(String path) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("timestamp", Instant.now().toString());
        meta.put("path", path != null ? path : "");
        return meta;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public T getData() {
        return data;
    }

    public Object getError() {
        return error;
    }

    public Map<String, Object> getMeta() {
        return meta;
    }
}
