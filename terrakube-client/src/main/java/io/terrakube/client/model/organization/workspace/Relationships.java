package io.terrakube.client.model.organization.workspace;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.terrakube.client.model.generic.Resource;
import io.terrakube.client.model.response.Response;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Relationships {
    JobData job;
    OrganizationData organization;
    VariableData variable;
    VcsData vcs;
    SshData ssh;
    HistoryData history;
    AccessData access;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Response<Resource> project;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Response<Resource> agent;
}
