package io.terrakube.client.model.organization.project;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.terrakube.client.model.generic.Resource;
import io.terrakube.client.model.response.Response;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Relationships {
    private Response<Resource> organization;
    private Response<Resource> defaultAgent;
}
