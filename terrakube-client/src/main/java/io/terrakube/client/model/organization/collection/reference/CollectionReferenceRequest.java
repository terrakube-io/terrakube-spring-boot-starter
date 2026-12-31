package io.terrakube.client.model.organization.collection.reference;

import io.terrakube.client.model.generic.Resource;
import io.terrakube.client.model.response.Response;
import lombok.Getter;

/** The nested URL supplies the collection. Never infer an organization-wide attachment from a missing ID. */
@Getter
public final class CollectionReferenceRequest {
    private final CollectionReference data = new CollectionReference();

    private CollectionReferenceRequest(String scope, String description) {
        CollectionReferenceAttributes attributes = new CollectionReferenceAttributes();
        attributes.setScope(scope);
        attributes.setDescription(description);
        data.setType("reference");
        data.setAttributes(attributes);
    }

    /** Omit scope for 2.34. Servers from 2.35 onwards default to WORKSPACE. */
    public static CollectionReferenceRequest workspace(String workspaceId, String description) {
        CollectionReferenceRequest request = new CollectionReferenceRequest(null, description);
        Relationships relationships = new Relationships();
        relationships.setWorkspace(target("workspace", workspaceId));
        request.data.setRelationships(relationships);
        return request;
    }

    /** Requires Terrakube 2.35 or later. */
    public static CollectionReferenceRequest project(String projectId, String description) {
        CollectionReferenceRequest request = new CollectionReferenceRequest("PROJECT", description);
        Relationships relationships = new Relationships();
        relationships.setProject(target("project", projectId));
        request.data.setRelationships(relationships);
        return request;
    }

    /** Requires Terrakube 2.35 or later. Applies to the entire organization. */
    public static CollectionReferenceRequest organization(String description) {
        return new CollectionReferenceRequest("ORGANIZATION", description);
    }

    /** PATCH only the description. Changing the target requires a new reference. */
    public static CollectionReferenceRequest description(String referenceId, String description) {
        if (description == null) {
            throw new IllegalArgumentException("Use an empty string to clear the description");
        }
        CollectionReferenceRequest request = new CollectionReferenceRequest(null, description);
        request.data.setId(requiredId("reference", referenceId));
        return request;
    }

    private static Response<Resource> target(String type, String id) {
        Resource resource = new Resource();
        resource.setType(type);
        resource.setId(requiredId(type, id));
        Response<Resource> relationship = new Response<>();
        relationship.setData(resource);
        return relationship;
    }

    private static String requiredId(String type, String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(type + " ID is required");
        }
        return id;
    }
}
