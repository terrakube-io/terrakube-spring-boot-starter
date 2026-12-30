package io.terrakube.client.model.organization;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrganizationAttributes {
    private String name;
    private String description;

    @JsonProperty("default_project_id")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String defaultProjectId;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String projectLandingTab;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String executionMode;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String managedInCodeRepository;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String managedInCodeMode;
}
