# Spring Boot Starter to consume Terrakube Api

## Introduction

This repository is for Spring Boot Starters of Terrakube feign Client.

### Build library

To build the library locally use the following command.

```
mvn install -Dgpg.skip
```

## Client library

Simply add the following dependency to your project's `pom.xml` will enable you to use the `TerrakubeClient` class.

```xml
<dependency>
    <groupId>io.terrakube.client</groupId>
    <artifactId>terrakube-spring-boot-starter</artifactId>
    <version>1.2.0</version>
</dependency>
```

## Example
```java
class ApiClientStarterSampleApplicationTests {

    @Autowired
    TerrakubeClient terrakubeClient;

    @Test
    void contextLoads() {
        terrakubeClient.getAllOrganizations().getData().size();
    }
}
```

For an application outside the cluster, use the HTTPS API address and a scoped personal access token. Supply the token through your runtime secret configuration.

```properties
io.terrakube.client.url=https://terrakube-api.example.com
io.terrakube.client.enableSecurity=true
io.terrakube.client.secretKey=${TERRAKUBE_TOKEN}
io.terrakube.client.credentialType=PAT
```

## Projects and collection references

These methods are new in this branch. If you implement `TerrakubeClient` yourself, implement the new methods before upgrading. Spring creates the Feign implementation automatically when no client bean is supplied.

Use `getProjects(organizationId)` to list projects on 2.34 or 2.35. For large organizations on 2.35, call `getProjectPage(organizationId, pageNumber, pageSize)` starting at page 1. Read the tags copied to new workspaces with `getProjectTags(organizationId, projectId)`.

Use `getProjectById(organizationId, projectId)` to read the owner, landing tab and workspace defaults. On older servers, missing settings such as `inheritAgent` return `null`. An explicit `false` means the project overrides the organization's agent setting.

Organization responses include the default project and managed-in-code settings when available. Workspace responses include project and agent links, inheritance flags, effective execution settings and drift details. A missing drift count means no count was reported. A count of zero is a measured result.

```java
import io.terrakube.client.model.organization.collection.reference.CollectionReferenceRequest;

// Link one workspace on Terrakube 2.34 or 2.35.
var request = CollectionReferenceRequest.workspace(workspaceId, "Build settings");
var reference = client.createCollectionReference(request, organizationId, collectionId).getData();
var update = CollectionReferenceRequest.description(reference.getId(), "Build and test settings");
client.updateCollectionReference(update, organizationId, collectionId, reference.getId());
```

Workspace requests omit `scope` for compatibility with 2.34. On 2.35, use `project(projectId, description)` to share the collection with one project. Use `organization(description)` only if every workspace in the organization should receive it, including unassigned workspaces.

Use `getCollectionReferences(organizationId, collectionId)` to check existing links. Updating a link changes its description only. To change the target, remove the old link with `deleteCollectionReference(organizationId, collectionId, referenceId)` and create a new one.

## Supported Properties 
| Name                               | Description                                  |
|:-----------------------------------|----------------------------------------------|
| io.terrakube.client.url            | Terrakube API Url                            |
| io.terrakube.client.enableSecurity | Add bearer token in every request to the API |
| io.terrakube.client.credentialType | PAT (Personal Access Token)                  |
| io.terrakube.client.secretKey      | PAT Token from Terrakube                     |

