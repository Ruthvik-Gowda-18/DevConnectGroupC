package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps between Project JPA entities and Project API DTOs.
 */
@Component
public class ProjectMapper {

    public ProjectResponse toResponse(Project project) {
        ProjectResponse response = new ProjectResponse();
        response.setProjectId(project.getProjectId());
        response.setProjectTitle(project.getProjectTitle());
        response.setProjectDescription(project.getProjectDescription());
        response.setGithubUrl(project.getGitHubUrl());
        response.setProjectCreatedAt(project.getProjectCreatedAt());

        response.setSkills(project.getSkills() != null ? new ArrayList<>(project.getSkills()) : new ArrayList<>());

        List<String> techStackNames = new ArrayList<>();
        if (project.getTechStack() != null) {
            for (Skill skill : project.getTechStack()) {
                if (skill != null && skill.getName() != null) {
                    techStackNames.add(skill.getName());
                }
            }
        }
        response.setTechStack(techStackNames);

        Developer owner = project.getProjectOwner();
        if (owner != null) {
            response.setOwner(new DeveloperSummaryResponse(
                    owner.getId(),
                    owner.getName(),
                    owner.getEmail()
            ));
        }

        List<Long> memberIds = new ArrayList<>();
        List<ProjectMemberResponse> memberResponses = new ArrayList<>();
        if (project.getMembers() != null) {
            for (ProjectMember member : project.getMembers()) {
                if (member != null && member.getDeveloper() != null) {
                    memberIds.add(member.getDeveloper().getId());
                    memberResponses.add(new ProjectMemberResponse(
                            member.getDeveloper().getId(),
                            member.getDeveloper().getName(),
                            member.getRole(),
                            member.getJoinedAt()
                    ));
                }
            }
        }
        response.setMemberIds(memberIds);
        response.setMembers(memberResponses);

        return response;
    }

    public List<ProjectResponse> toResponseList(List<Project> projects) {
        List<ProjectResponse> responses = new ArrayList<>(projects.size());
        for (Project project : projects) {
            responses.add(toResponse(project));
        }
        return responses;
    }
}
