package io.terrakube.client.model.organization.project;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProjectAttributes {
    private String name;
    private String description;
    private String ownerTeam;
    private String landingTab;
    private String defaultTerraformVersion;
    private String defaultTemplate;
    private String defaultExecutionMode;
    // Missing on older servers. False explicitly opts out of inheriting the organization agent.
    private Boolean inheritAgent;
}
