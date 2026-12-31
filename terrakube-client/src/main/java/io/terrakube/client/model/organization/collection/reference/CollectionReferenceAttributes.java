package io.terrakube.client.model.organization.collection.reference;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CollectionReferenceAttributes {
    private String description;
    // WORKSPACE, PROJECT or ORGANIZATION. Leave a missing scope unset on a 2.34 response.
    private String scope;
}
