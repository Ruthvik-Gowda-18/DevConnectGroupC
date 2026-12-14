package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Maps between Developer JPA entities and Developer API DTOs.
 */
@Component
public class DeveloperMapper {

    public Developer toEntity(CreateDeveloperRequest request, List<Skill> resolvedSkills) {
        Developer developer = new Developer();
        developer.setName(request.getName().trim());
        developer.setEmail(request.getEmail().trim());
        developer.setPhoneNumber(request.getPhoneNumber().trim());
        developer.setBio(request.getBio().trim());
        developer.setCity(trimOrNull(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(trimOrNull(request.getGithubUrl()));
        developer.setLinkedInURL(trimOrNull(request.getLinkedInUrl()));
        developer.setSkills(resolvedSkills);
        return developer;
    }

    public void applyFullUpdate(Developer existing, UpdateDeveloperRequest request, List<Skill> resolvedSkills) {
        existing.setName(request.getName().trim());
        existing.setEmail(request.getEmail().trim());
        existing.setPhoneNumber(request.getPhoneNumber().trim());
        existing.setBio(request.getBio().trim());
        existing.setCity(trimOrNull(request.getCity()));
        existing.setYearsOfExperience(request.getYearsOfExperience());
        existing.setGithubInURL(trimOrNull(request.getGithubUrl()));
        existing.setLinkedInURL(trimOrNull(request.getLinkedInUrl()));
        existing.setSkills(resolvedSkills);
    }

    public void applyPartialUpdate(Developer existing, PatchDeveloperRequest request, List<Skill> resolvedSkills) {
        if (request.getName() != null) {
            existing.setName(request.getName().trim());
        }
        if (request.getEmail() != null) {
            existing.setEmail(request.getEmail().trim());
        }
        if (request.getPhoneNumber() != null) {
            existing.setPhoneNumber(request.getPhoneNumber().trim());
        }
        if (request.getBio() != null) {
            existing.setBio(request.getBio().trim());
        }
        if (request.getCity() != null) {
            existing.setCity(trimOrNull(request.getCity()));
        }
        if (request.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGithubUrl() != null) {
            existing.setGithubInURL(trimOrNull(request.getGithubUrl()));
        }
        if (request.getLinkedInUrl() != null) {
            existing.setLinkedInURL(trimOrNull(request.getLinkedInUrl()));
        }
        if (resolvedSkills != null) {
            existing.setSkills(resolvedSkills);
        }
    }

    public DeveloperResponse toResponse(Developer developer) {
        DeveloperResponse response = new DeveloperResponse();
        response.setId(developer.getId());
        response.setName(developer.getName());
        response.setEmail(developer.getEmail());
        response.setPhoneNumber(developer.getPhoneNumber());
        response.setBio(developer.getBio());
        response.setCity(developer.getCity());
        response.setYearsOfExperience(developer.getYearsOfExperience());
        response.setGithubUrl(developer.getGithubInURL());
        response.setLinkedInUrl(developer.getLinkedInURL());
        response.setCreatedAt(developer.getCreatedAt());
        response.setUpdatedAt(developer.getUpdatedAt());

        List<String> skillNames = new ArrayList<>();
        if (developer.getSkills() != null) {
            for (Skill skill : developer.getSkills()) {
                if (skill != null && skill.getName() != null) {
                    skillNames.add(skill.getName());
                }
            }
        }
        response.setSkills(skillNames);

        List<ProjectSummaryResponse> ownedProjects = new ArrayList<>();
        if (developer.getOwnedProjects() != null) {
            for (Project project : developer.getOwnedProjects()) {
                ownedProjects.add(new ProjectSummaryResponse(
                        project.getProjectId(),
                        project.getProjectTitle(),
                        project.getGitHubUrl()
                ));
            }
        }
        response.setOwnedProjects(ownedProjects);
        return response;
    }

    public List<DeveloperResponse> toResponseList(List<Developer> developers) {
        List<DeveloperResponse> responses = new ArrayList<>(developers.size());
        for (Developer developer : developers) {
            responses.add(toResponse(developer));
        }
        return responses;
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
