package io.terrakube.client.model.organization;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.terrakube.client.model.generic.Resource;
import io.terrakube.client.model.response.Response;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Relationships {
    JobData job;
    ModuleData module;
    WorkspaceData workspace;
    ProviderData provider;
    VcsData vcs;
    TeamData team;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Response<Resource> defaultAgent;
}
