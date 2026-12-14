package com.devconnect.DevConnect.dto.developer;

/**
 * Bounded summary DTO representing a Project owned by a Developer without nested Developer graphs.
 */
public class ProjectSummaryResponse {

    private Long projectId;
    private String projectTitle;
    private String githubUrl;

    public ProjectSummaryResponse() {}

    public ProjectSummaryResponse(Long projectId, String projectTitle, String githubUrl) {
        this.projectId = projectId;
        this.projectTitle = projectTitle;
        this.githubUrl = githubUrl;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }
}
