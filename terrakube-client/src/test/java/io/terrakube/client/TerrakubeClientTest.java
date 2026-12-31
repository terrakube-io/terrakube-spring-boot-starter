package io.terrakube.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import feign.Feign;
import feign.http2client.Http2Client;
import feign.jackson.JacksonDecoder;
import feign.jackson.JacksonEncoder;
import io.terrakube.client.model.federated.Federated;
import io.terrakube.client.model.federated.claim.FederatedClaim;
import io.terrakube.client.model.graphql.GraphQLRequest;
import io.terrakube.client.model.graphql.GraphQLResponse;
import io.terrakube.client.model.graphql.queries.search.module.SearchOrganizationModuleResponse;
import io.terrakube.client.model.graphql.queries.search.organization.SearchOrganizationResponse;
import io.terrakube.client.model.graphql.queries.search.provider.SearchOrganizationProviderResponse;
import io.terrakube.client.model.internal.BinaryCacheStatusResponse;
import io.terrakube.client.model.internal.PresignedUrlResponse;
import io.terrakube.client.model.internal.TokenRefreshResponse;
import io.terrakube.client.model.organization.Organization;
import io.terrakube.client.model.organization.collection.reference.CollectionReference;
import io.terrakube.client.model.organization.collection.reference.CollectionReferenceRequest;
import io.terrakube.client.model.organization.job.Job;
import io.terrakube.client.model.organization.job.JobAttributes;
import io.terrakube.client.model.organization.job.JobRequest;
import io.terrakube.client.model.organization.job.LogsRequest;
import io.terrakube.client.model.organization.job.step.Step;
import io.terrakube.client.model.organization.job.step.StepAttributes;
import io.terrakube.client.model.organization.job.step.StepRequest;
import io.terrakube.client.model.organization.module.Module;
import io.terrakube.client.model.organization.module.ModuleAttributes;
import io.terrakube.client.model.organization.module.ModuleRequest;
import io.terrakube.client.model.organization.module.version.ModuleVersion;
import io.terrakube.client.model.organization.project.Project;
import io.terrakube.client.model.organization.project.tag.ProjectTag;
import io.terrakube.client.model.organization.provider.version.Version;
import io.terrakube.client.model.organization.provider.version.implementation.Implementation;
import io.terrakube.client.model.organization.ssh.Ssh;
import io.terrakube.client.model.organization.team.Team;
import io.terrakube.client.model.organization.template.Template;
import io.terrakube.client.model.organization.vcs.Vcs;
import io.terrakube.client.model.organization.vcs.github_app_token.GitHubAppToken;
import io.terrakube.client.model.organization.workspace.Workspace;
import io.terrakube.client.model.organization.workspace.access.Access;
import io.terrakube.client.model.organization.workspace.history.HistoryRequest;
import io.terrakube.client.model.organization.workspace.variable.Variable;
import io.terrakube.client.model.refresh.RefreshTokenRequest;
import io.terrakube.client.model.response.Response;
import io.terrakube.client.model.response.ResponseWithInclude;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

@WireMockTest
class TerrakubeClientTest {

    private TerrakubeClient client;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmRuntimeInfo) {
        client = Feign.builder()
                .encoder(new JacksonEncoder())
                .decoder(new JacksonDecoder())
                .client(new Http2Client())
                .target(TerrakubeClient.class, wmRuntimeInfo.getHttpBaseUrl());
    }

    // ──────────────────────────────── Organization ────────────────────────────────

    @Test
    void getAllOrganizations_returnsOrganizationList() {
        stubFor(get(urlPathEqualTo("/api/v1/organization"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"org-1\",\"type\":\"organization\","
                        + "\"attributes\":{\"name\":\"acme\",\"description\":\"Acme Corp\"}}]}"
                )));

        Response<List<Organization>> response = client.getAllOrganizations();

        assertNotNull(response);
        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        Organization org = response.getData().get(0);
        assertEquals("org-1", org.getId());
        assertEquals("organization", org.getType());
        assertEquals("acme", org.getAttributes().getName());
        assertEquals("Acme Corp", org.getAttributes().getDescription());
    }

    @Test
    void getOrganizationByName_returnsMatchingOrganization() {
        stubFor(get(urlPathEqualTo("/api/v1/organization"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"org-2\",\"type\":\"organization\","
                        + "\"attributes\":{\"name\":\"hashicorp\"}}]}"
                )));

        Response<List<Organization>> response = client.getOrganizationByName("hashicorp");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("hashicorp", response.getData().get(0).getAttributes().getName());
    }

    @Test
    void getAllOrganizationsWithJobStatus_returnsOrgsAndIncludedJobs() {
        stubFor(get(urlPathEqualTo("/api/v1/organization"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"org-1\",\"type\":\"organization\","
                        + "\"attributes\":{\"name\":\"acme\"}}],"
                        + "\"included\":[{\"id\":\"job-1\",\"type\":\"job\","
                        + "\"attributes\":{\"status\":\"pending\",\"output\":\"\"}}]}"
                )));

        ResponseWithInclude<List<Organization>, Job> response =
                client.getAllOrganizationsWithJobStatus("pending");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        assertEquals("job-1", response.getIncluded().get(0).getId());
        assertEquals("pending", response.getIncluded().get(0).getAttributes().getStatus());
    }

    @Test
    void getOrganizationsByNameAndProvider_returnsMatchingOrganization() {
        stubFor(get(urlPathEqualTo("/api/v1/organization"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"org-3\",\"type\":\"organization\","
                        + "\"attributes\":{\"name\":\"sampleOrg\"}}]}"
                )));

        Response<List<Organization>> response =
                client.getOrganizationsByNameAndProvider("sampleOrg", "aws");

        assertNotNull(response.getData());
        assertEquals("org-3", response.getData().get(0).getId());
    }

    // Projects and collection references

    @Test
    void getProjects_keepsTheLegacyListRequestUnpaged() {
        stubFor(get(urlEqualTo("/api/v1/organization/org-1/project"))
                .willReturn(okJson("{\"data\":[{\"type\":\"project\",\"id\":\"project-1\","
                        + "\"attributes\":{\"name\":\"payments\"}}]}")));

        Project project = client.getProjects("org-1").getData().get(0);
        assertEquals("payments", project.getAttributes().getName());
        assertNull(project.getAttributes().getOwnerTeam());
    }

    @Test
    void getProjectPage_requestsOneOrderedPageInTheOrganization() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/project"))
                .withQueryParam("sort", equalTo("id"))
                .withQueryParam("page[number]", equalTo("2"))
                .withQueryParam("page[size]", equalTo("10"))
                .willReturn(okJson("{\"data\":[{\"type\":\"project\",\"id\":\"project-1\","
                        + "\"attributes\":{\"name\":\"payments\",\"ownerTeam\":\"platform\"}}]}")));

        List<Project> projects = client.getProjectPage("org-1", 2, 10).getData();
        assertEquals(1, projects.size());
        assertEquals("payments", projects.get(0).getAttributes().getName());
        assertEquals("platform", projects.get(0).getAttributes().getOwnerTeam());
    }

    @Test
    void getProjectTags_readsTagIdsAndOptionalValuesWithoutPagination() {
        stubFor(get(urlEqualTo("/api/v1/organization/org-1/project/project-1/projectTag"))
                .willReturn(okJson("{\"data\":[{\"type\":\"project_tag\",\"id\":\"link-1\","
                        + "\"attributes\":{\"tagId\":\"tag-1\",\"value\":\"payments\"}},"
                        + "{\"type\":\"project_tag\",\"id\":\"link-2\","
                        + "\"attributes\":{\"tagId\":\"tag-2\",\"value\":null}}]}")));

        List<ProjectTag> tags = client.getProjectTags("org-1", "project-1").getData();
        assertEquals(2, tags.size());
        assertEquals("link-1", tags.get(0).getId());
        assertEquals("tag-1", tags.get(0).getAttributes().getTagId());
        assertEquals("payments", tags.get(0).getAttributes().getValue());
        assertNull(tags.get(1).getAttributes().getValue());
    }

    @Test
    void organizationDefaults_keepTheApiFieldNameAndManagedInCodeSettings() {
        stubFor(get(urlPathEqualTo("/api/v1/organization"))
                .willReturn(okJson("{\"data\":[{\"type\":\"organization\",\"id\":\"org-1\","
                        + "\"attributes\":{\"default_project_id\":\"project-1\",\"projectLandingTab\":\"workspaces\","
                        + "\"executionMode\":\"remote\",\"managedInCodeMode\":\"readonly\","
                        + "\"managedInCodeRepository\":\"https://example.org/settings\"},"
                        + "\"relationships\":{\"defaultAgent\":{\"data\":{\"type\":\"agent\",\"id\":\"agent-1\"}}}}]}")));

        Organization org = client.getAllOrganizations().getData().get(0);
        assertEquals("project-1", org.getAttributes().getDefaultProjectId());
        assertEquals("workspaces", org.getAttributes().getProjectLandingTab());
        assertEquals("remote", org.getAttributes().getExecutionMode());
        assertEquals("readonly", org.getAttributes().getManagedInCodeMode());
        assertEquals("https://example.org/settings", org.getAttributes().getManagedInCodeRepository());
        assertEquals("agent-1", org.getRelationships().getDefaultAgent().getData().getId());
        var attributes = new ObjectMapper().valueToTree(org).get("attributes");
        assertEquals("project-1", attributes.get("default_project_id").asText());
        assertFalse(attributes.has("defaultProjectId"));
    }

    @Test
    void workspaceProject_readsInheritanceAndPreservesZeroDriftCounts() throws Exception {
        stubFor(get(urlEqualTo("/api/v1/organization/org-1/workspace/ws-1"))
                .willReturn(okJson("{\"data\":{\"type\":\"workspace\",\"id\":\"ws-1\","
                        + "\"attributes\":{\"inheritExecutionMode\":true,\"inheritAgent\":false,"
                        + "\"effectiveExecutionMode\":\"remote\",\"effectiveAgentId\":\"agent-1\","
                        + "\"projectRemoteState\":false,\"driftStatus\":\"drifted\",\"driftDetectionEnabled\":true,"
                        + "\"driftAutoPaused\":false,\"driftJobId\":42,\"driftAdd\":0,\"driftChange\":3,\"driftDestroy\":null},"
                        + "\"relationships\":{\"project\":{\"data\":{\"type\":\"project\",\"id\":\"project-1\"}},"
                        + "\"agent\":{\"data\":{\"type\":\"agent\",\"id\":\"agent-1\"}}}}}")));

        Workspace workspace = client.getWorkspaceById("org-1", "ws-1").getData();
        assertEquals("project-1", workspace.getRelationships().getProject().getData().getId());
        assertEquals("agent-1", workspace.getRelationships().getAgent().getData().getId());
        ObjectMapper mapper = new ObjectMapper();
        var attributes = mapper.readValue(mapper.writeValueAsBytes(workspace), Workspace.class).getAttributes();
        assertEquals(Boolean.TRUE, attributes.getInheritExecutionMode());
        assertEquals(Boolean.FALSE, attributes.getInheritAgent());
        assertEquals("remote", attributes.getEffectiveExecutionMode());
        assertEquals("agent-1", attributes.getEffectiveAgentId());
        assertEquals(Boolean.FALSE, attributes.getProjectRemoteState());
        assertEquals(Boolean.TRUE, attributes.getDriftDetectionEnabled());
        assertEquals(Boolean.FALSE, attributes.getDriftAutoPaused());
        assertEquals("drifted", attributes.getDriftStatus());
        assertEquals(42, attributes.getDriftJobId());
        assertEquals(0, attributes.getDriftAdd());
        assertEquals(3, attributes.getDriftChange());
        assertNull(attributes.getDriftDestroy());
    }

    @Test
    void legacyReads_doNotIntroduceUnsetSettingsOrDriftCounters() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Organization org = mapper.readValue("{\"attributes\":{\"name\":\"acme\"}}", Organization.class);
        assertNull(org.getAttributes().getDefaultProjectId());
        assertFalse(mapper.valueToTree(org).get("attributes").has("default_project_id"));
        assertFalse(mapper.valueToTree(org).get("attributes").has("managedInCodeMode"));

        Workspace workspace = mapper.readValue("{\"attributes\":{\"name\":\"ws\",\"driftStatus\":null},"
                + "\"relationships\":{\"project\":{\"data\":null}}}", Workspace.class);
        assertNull(workspace.getRelationships().getProject().getData());
        assertNull(workspace.getRelationships().getAgent());
        assertNull(workspace.getAttributes().getInheritAgent());
        assertNull(workspace.getAttributes().getDriftAdd());
        var document = mapper.valueToTree(workspace);
        assertFalse(document.get("relationships").has("agent"));
        assertFalse(document.get("attributes").has("inheritAgent"));
        assertFalse(document.get("attributes").has("driftStatus"));
        assertFalse(document.get("attributes").has("driftAdd"));
    }

    @Test
    void projectDefaults_distinguishMissingAndExplicitFalse() {
        String url = "/api/v1/organization/org-1/project/project-1";
        stubFor(get(urlEqualTo(url)).willReturn(okJson(
                "{\"data\":{\"id\":\"project-1\",\"type\":\"project\",\"attributes\":{\"name\":\"prod\"}}}")));

        Project legacy = client.getProjectById("org-1", "project-1").getData();
        assertEquals("prod", legacy.getAttributes().getName());
        assertNull(legacy.getAttributes().getOwnerTeam());
        assertNull(legacy.getAttributes().getInheritAgent());

        stubFor(get(urlEqualTo(url)).willReturn(okJson(
                "{\"data\":{\"id\":\"project-1\",\"type\":\"project\","
                + "\"attributes\":{\"ownerTeam\":\"platform\",\"inheritAgent\":false,\"defaultExecutionMode\":\"remote\","
                + "\"landingTab\":\"workspaces\",\"defaultTerraformVersion\":\"1.12.2\",\"defaultTemplate\":\"plan\"},"
                + "\"relationships\":{\"defaultAgent\":{\"data\":{\"type\":\"agent\",\"id\":\"agent-1\"}}}}}")));

        Project project = client.getProjectById("org-1", "project-1").getData();
        assertEquals("platform", project.getAttributes().getOwnerTeam());
        assertEquals(Boolean.FALSE, project.getAttributes().getInheritAgent());
        assertEquals("remote", project.getAttributes().getDefaultExecutionMode());
        assertEquals("workspaces", project.getAttributes().getLandingTab());
        assertEquals("1.12.2", project.getAttributes().getDefaultTerraformVersion());
        assertEquals("plan", project.getAttributes().getDefaultTemplate());
        assertEquals("agent-1", project.getRelationships().getDefaultAgent().getData().getId());
    }

    @Test
    void projectDefaults_omitUnsetAttributesAndPreserveExplicitAgentChoices() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Project project = mapper.readValue("{\"type\":\"project\",\"id\":\"project-1\","
                + "\"attributes\":{\"ownerTeam\":null,\"inheritAgent\":null},"
                + "\"relationships\":{\"defaultAgent\":{\"data\":null}}}", Project.class);

        assertNull(project.getAttributes().getOwnerTeam());
        assertNull(project.getAttributes().getInheritAgent());
        assertNull(project.getRelationships().getDefaultAgent().getData());
        assertTrue(mapper.valueToTree(project).get("attributes").isEmpty());

        for (Boolean inherit : List.of(true, false)) {
            project.getAttributes().setInheritAgent(inherit);
            Project copy = mapper.readValue(mapper.writeValueAsBytes(project), Project.class);
            assertEquals(inherit, copy.getAttributes().getInheritAgent());
            assertNull(copy.getRelationships().getDefaultAgent().getData());
        }
    }

    @Test
    void collectionReference_acceptsLegacyWorkspaceWithoutScope() {
        stubFor(get(urlEqualTo("/api/v1/organization/org-1/collection/col-1/reference/ref-1"))
                .willReturn(okJson("{\"data\":{\"id\":\"ref-1\",\"type\":\"reference\","
                        + "\"attributes\":{\"description\":\"legacy\"},"
                        + "\"relationships\":{\"workspace\":{\"data\":{\"type\":\"workspace\",\"id\":\"ws-1\"}}}}}")));

        CollectionReference ref = client.getCollectionReferenceById("org-1", "col-1", "ref-1").getData();
        assertNull(ref.getAttributes().getScope());
        assertNull(ref.getRelationships().getProject());
        assertEquals("ws-1", ref.getRelationships().getWorkspace().getData().getId());
    }

    @Test
    void collectionReferences_includesAllThreeTargets() {
        stubFor(get(urlEqualTo("/api/v1/organization/org-1/collection/col-1/reference"))
                .willReturn(okJson("{\"data\":["
                        + "{\"id\":\"ref-1\",\"type\":\"reference\",\"attributes\":{\"scope\":\"WORKSPACE\"},"
                        + "\"relationships\":{\"workspace\":{\"data\":{\"type\":\"workspace\",\"id\":\"ws-1\"}}}},"
                        + "{\"id\":\"ref-2\",\"type\":\"reference\",\"attributes\":{\"scope\":\"PROJECT\"},"
                        + "\"relationships\":{\"project\":{\"data\":{\"type\":\"project\",\"id\":\"project-1\"}}}},"
                        + "{\"id\":\"ref-3\",\"type\":\"reference\",\"attributes\":{\"scope\":\"ORGANIZATION\"},"
                        + "\"relationships\":{\"project\":{\"data\":null},\"workspace\":{\"data\":null}}}]}")));

        List<CollectionReference> references = client.getCollectionReferences("org-1", "col-1").getData();
        assertEquals(3, references.size());
        assertEquals("WORKSPACE", references.get(0).getAttributes().getScope());
        assertEquals("ws-1", references.get(0).getRelationships().getWorkspace().getData().getId());
        assertEquals("PROJECT", references.get(1).getAttributes().getScope());
        assertEquals("project-1", references.get(1).getRelationships().getProject().getData().getId());
        assertEquals("ORGANIZATION", references.get(2).getAttributes().getScope());
        assertNull(references.get(2).getRelationships().getProject().getData());
        assertNull(references.get(2).getRelationships().getWorkspace().getData());
    }

    @Test
    void createCollectionReference_workspaceOmitsScopeOnLegacyServers() {
        assertCreate(CollectionReferenceRequest.workspace("ws-1", "legacy"),
                "{\"data\":{\"type\":\"reference\",\"attributes\":{\"description\":\"legacy\"},"
                + "\"relationships\":{\"workspace\":{\"data\":{\"type\":\"workspace\",\"id\":\"ws-1\"}}}}}");
    }

    @Test
    void createCollectionReference_workspaceWithoutDescriptionSendsNoOptionalFields() {
        assertCreate(CollectionReferenceRequest.workspace("ws-1", null),
                "{\"data\":{\"type\":\"reference\",\"attributes\":{},"
                + "\"relationships\":{\"workspace\":{\"data\":{\"type\":\"workspace\",\"id\":\"ws-1\"}}}}}");
    }

    @Test
    void createCollectionReference_projectSendsOnlyProjectTarget() {
        assertCreate(CollectionReferenceRequest.project("project-1", null),
                "{\"data\":{\"type\":\"reference\",\"attributes\":{\"scope\":\"PROJECT\"},"
                + "\"relationships\":{\"project\":{\"data\":{\"type\":\"project\",\"id\":\"project-1\"}}}}}");
    }

    @Test
    void createCollectionReference_organizationHasNoTarget() {
        assertCreate(CollectionReferenceRequest.organization("shared"),
                "{\"data\":{\"type\":\"reference\",\"attributes\":{\"scope\":\"ORGANIZATION\",\"description\":\"shared\"}}}");
    }

    private void assertCreate(CollectionReferenceRequest request, String body) {
        stubFor(post(urlEqualTo("/api/v1/organization/org-1/collection/col-1/reference"))
                .withHeader("Content-Type", equalTo("application/vnd.api+json"))
                .withRequestBody(equalToJson(body))
                .willReturn(aResponse().withStatus(201).withHeader("Content-Type", "application/vnd.api+json")
                        .withBody("{\"data\":{\"type\":\"reference\",\"id\":\"ref-1\"}}")));

        assertEquals("ref-1", client.createCollectionReference(request, "org-1", "col-1").getData().getId());
    }

    @Test
    void collectionReference_rejectsMissingIds() {
        assertThrows(IllegalArgumentException.class, () -> CollectionReferenceRequest.workspace(null, "legacy"));
        assertThrows(IllegalArgumentException.class, () -> CollectionReferenceRequest.project(" ", "shared"));
        assertThrows(IllegalArgumentException.class, () -> CollectionReferenceRequest.description("", "new"));
        assertThrows(IllegalArgumentException.class, () -> CollectionReferenceRequest.description("ref-1", null));
    }

    @Test
    void updateCollectionReference_clearsDescriptionWithoutResendingScopeOrRelationships() {
        stubFor(patch(urlEqualTo("/api/v1/organization/org-1/collection/col-1/reference/ref-1"))
                .withHeader("Content-Type", equalTo("application/vnd.api+json"))
                .withRequestBody(equalToJson("{\"data\":{\"type\":\"reference\",\"id\":\"ref-1\","
                        + "\"attributes\":{\"description\":\"\"}}}"))
                .willReturn(noContent()));

        client.updateCollectionReference(CollectionReferenceRequest.description("ref-1", ""), "org-1", "col-1", "ref-1");
    }

    @Test
    void deleteCollectionReference_usesNestedPathAndPropagatesForbidden() {
        String path = "/api/v1/organization/org-1/collection/col-1/reference/ref-1";
        stubFor(delete(urlEqualTo(path)).willReturn(aResponse().withStatus(403)));

        assertThrows(feign.FeignException.Forbidden.class,
                () -> client.deleteCollectionReference("org-1", "col-1", "ref-1"));
        verify(1, deleteRequestedFor(urlEqualTo(path)));
    }

    // ──────────────────────────────── Workspace ────────────────────────────────

    @Test
    void getAllWorkspaces_returnsWorkspaceList() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"ws-1\",\"type\":\"workspace\","
                        + "\"attributes\":{\"name\":\"my-workspace\"}}]}"
                )));

        Response<List<Workspace>> response = client.getAllWorkspaces("org-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("ws-1", response.getData().get(0).getId());
        assertEquals("my-workspace", response.getData().get(0).getAttributes().getName());
    }

    @Test
    void getWorkspaceById_returnsSingleWorkspace() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"ws-1\",\"type\":\"workspace\","
                        + "\"attributes\":{\"name\":\"my-workspace\",\"description\":\"Test Workspace\","
                        + "\"folder\":\"/infra\",\"lastJobStatus\":\"Completed\",\"lastJobDate\":\"2026-08-09T10:00:00Z\","
                        + "\"locked\":true,\"deleted\":false,\"allowRemoteApply\":true,\"globalRemoteState\":false,"
                        + "\"sharedIds\":\"id1,id2\",\"defaultTemplate\":\"plan-apply\",\"lockDescription\":\"Locked for maintenance\","
                        + "\"iacType\":\"terraform\",\"moduleSshKey\":\"ssh-key-id\",\"terraformVersion\":\"1.5.7\","
                        + "\"executionMode\":\"remote\",\"createdBy\":\"user1\",\"createdDate\":\"2026-08-01T00:00:00Z\","
                        + "\"updatedBy\":\"user2\",\"updatedDate\":\"2026-08-09T12:00:00Z\"}}}"
                )));

        Response<Workspace> response = client.getWorkspaceById("org-1", "ws-1");

        assertNotNull(response.getData());
        assertEquals("ws-1", response.getData().getId());
        assertEquals("my-workspace", response.getData().getAttributes().getName());
        assertEquals("Test Workspace", response.getData().getAttributes().getDescription());
        assertEquals("/infra", response.getData().getAttributes().getFolder());
        assertEquals("Completed", response.getData().getAttributes().getLastJobStatus());
        assertEquals("2026-08-09T10:00:00Z", response.getData().getAttributes().getLastJobDate());
        assertTrue(response.getData().getAttributes().isLocked());
        assertFalse(response.getData().getAttributes().isDeleted());
        assertTrue(response.getData().getAttributes().isAllowRemoteApply());
        assertFalse(response.getData().getAttributes().isGlobalRemoteState());
        assertEquals("id1,id2", response.getData().getAttributes().getSharedIds());
        assertEquals("plan-apply", response.getData().getAttributes().getDefaultTemplate());
        assertEquals("Locked for maintenance", response.getData().getAttributes().getLockDescription());
        assertEquals("terraform", response.getData().getAttributes().getIacType());
        assertEquals("ssh-key-id", response.getData().getAttributes().getModuleSshKey());
        assertEquals("1.5.7", response.getData().getAttributes().getTerraformVersion());
        assertEquals("remote", response.getData().getAttributes().getExecutionMode());
        assertEquals("user1", response.getData().getAttributes().getCreatedBy());
        assertEquals("2026-08-01T00:00:00Z", response.getData().getAttributes().getCreatedDate());
        assertEquals("user2", response.getData().getAttributes().getUpdatedBy());
        assertEquals("2026-08-09T12:00:00Z", response.getData().getAttributes().getUpdatedDate());
    }

    @Test
    void getWorkspaceByIdWithVariables_includesVariables() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"ws-1\",\"type\":\"workspace\","
                        + "\"attributes\":{\"name\":\"ws\"}},"
                        + "\"included\":[{\"id\":\"var-1\",\"type\":\"variable\","
                        + "\"attributes\":{\"key\":\"TF_VAR_region\",\"value\":\"us-east-1\","
                        + "\"sensitive\":false,\"category\":\"terraform\"}}]}"
                )));

        ResponseWithInclude<Workspace, Variable> response =
                client.getWorkspaceByIdWithVariables("org-1", "ws-1");

        assertNotNull(response.getData());
        assertEquals("ws-1", response.getData().getId());
        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        Variable var = response.getIncluded().get(0);
        assertEquals("var-1", var.getId());
        assertEquals("TF_VAR_region", var.getAttributes().getKey());
        assertEquals("us-east-1", var.getAttributes().getValue());
    }

    // ──────────────────────────────── Variables ────────────────────────────────

    @Test
    void getAllVariables_returnsTerraformVariables() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1/variable"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"var-1\",\"type\":\"variable\","
                        + "\"attributes\":{\"key\":\"region\",\"value\":\"eu-west-1\","
                        + "\"sensitive\":false,\"category\":\"terraform\"}}]}"
                )));

        Response<List<Variable>> response = client.getAllVariables("org-1", "ws-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("region", response.getData().get(0).getAttributes().getKey());
        assertEquals("eu-west-1", response.getData().get(0).getAttributes().getValue());
        assertFalse(response.getData().get(0).getAttributes().isSensitive());
    }

    @Test
    void getAllSecrets_returnsSensitiveVariables() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1/variable"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"sec-1\",\"type\":\"variable\","
                        + "\"attributes\":{\"key\":\"AWS_SECRET_KEY\",\"value\":\"secret\","
                        + "\"sensitive\":true,\"category\":\"terraform\"}}]}"
                )));

        Response<List<Variable>> response = client.getAllSecrets("org-1", "ws-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertTrue(response.getData().get(0).getAttributes().isSensitive());
        assertEquals("AWS_SECRET_KEY", response.getData().get(0).getAttributes().getKey());
    }

    @Test
    void getAllEnvironmentVariables_returnsEnvCategoryVariables() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1/variable"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"env-1\",\"type\":\"variable\","
                        + "\"attributes\":{\"key\":\"TF_LOG\",\"value\":\"DEBUG\","
                        + "\"sensitive\":false,\"category\":\"env\"}}]}"
                )));

        Response<List<Variable>> response = client.getAllEnvironmentVariables("org-1", "ws-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("env", response.getData().get(0).getAttributes().getCategory());
        assertEquals("TF_LOG", response.getData().get(0).getAttributes().getKey());
    }

    // ──────────────────────────────── Job / Step ────────────────────────────────

    @Test
    void getJobById_returnsJobWithIncludedSteps() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"job-1\",\"type\":\"job\","
                        + "\"attributes\":{\"status\":\"running\",\"tcl\":\"step1\",\"overrideSource\":\"override\",\"planChanges\":false}},"
                        + "\"included\":[{\"id\":\"step-1\",\"type\":\"step\","
                        + "\"attributes\":{\"stepNumber\":\"1\",\"status\":\"running\"}}]}"
                )));

        ResponseWithInclude<Job, Step> response = client.getJobById("org-1", "job-1");

        assertNotNull(response.getData());
        assertEquals("job-1", response.getData().getId());
        assertEquals("running", response.getData().getAttributes().getStatus());
        assertEquals("override", response.getData().getAttributes().getOverrideSource());
        assertEquals("step1", response.getData().getAttributes().getTcl());
        assertFalse(response.getData().getAttributes().isPlanChanges());

        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        assertEquals("step-1", response.getIncluded().get(0).getId());
        assertEquals("1", response.getIncluded().get(0).getAttributes().getStepNumber());
    }

    @Test
    void updateJob_sendsCorrectPatchRequest() {
        stubFor(patch(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .willReturn(noContent()));

        Job job = new Job();
        job.setId("job-1");
        job.setType("job");
        JobAttributes attrs = new JobAttributes();
        attrs.setStatus("completed");
        attrs.setApprovalTeam("");
        job.setAttributes(attrs);

        JobRequest jobRequest = new JobRequest();
        jobRequest.setData(job);

        assertDoesNotThrow(() -> client.updateJob(jobRequest, "org-1", "job-1"));

        verify(patchRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    @Test
    void getJobById_readsThePlanArtifactsRecordedByThePlanStep() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"job-1\",\"type\":\"job\","
                        + "\"attributes\":{\"status\":\"pending\","
                        + "\"terraformPlanArtifacts\":\"https://bucket.example/plan-artifacts/o/w/1/s/plan-artifacts.tar.gz\","
                        + "\"terraformPlanArtifactsChecksum\":\"abc123\"}}}"
                )));

        ResponseWithInclude<Job, Step> response = client.getJobById("org-1", "job-1");

        assertEquals("https://bucket.example/plan-artifacts/o/w/1/s/plan-artifacts.tar.gz",
                response.getData().getAttributes().getTerraformPlanArtifacts());
        assertEquals("abc123", response.getData().getAttributes().getTerraformPlanArtifactsChecksum());
    }

    @Test
    void updateJob_sendsThePlanArtifactsWhenSet() {
        stubFor(patch(urlPathEqualTo("/api/v1/organization/org-1/job/job-1")).willReturn(noContent()));

        Job job = new Job();
        job.setId("job-1");
        job.setType("job");
        JobAttributes attrs = new JobAttributes();
        attrs.setStatus("pending");
        attrs.setTerraformPlanArtifacts("s3://location");
        attrs.setTerraformPlanArtifactsChecksum("abc123");
        job.setAttributes(attrs);
        JobRequest jobRequest = new JobRequest();
        jobRequest.setData(job);

        client.updateJob(jobRequest, "org-1", "job-1");

        verify(patchRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .withRequestBody(matchingJsonPath("$.data.attributes.terraformPlanArtifacts", equalTo("s3://location")))
                .withRequestBody(matchingJsonPath("$.data.attributes.terraformPlanArtifactsChecksum", equalTo("abc123"))));
    }

    @Test
    void updateJob_leavesTheAttributesOutWhenTheyAreNotSet() {
        // An API from before the plan-artifacts fields existed rejects an unknown attribute, so a
        // job update that does not use them must not mention them at all.
        stubFor(patch(urlPathEqualTo("/api/v1/organization/org-1/job/job-1")).willReturn(noContent()));

        Job job = new Job();
        job.setId("job-1");
        job.setType("job");
        JobAttributes attrs = new JobAttributes();
        attrs.setStatus("completed");
        job.setAttributes(attrs);
        JobRequest jobRequest = new JobRequest();
        jobRequest.setData(job);

        client.updateJob(jobRequest, "org-1", "job-1");

        verify(patchRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/job/job-1"))
                .withRequestBody(notMatching(".*terraformPlanArtifacts.*")));
    }

    @Test
    void createStep_sendsPostToStepEndpoint() {
        stubFor(post(urlPathEqualTo("/api/v1/organization/org-1/job/job-1/step"))
                .willReturn(created()));

        Step step = new Step();
        step.setType("step");
        StepAttributes attrs = new StepAttributes();
        attrs.setStepNumber("1");
        attrs.setStatus("running");
        attrs.setOutput("");
        step.setAttributes(attrs);

        StepRequest stepRequest = new StepRequest();
        stepRequest.setData(step);

        assertDoesNotThrow(() -> client.createStep(stepRequest, "org-1", "job-1"));

        verify(postRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/job/job-1/step"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    @Test
    void updateStep_sendsPatchToStepEndpoint() {
        stubFor(patch(urlPathEqualTo("/api/v1/organization/org-1/job/job-1/step/step-1"))
                .willReturn(noContent()));

        Step step = new Step();
        step.setId("step-1");
        step.setType("step");
        StepAttributes attrs = new StepAttributes();
        attrs.setStatus("completed");
        attrs.setOutput("Hello World");
        step.setAttributes(attrs);

        StepRequest stepRequest = new StepRequest();
        stepRequest.setData(step);

        assertDoesNotThrow(() -> client.updateStep(stepRequest, "org-1", "job-1", "step-1"));

        verify(patchRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/job/job-1/step/step-1"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    @Test
    void appendLogs_sendsPostToLogsEndpoint() {
        stubFor(post(urlPathEqualTo("/logs"))
                .willReturn(noContent()));

        LogsRequest logsRequest = new LogsRequest();

        assertDoesNotThrow(() -> client.appendLogs(logsRequest));

        verify(postRequestedFor(urlPathEqualTo("/logs"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    @Test
    void setupConsumerGroups_sendsPostToConsumerGroupsEndpoint() {
        stubFor(post(urlPathEqualTo("/logs/job-1/setup-consumer-groups"))
                .willReturn(noContent()));

        assertDoesNotThrow(() -> client.setupConsumerGroups("job-1"));

        verify(postRequestedFor(urlPathEqualTo("/logs/job-1/setup-consumer-groups")));
    }

    // ──────────────────────────────── History ────────────────────────────────

    @Test
    void createHistory_sendsPostToHistoryEndpoint() {
        stubFor(post(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1/history"))
                .willReturn(created()));

        HistoryRequest historyRequest = new HistoryRequest();

        assertDoesNotThrow(() -> client.createHistory(historyRequest, "org-1", "ws-1"));

        verify(postRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/workspace/ws-1/history"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    // ──────────────────────────────── Module ────────────────────────────────

    @Test
    void getModuleById_returnsModule() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/module/mod-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"mod-1\",\"type\":\"module\","
                        + "\"attributes\":{\"name\":\"vpc\",\"provider\":\"aws\",\"downloadQuantity\":42}}}"
                )));

        Response<Module> response = client.getModuleById("org-1", "mod-1");

        assertNotNull(response.getData());
        assertEquals("mod-1", response.getData().getId());
        assertEquals("vpc", response.getData().getAttributes().getName());
        assertEquals("aws", response.getData().getAttributes().getProvider());
        assertEquals(42, response.getData().getAttributes().getDownloadQuantity());
    }

    @Test
    void getModuleByNameAndProvider_returnsFilteredModules() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/module"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"mod-1\",\"type\":\"module\","
                        + "\"attributes\":{\"name\":\"vpc\",\"provider\":\"aws\"}}]}"
                )));

        Response<List<Module>> response = client.getModuleByNameAndProvider("org-1", "vpc", "aws");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("vpc", response.getData().get(0).getAttributes().getName());
    }

    @Test
    void updateModule_incrementsDownloadQuantityViaPatch() {
        stubFor(patch(urlPathEqualTo("/api/v1/organization/org-1/module/mod-1"))
                .willReturn(noContent()));

        Module module = new Module();
        module.setId("mod-1");
        module.setType("module");
        ModuleAttributes attrs = new ModuleAttributes();
        attrs.setDownloadQuantity(43);
        module.setAttributes(attrs);

        ModuleRequest moduleRequest = new ModuleRequest();
        moduleRequest.setData(module);

        assertDoesNotThrow(() -> client.updateModule(moduleRequest, "org-1", "mod-1"));

        verify(patchRequestedFor(urlPathEqualTo("/api/v1/organization/org-1/module/mod-1"))
                .withHeader("Content-Type", containing("application/vnd.api+json")));
    }

    @Test
    void getAllVersionsByOrganizationIdAndModuleId_returnsVersionList() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/module/mod-1/version"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"ver-1\",\"type\":\"version\","
                        + "\"attributes\":{\"version\":\"1.0.0\"}}]}"
                )));

        Response<List<ModuleVersion>> response =
                client.getAllVersionsByOrganizationIdAndModuleId("org-1", "mod-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("1.0.0", response.getData().get(0).getAttributes().getVersion());
    }

    // ──────────────────────────────── Provider / Version ────────────────────────────────

    @Test
    void getAllVersionsByProviderWithImplementation_returnsVersionsAndImplementations() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/provider/prov-1/version"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"ver-1\",\"type\":\"version\","
                        + "\"attributes\":{\"versionNumber\":\"2.0.0\",\"protocols\":\"[5.0]\"}}],"
                        + "\"included\":[{\"id\":\"impl-1\",\"type\":\"implementation\","
                        + "\"attributes\":{\"os\":\"linux\",\"arch\":\"amd64\","
                        + "\"filename\":\"provider_2.0.0_linux_amd64.zip\"}}]}"
                )));

        ResponseWithInclude<List<Version>, Implementation> response =
                client.getAllVersionsByProviderWithImplementation("org-1", "prov-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("2.0.0", response.getData().get(0).getAttributes().getVersionNumber());

        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        assertEquals("linux", response.getIncluded().get(0).getAttributes().getOs());
        assertEquals("amd64", response.getIncluded().get(0).getAttributes().getArch());
    }

    @Test
    void getVersionsByProviderIdAndVersionNumber_returnsMatchingVersion() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/provider/prov-1/version"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"ver-1\",\"type\":\"version\","
                        + "\"attributes\":{\"versionNumber\":\"2.0.0\"}}]}"
                )));

        Response<List<Version>> response =
                client.getVersionsByOrganizationIdAndProviderIdAndVersionNumber(
                        "org-1", "prov-1", "2.0.0");

        assertNotNull(response.getData());
        assertEquals("2.0.0", response.getData().get(0).getAttributes().getVersionNumber());
    }

    @Test
    void getImplementationByOsArchVersion_returnsFilteredImplementation() {
        stubFor(get(urlPathEqualTo(
                "/api/v1/organization/org-1/provider/prov-1/version/ver-1/implementation"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"impl-1\",\"type\":\"implementation\","
                        + "\"attributes\":{\"os\":\"darwin\",\"arch\":\"amd64\","
                        + "\"filename\":\"provider_1.0.0_darwin_amd64.zip\"}}]}"
                )));

        Response<List<Implementation>> response =
                client.getImplementationByOsArchVersion(
                        "org-1", "prov-1", "ver-1", "darwin", "amd64");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("darwin", response.getData().get(0).getAttributes().getOs());
        assertEquals("amd64", response.getData().get(0).getAttributes().getArch());
        assertEquals("provider_1.0.0_darwin_amd64.zip",
                response.getData().get(0).getAttributes().getFilename());
    }

    // ──────────────────────────────── VCS / SSH / Template ────────────────────────────────

    @Test
    void getVcsById_returnsVcs() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/vcs/vcs-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"vcs-1\",\"type\":\"vcs\","
                        + "\"attributes\":{\"name\":\"github\",\"clientId\":\"client-123\"}}}"
                )));

        Response<Vcs> response = client.getVcsById("org-1", "vcs-1");

        assertNotNull(response.getData());
        assertEquals("vcs-1", response.getData().getId());
        assertEquals("github", response.getData().getAttributes().getName());
        assertEquals("client-123", response.getData().getAttributes().getClientId());
    }

    @Test
    void getSshById_returnsSsh() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/ssh/ssh-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"ssh-1\",\"type\":\"ssh\","
                        + "\"attributes\":{\"name\":\"deploy-key\",\"sshType\":\"rsa\"}}}"
                )));

        Response<Ssh> response = client.getSshById("org-1", "ssh-1");

        assertNotNull(response.getData());
        assertEquals("ssh-1", response.getData().getId());
        assertEquals("deploy-key", response.getData().getAttributes().getName());
        assertEquals("rsa", response.getData().getAttributes().getSshType());
    }

    @Test
    void getTemplateById_returnsTemplate() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/template/tmpl-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"tmpl-1\",\"type\":\"template\","
                        + "\"attributes\":{\"name\":\"plan-apply\",\"description\":\"Default plan/apply\"}}}"
                )));

        Response<Template> response = client.getTemplateById("org-1", "tmpl-1");

        assertNotNull(response.getData());
        assertEquals("tmpl-1", response.getData().getId());
        assertEquals("plan-apply", response.getData().getAttributes().getName());
        assertEquals("Default plan/apply", response.getData().getAttributes().getDescription());
    }

    @Test
    void getGitHubAppTokenByVcsIdAndOwner_returnsTokens() {
        stubFor(get(urlPathEqualTo("/api/v1/github_app_token"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"token-1\",\"type\":\"github_app_token\","
                        + "\"attributes\":{\"token\":\"ghp_abc123\",\"owner\":\"myorg\"}}]}"
                )));

        Response<List<GitHubAppToken>> response =
                client.getGitHubAppTokenByVcsIdAndOwner("myorg", "app-42");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("myorg", response.getData().get(0).getAttributes().getOwner());
        assertEquals("ghp_abc123", response.getData().get(0).getAttributes().getToken());
    }

    // ──────────────────────────────── GraphQL ────────────────────────────────

    @Test
    void searchOrganization_returnsOrganizationEdges() {
        stubFor(post(urlPathEqualTo("/graphql/api/v1"))
                .willReturn(okJson(
                        "{\"data\":{\"organization\":{\"edges\":"
                        + "[{\"node\":{\"id\":\"org-1\",\"name\":\"acme\"}}]}}}"
                )));

        GraphQLRequest request = new GraphQLRequest();
        request.setQuery("{ organization { edges { node { id name } } } }");

        GraphQLResponse<SearchOrganizationResponse> response = client.searchOrganization(request);

        assertNotNull(response.getData());
        assertNotNull(response.getData().getOrganization());
        assertEquals(1, response.getData().getOrganization().getEdges().size());
        assertEquals("org-1",
                response.getData().getOrganization().getEdges().get(0).getNode().getId());
        assertEquals("acme",
                response.getData().getOrganization().getEdges().get(0).getNode().getName());
    }

    @Test
    void searchOrganizationModules_returnsModuleEdges() {
        stubFor(post(urlPathEqualTo("/graphql/api/v1"))
                .willReturn(okJson(
                        "{\"data\":{\"organization\":{\"edges\":[{\"node\":"
                        + "{\"id\":\"org-1\",\"name\":\"acme\",\"module\":{\"edges\":"
                        + "[{\"node\":{\"id\":\"mod-1\",\"name\":\"vpc\",\"provider\":\"aws\","
                        + "\"version\":{\"edges\":[]}}}]}}}]}}}"
                )));

        GraphQLRequest request = new GraphQLRequest();
        request.setQuery("{ organization { edges { node { id name module { edges { node { id } } } } } } }");

        GraphQLResponse<SearchOrganizationModuleResponse> response =
                client.searchOrganizationModules(request);

        assertNotNull(response.getData());
        assertEquals(1, response.getData().getOrganization().getEdges().size());
        assertEquals("mod-1",
                response.getData().getOrganization().getEdges().get(0)
                        .getNode().getModule().getEdges().get(0).getNode().getId());
    }

    @Test
    void searchOrganizationProviders_returnsProviderEdges() {
        stubFor(post(urlPathEqualTo("/graphql/api/v1"))
                .willReturn(okJson(
                        "{\"data\":{\"organization\":{\"edges\":[{\"node\":"
                        + "{\"id\":\"org-1\",\"name\":\"acme\",\"provider\":{\"edges\":"
                        + "[{\"node\":{\"id\":\"prov-1\",\"name\":\"random\","
                        + "\"version\":{\"edges\":[]}}}]}}}]}}}"
                )));

        GraphQLRequest request = new GraphQLRequest();
        request.setQuery("{ organization { edges { node { id name provider { edges { node { id } } } } } } }");

        GraphQLResponse<SearchOrganizationProviderResponse> response =
                client.searchOrganizationProviders(request);

        assertNotNull(response.getData());
        assertEquals("prov-1",
                response.getData().getOrganization().getEdges().get(0)
                        .getNode().getProvider().getEdges().get(0).getNode().getId());
    }

    // ──────────────────────────────── Token Refresh ────────────────────────────────

    @Test
    void refreshToken_sendsPostToRefreshEndpointWithVcsId() {
        stubFor(post(urlPathEqualTo("/refresh-token/v1/vcs/vcs-1"))
                .willReturn(noContent()));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setGitPath("https://github.com/myorg/myrepo.git");

        assertDoesNotThrow(() -> client.refreshToken("vcs-1", request));

        verify(postRequestedFor(urlPathEqualTo("/refresh-token/v1/vcs/vcs-1"))
                .withHeader("Content-Type", containing("application/json")));
    }

    @Test
    void refreshToken_includesGitPathInRequestBody() {
        stubFor(post(urlPathEqualTo("/refresh-token/v1/vcs/vcs-2"))
                .willReturn(noContent()));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setGitPath("https://github.com/alfespa17/terraform-azurerm-random.git");

        client.refreshToken("vcs-2", request);

        verify(postRequestedFor(urlPathEqualTo("/refresh-token/v1/vcs/vcs-2"))
                .withRequestBody(containing("terraform-azurerm-random")));
    }

    @Test
    void refreshToken_usesVcsIdAsPathParameter() {
        stubFor(post(urlPathEqualTo("/refresh-token/v1/vcs/7163c5b1-0cd7-4820-9359-786aa427588d"))
                .willReturn(noContent()));

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setGitPath("https://github.com/alfespa17/terraform-azurerm-random.git");

        assertDoesNotThrow(() ->
                client.refreshToken("7163c5b1-0cd7-4820-9359-786aa427588d", request));

        verify(postRequestedFor(
                urlPathEqualTo("/refresh-token/v1/vcs/7163c5b1-0cd7-4820-9359-786aa427588d")));
    }

    // ──────────────────────────────── Federated / FederatedClaim ────────────────────────────────

    @Test
    void getAllFederated_returnsFederatedList() {
        stubFor(get(urlPathEqualTo("/api/v1/federated"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"fed-1\",\"type\":\"federated\","
                        + "\"attributes\":{\"name\":\"github-oidc\",\"issuerUrl\":\"https://token.actions.githubusercontent.com\",\"audience\":\"terrakube\"}}]}"
                )));

        Response<List<Federated>> response = client.getAllFederated();

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        Federated fed = response.getData().get(0);
        assertEquals("fed-1", fed.getId());
        assertEquals("federated", fed.getType());
        assertEquals("github-oidc", fed.getAttributes().getName());
        assertEquals("https://token.actions.githubusercontent.com", fed.getAttributes().getIssuerUrl());
        assertEquals("terrakube", fed.getAttributes().getAudience());
    }

    @Test
    void getFederatedById_returnsSingleFederated() {
        stubFor(get(urlPathEqualTo("/api/v1/federated/fed-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"fed-1\",\"type\":\"federated\","
                        + "\"attributes\":{\"name\":\"github-oidc\",\"issuerUrl\":\"https://token.actions.githubusercontent.com\",\"audience\":\"terrakube\"}}}"
                )));

        Response<Federated> response = client.getFederatedById("fed-1");

        assertNotNull(response.getData());
        assertEquals("fed-1", response.getData().getId());
        assertEquals("github-oidc", response.getData().getAttributes().getName());
    }

    @Test
    void getFederatedByIdWithClaims_includesClaims() {
        stubFor(get(urlPathEqualTo("/api/v1/federated/fed-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"fed-1\",\"type\":\"federated\","
                        + "\"attributes\":{\"name\":\"github-oidc\"}},"
                        + "\"included\":[{\"id\":\"claim-1\",\"type\":\"federated_claim\","
                        + "\"attributes\":{\"claimKey\":\"sub\",\"claimValue\":\"repo:octocat/hello-world:ref:refs/heads/main\"}}]}"
                )));

        ResponseWithInclude<Federated, FederatedClaim> response =
                client.getFederatedByIdWithClaims("fed-1");

        assertNotNull(response.getData());
        assertEquals("fed-1", response.getData().getId());
        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        FederatedClaim claim = response.getIncluded().get(0);
        assertEquals("claim-1", claim.getId());
        assertEquals("sub", claim.getAttributes().getClaimKey());
        assertEquals("repo:octocat/hello-world:ref:refs/heads/main", claim.getAttributes().getClaimValue());
    }

    @Test
    void getFederatedByIssuerUrlAndAudience_returnsMatchingFederated() {
        stubFor(get(urlPathEqualTo("/api/v1/federated"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"fed-1\",\"type\":\"federated\","
                        + "\"attributes\":{\"name\":\"github-oidc\",\"issuerUrl\":\"https://token.actions.githubusercontent.com\",\"audience\":\"terrakube\"}}]}"
                )));

        Response<List<Federated>> response = client.getFederatedByIssuerUrlAndAudience(
                "https://token.actions.githubusercontent.com", "terrakube");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("fed-1", response.getData().get(0).getId());
    }

    @Test
    void getFederatedByIssuerUrlAndAudienceWithClaims_returnsMatchingFederatedWithIncludedClaims() {
        stubFor(get(urlPathEqualTo("/api/v1/federated"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"fed-1\",\"type\":\"federated\","
                        + "\"attributes\":{\"name\":\"github-oidc\"}}],"
                        + "\"included\":[{\"id\":\"claim-1\",\"type\":\"federated_claim\","
                        + "\"attributes\":{\"claimKey\":\"iss\",\"claimValue\":\"https://token.actions.githubusercontent.com\"}}]}"
                )));

        ResponseWithInclude<List<Federated>, FederatedClaim> response =
                client.getFederatedByIssuerUrlAndAudienceWithClaims(
                        "https://token.actions.githubusercontent.com", "terrakube");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        assertEquals("claim-1", response.getIncluded().get(0).getId());
    }

    @Test
    void getClaimsByFederatedId_returnsClaimsList() {
        stubFor(get(urlPathEqualTo("/api/v1/federated/fed-1/claims"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"claim-1\",\"type\":\"federated_claim\","
                        + "\"attributes\":{\"claimKey\":\"aud\",\"claimValue\":\"api://terrakube\"}}]}"
                )));

        Response<List<FederatedClaim>> response = client.getClaimsByFederatedId("fed-1");

        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("claim-1", response.getData().get(0).getId());
        assertEquals("aud", response.getData().get(0).getAttributes().getClaimKey());
        assertEquals("api://terrakube", response.getData().get(0).getAttributes().getClaimValue());
    }

    @Test
    void getClaimById_returnsSingleClaim() {
        stubFor(get(urlPathEqualTo("/api/v1/federated/fed-1/claims/claim-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"claim-1\",\"type\":\"federated_claim\","
                        + "\"attributes\":{\"claimKey\":\"repository\",\"claimValue\":\"octocat/hello-world\"}}}"
                )));

        Response<FederatedClaim> response = client.getClaimById("fed-1", "claim-1");

        assertNotNull(response.getData());
        assertEquals("claim-1", response.getData().getId());
        assertEquals("repository", response.getData().getAttributes().getClaimKey());
        assertEquals("octocat/hello-world", response.getData().getAttributes().getClaimValue());
    }

    // ──────────────────────────────── Team / Workspace Access / Step ────────────────────────────────

    @Test
    void getAllTeams_returnsTeamList() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/team"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"team-1\",\"type\":\"team\","
                        + "\"attributes\":{\"name\":\"TERRAKUBE_ADMIN\",\"role\":\"admin\","
                        + "\"manageState\":true,\"manageCollection\":true,\"manageJob\":true,"
                        + "\"manageWorkspace\":true,\"manageModule\":true,\"manageProvider\":true,"
                        + "\"manageVcs\":true,\"manageTemplate\":true,\"managePolicies\":true,"
                        + "\"planJob\":true,\"approveJob\":true,\"destroyJob\":true}}]}"
                )));

        Response<List<Team>> response = client.getAllTeams("org-1");

        assertNotNull(response);
        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        Team team = response.getData().get(0);
        assertEquals("team-1", team.getId());
        assertEquals("team", team.getType());
        assertEquals("TERRAKUBE_ADMIN", team.getAttributes().getName());
        assertEquals("admin", team.getAttributes().getRole());
        assertTrue(team.getAttributes().isManageModule());
        assertTrue(team.getAttributes().isManageWorkspace());
        assertTrue(team.getAttributes().isDestroyJob());
    }

    @Test
    void getWorkspacesWithAccess_returnsWorkspacesAndIncludedAccess() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/workspace"))
                .withQueryParam("include", equalTo("access"))
                .willReturn(okJson(
                        "{\"data\":[{\"id\":\"ws-1\",\"type\":\"workspace\","
                        + "\"attributes\":{\"name\":\"prod\"},"
                        + "\"relationships\":{\"access\":{\"data\":[{\"id\":\"acc-1\",\"type\":\"access\"}]}}}],"
                        + "\"included\":[{\"id\":\"acc-1\",\"type\":\"access\","
                        + "\"attributes\":{\"name\":\"github-pipeline-team\",\"role\":\"plan\","
                        + "\"manageState\":false,\"manageJob\":true,\"manageWorkspace\":false,"
                        + "\"planJob\":true,\"approveJob\":false,\"destroyJob\":false}}]}"
                )));

        ResponseWithInclude<List<Workspace>, Access> response = client.getWorkspacesWithAccess("org-1");

        assertNotNull(response);
        assertNotNull(response.getData());
        assertEquals(1, response.getData().size());
        assertEquals("ws-1", response.getData().get(0).getId());
        assertNotNull(response.getData().get(0).getRelationships().getAccess());
        assertEquals(1, response.getData().get(0).getRelationships().getAccess().getData().size());

        assertNotNull(response.getIncluded());
        assertEquals(1, response.getIncluded().size());
        Access access = response.getIncluded().get(0);
        assertEquals("acc-1", access.getId());
        assertEquals("access", access.getType());
        assertEquals("github-pipeline-team", access.getAttributes().getName());
        assertEquals("plan", access.getAttributes().getRole());
        assertTrue(access.getAttributes().isManageJob());
        assertTrue(access.getAttributes().isPlanJob());
        assertFalse(access.getAttributes().isDestroyJob());
    }

    @Test
    void getStepById_returnsSingleStep() {
        stubFor(get(urlPathEqualTo("/api/v1/organization/org-1/job/job-1/step/step-uuid-1"))
                .willReturn(okJson(
                        "{\"data\":{\"id\":\"step-uuid-1\",\"type\":\"step\","
                        + "\"attributes\":{\"stepNumber\":\"1\",\"name\":\"Plan\",\"status\":\"running\",\"output\":\"\"}}}"
                )));

        Response<Step> response = client.getStepById("org-1", "job-1", "step-uuid-1");

        assertNotNull(response);
        assertNotNull(response.getData());
        assertEquals("step-uuid-1", response.getData().getId());
        assertEquals("step", response.getData().getType());
        assertEquals("1", response.getData().getAttributes().getStepNumber());
        assertEquals("Plan", response.getData().getAttributes().getName());
        assertEquals("running", response.getData().getAttributes().getStatus());
    }

    // ──────────────────────────────── Internal API Endpoints ────────────────────────────────

    @Test
    void refreshExecutorToken_returnsTokenAndExpiry() {
        stubFor(post(urlPathEqualTo("/api/v1/internal/tokens/refresh"))
                .willReturn(okJson("{\"token\":\"refreshed-jwt\",\"expiresAtEpochSeconds\":1800000000}")));

        TokenRefreshResponse response = client.refreshExecutorToken();

        assertNotNull(response);
        assertEquals("refreshed-jwt", response.getToken());
        assertEquals(1800000000L, response.getExpiresAtEpochSeconds());
        verify(postRequestedFor(urlPathEqualTo("/api/v1/internal/tokens/refresh")));
    }

    @Test
    void requestArtifactUploadUrl_returnsPresignedUrlResponse() {
        stubFor(post(urlPathEqualTo("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/upload-url"))
                .willReturn(okJson(
                        "{\"url\":\"https://storage.example.com/upload?sig=abc\","
                        + "\"method\":\"PUT\","
                        + "\"headers\":{\"x-ms-blob-type\":\"BlockBlob\"},"
                        + "\"expiresAtEpochSeconds\":1800000300,"
                        + "\"fallbackApiPath\":\"/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/content\","
                        + "\"sha256\":\"deadbeef\"}"
                )));

        PresignedUrlResponse response = client.requestArtifactUploadUrl("org-1", "ws-1", "42");

        assertNotNull(response);
        assertEquals("https://storage.example.com/upload?sig=abc", response.getUrl());
        assertEquals("PUT", response.getMethod());
        assertNotNull(response.getHeaders());
        assertEquals("BlockBlob", response.getHeaders().get("x-ms-blob-type"));
        assertEquals(1800000300L, response.getExpiresAtEpochSeconds());
        assertEquals("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/content",
                response.getFallbackApiPath());
        assertEquals("deadbeef", response.getSha256());
    }

    @Test
    void requestArtifactDownloadUrl_returnsPresignedUrlResponse() {
        stubFor(get(urlPathEqualTo("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/download-url"))
                .willReturn(okJson(
                        "{\"url\":\"https://storage.example.com/download?sig=xyz\","
                        + "\"method\":\"GET\","
                        + "\"headers\":{},"
                        + "\"expiresAtEpochSeconds\":1800000600,"
                        + "\"fallbackApiPath\":\"/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/content\"}"
                )));

        PresignedUrlResponse response = client.requestArtifactDownloadUrl("org-1", "ws-1", "42");

        assertNotNull(response);
        assertEquals("https://storage.example.com/download?sig=xyz", response.getUrl());
        assertEquals("GET", response.getMethod());
        assertNotNull(response.getHeaders());
        assertTrue(response.getHeaders().isEmpty());
        assertEquals(1800000600L, response.getExpiresAtEpochSeconds());
        assertEquals("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts/content",
                response.getFallbackApiPath());
    }

    @Test
    void deleteJobArtifacts_issuesDeleteRequest() {
        stubFor(delete(urlPathEqualTo("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts"))
                .willReturn(noContent()));

        client.deleteJobArtifacts("org-1", "ws-1", "42");

        verify(deleteRequestedFor(urlPathEqualTo("/api/v1/internal/storage/organization/org-1/workspace/ws-1/job/42/artifacts")));
    }

    @Test
    void ensureBinary_returnsReadyDownloadingAndFailedStatuses() {
        stubFor(get(urlPathEqualTo("/api/v1/internal/binaries/terraform/1.10.0/linux/amd64"))
                .willReturn(okJson(
                        "{\"status\":\"READY\","
                        + "\"downloadUrl\":\"https://storage.example.com/terraform.zip?sig=1\","
                        + "\"sha256\":\"abc123\","
                        + "\"fallbackApiPath\":\"/api/v1/internal/binaries/terraform/1.10.0/linux/amd64/content\"}"
                )));

        BinaryCacheStatusResponse ready = client.ensureBinary("terraform", "1.10.0", "linux", "amd64");
        assertNotNull(ready);
        assertEquals("READY", ready.getStatus());
        assertEquals("https://storage.example.com/terraform.zip?sig=1", ready.getDownloadUrl());
        assertEquals("abc123", ready.getSha256());
        assertEquals("/api/v1/internal/binaries/terraform/1.10.0/linux/amd64/content", ready.getFallbackApiPath());

        stubFor(get(urlPathEqualTo("/api/v1/internal/binaries/tofu/1.8.0/linux/arm64"))
                .willReturn(aResponse()
                        .withStatus(202)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"DOWNLOADING\",\"retryAfterSeconds\":5}")));

        BinaryCacheStatusResponse downloading = client.ensureBinary("tofu", "1.8.0", "linux", "arm64");
        assertNotNull(downloading);
        assertEquals("DOWNLOADING", downloading.getStatus());
        assertEquals(Integer.valueOf(5), downloading.getRetryAfterSeconds());

        stubFor(get(urlPathEqualTo("/api/v1/internal/binaries/opa/0.99.9/linux/amd64"))
                .willReturn(okJson("{\"status\":\"FAILED\",\"error\":\"upstream 404\"}")));

        BinaryCacheStatusResponse failed = client.ensureBinary("opa", "0.99.9", "linux", "amd64");
        assertNotNull(failed);
        assertEquals("FAILED", failed.getStatus());
        assertEquals("upstream 404", failed.getError());
    }
}
