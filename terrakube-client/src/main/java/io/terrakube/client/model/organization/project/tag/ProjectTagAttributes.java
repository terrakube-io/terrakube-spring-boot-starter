package io.terrakube.client.model.organization.project.tag;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProjectTagAttributes {
    private String tagId;
    private String value;
}
