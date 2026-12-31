package io.terrakube.client.model.organization.project.tag;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.terrakube.client.model.generic.Resource;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProjectTag extends Resource {
    private ProjectTagAttributes attributes;
}
