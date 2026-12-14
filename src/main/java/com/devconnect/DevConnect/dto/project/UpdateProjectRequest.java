package com.devconnect.DevConnect.dto.project;

import java.util.List;

/**
 * Request DTO for full replacement (PUT) of an existing Project.
 * Required fields (projectTitle, projectDescription, ownerId) must be provided.
 * Server-controlled fields (projectId, projectCreatedAt) are preserved.
 */
public class UpdateProjectRequest {

    private String projectTitle;
    private String projectDescription;
    private List<String> skills;
    private List<String> techStack;
    private Long ownerId;
    private List<Long> memberIds;
    private String githubUrl;

    public UpdateProjectRequest() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getProjectDescription() {
        return projectDescription;
    }

    public void setProjectDescription(String projectDescription) {
        this.projectDescription = projectDescription;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<String> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<String> techStack) {
        this.techStack = techStack;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<Long> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<Long> memberIds) {
        this.memberIds = memberIds;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }
}
