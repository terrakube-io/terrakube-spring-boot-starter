package io.terrakube.client.model.internal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TokenRefreshResponse {
    private String token;
    private long expiresAtEpochSeconds;
}
