package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMemberRole;

import java.time.LocalDateTime;

/**
 * Bounded summary DTO representing a ProjectMember association without recursive entity graphs.
 */
public class ProjectMemberResponse {

    private Long developerId;
    private String developerName;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberResponse() {}

    public ProjectMemberResponse(Long developerId, String developerName, ProjectMemberRole role, LocalDateTime joinedAt) {
        this.developerId = developerId;
        this.developerName = developerName;
        this.role = role;
        this.joinedAt = joinedAt;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getDeveloperName() {
        return developerName;
    }

    public void setDeveloperName(String developerName) {
        this.developerName = developerName;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
