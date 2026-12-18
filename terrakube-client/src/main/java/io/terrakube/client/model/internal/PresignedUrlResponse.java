package io.terrakube.client.model.internal;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
public class PresignedUrlResponse {
    private String url;
    private String method;
    private Map<String, String> headers;
    private long expiresAtEpochSeconds;
    private String fallbackApiPath;
    private String sha256;
}
