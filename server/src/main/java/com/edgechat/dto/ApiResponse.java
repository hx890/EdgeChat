package com.edgechat.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse {
    private Boolean ok;
    private String error;

    public static ApiResponse ok() {
        ApiResponse r = new ApiResponse();
        r.setOk(true);
        return r;
    }

    public static ApiResponse error(String message) {
        ApiResponse r = new ApiResponse();
        r.setError(message);
        return r;
    }
}
