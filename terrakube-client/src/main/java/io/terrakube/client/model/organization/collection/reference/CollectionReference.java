package io.terrakube.client.model.organization.collection.reference;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.terrakube.client.model.generic.Resource;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CollectionReference extends Resource {
    private CollectionReferenceAttributes attributes;
    private Relationships relationships;
}
