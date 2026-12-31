package io.terrakube.client.model.organization.workspace;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WorkspaceAttributes {
    private String branch;
    private String source;
    private String name;
    private String description;
    private String folder;
    private String lastJobStatus;
    private String lastJobDate;
    private boolean locked;
    private boolean deleted;
    private boolean allowRemoteApply;
    private boolean globalRemoteState;
    private String sharedIds;
    private String defaultTemplate;
    private String lockDescription;
    private String iacType;
    private String moduleSshKey;
    private String terraformVersion;
    private String executionMode;
    private String createdBy;
    private String createdDate;
    private String updatedBy;
    private String updatedDate;

    // An omitted setting is different from an explicit false on a workspace.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean inheritExecutionMode;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean inheritAgent;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean projectRemoteState;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String effectiveExecutionMode;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String effectiveAgentId;

    // Preserve a reported zero when a drift count is available.
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean driftDetectionEnabled;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean driftAutoRemediate;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean driftAutoPaused;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftStatus;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftFirstSeen;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftLastChecked;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftScheduleMode;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftCron;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String driftTimezone;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer driftJobId;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer driftConsecutiveFailures;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer driftAdd;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer driftChange;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer driftDestroy;
}
