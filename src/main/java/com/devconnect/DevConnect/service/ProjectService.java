package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;

import java.util.List;

public interface ProjectService {

    /**
     * Retrieves all projects.
     */
    List<ProjectResponse> getAllProjects();

    /**
     * Retrieves a project by ID.
     */
    ProjectResponse getProjectById(Long projectId);

    /**
     * Searches projects by skill or tech stack name (case-insensitive).
     */
    List<ProjectResponse> getProjectsBySkill(String skill);

    /**
     * Retrieves all projects owned by or joined by the specified developer.
     */
    List<ProjectResponse> getProjectsByDeveloperId(Long developerId);

    /**
     * Creates a new project.
     */
    ProjectResponse createProject(CreateProjectRequest request);

    /**
     * Replaces an existing project completely (PUT).
     */
    ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request);

    /**
     * Partially updates an existing project (PATCH).
     */
    ProjectResponse updateProject(Long projectId, PatchProjectRequest request);
}
