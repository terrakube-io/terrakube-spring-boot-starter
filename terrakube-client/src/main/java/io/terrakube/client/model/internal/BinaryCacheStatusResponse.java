package io.terrakube.client.model.internal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BinaryCacheStatusResponse {
    private String status;
    private String downloadUrl;
    private String sha256;
    private String fallbackApiPath;
    private Integer retryAfterSeconds;
    private String error;
}
