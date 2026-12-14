package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequest;
import com.devconnect.DevConnect.dto.project.PatchProjectRequest;
import com.devconnect.DevConnect.dto.project.ProjectResponse;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequest;
import com.devconnect.DevConnect.mapper.ProjectMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMapper projectMapper;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            ProjectMapper projectMapper,
            SkillResolver skillResolver
    ) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMapper = projectMapper;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        return projectMapper.toResponseList(projectRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {
        Project project = findProjectOrThrow(projectId);
        return projectMapper.toResponse(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsBySkill(String skill) {
        if (skill == null || skill.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter must not be blank");
        }
        return projectMapper.toResponseList(projectRepository.findBySkillIgnoreCase(skill.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer not found with id: " + developerId);
        }
        return projectMapper.toResponseList(projectRepository.findProjectsByDeveloperId(developerId));
    }

    @Override
    @Transactional
    public ProjectResponse createProject(CreateProjectRequest request) {
        validateRequiredFields(request.getProjectTitle(), request.getProjectDescription(), request.getOwnerId());

        String title = request.getProjectTitle().trim();
        Developer owner = findDeveloperOrThrow(request.getOwnerId(), "Owner developer not found with id: ");

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerId(title, owner.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A project with this title already exists for owner id: " + owner.getId()
            );
        }

        Project project = new Project();
        project.setProjectTitle(title);
        project.setProjectDescription(request.getProjectDescription().trim());
        project.setGitHubUrl(trimOrNull(request.getGithubUrl()));
        project.setProjectOwner(owner);
        project.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        project.setTechStack(skillResolver.resolveSkills(request.getTechStack()));

        List<Developer> memberDevelopers = resolveMembers(request.getMemberIds());
        reconcileMembers(project, memberDevelopers, owner);

        Project saved = projectRepository.save(project);
        return projectMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse replaceProject(Long projectId, UpdateProjectRequest request) {
        Project existing = findProjectOrThrow(projectId);
        validateRequiredFields(request.getProjectTitle(), request.getProjectDescription(), request.getOwnerId());

        String title = request.getProjectTitle().trim();
        Developer owner = findDeveloperOrThrow(request.getOwnerId(), "Owner developer not found with id: ");

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(title, owner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this title already exists for owner id: " + owner.getId()
            );
        }

        existing.setProjectTitle(title);
        existing.setProjectDescription(request.getProjectDescription().trim());
        existing.setGitHubUrl(trimOrNull(request.getGithubUrl()));
        existing.setProjectOwner(owner);
        existing.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        existing.setTechStack(skillResolver.resolveSkills(request.getTechStack()));

        List<Developer> memberDevelopers = resolveMembers(request.getMemberIds());
        reconcileMembers(existing, memberDevelopers, owner);

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ProjectResponse updateProject(Long projectId, PatchProjectRequest request) {
        Project existing = findProjectOrThrow(projectId);

        String targetTitle = existing.getProjectTitle();
        if (request.getProjectTitle() != null) {
            if (request.getProjectTitle().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project title must not be blank");
            }
            targetTitle = request.getProjectTitle().trim();
        }

        if (request.getProjectDescription() != null) {
            if (request.getProjectDescription().trim().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Project description must not be blank");
            }
            existing.setProjectDescription(request.getProjectDescription().trim());
        }

        Developer targetOwner = existing.getProjectOwner();
        if (request.getOwnerId() != null) {
            targetOwner = findDeveloperOrThrow(request.getOwnerId(), "Owner developer not found with id: ");
        }

        if (projectRepository.existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(
                targetTitle, targetOwner.getId(), projectId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another project with this title already exists for owner id: " + targetOwner.getId()
            );
        }

        existing.setProjectTitle(targetTitle);
        existing.setProjectOwner(targetOwner);

        if (request.getGithubUrl() != null) {
            existing.setGitHubUrl(trimOrNull(request.getGithubUrl()));
        }
        if (request.getSkills() != null) {
            existing.setSkills(skillResolver.normalizeSkillNames(request.getSkills()));
        }
        if (request.getTechStack() != null) {
            List<Skill> resolvedTechStack = skillResolver.resolveSkills(request.getTechStack());
            existing.setTechStack(resolvedTechStack);
        }
        if (request.getMemberIds() != null) {
            List<Developer> memberDevelopers = resolveMembers(request.getMemberIds());
            reconcileMembers(existing, memberDevelopers, targetOwner);
        }

        Project saved = projectRepository.save(existing);
        return projectMapper.toResponse(saved);
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found with id: " + projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId, String messagePrefix) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, messagePrefix + developerId));
    }

    private List<Developer> resolveMembers(List<Long> memberIds) {
        if (memberIds == null || memberIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : memberIds) {
            if (id != null) {
                uniqueIds.add(id);
            }
        }
        List<Developer> resolved = new ArrayList<>(uniqueIds.size());
        for (Long id : uniqueIds) {
            resolved.add(findDeveloperOrThrow(id, "Member developer not found with id: "));
        }
        return resolved;
    }

    /**
     * Reconciles Project.members and Project.memberIds in-place so existing ProjectMember rows
     * are preserved/updated without triggering unique constraint collisions on (developer_id, project_id).
     */
    private void reconcileMembers(Project project, List<Developer> targetMembers, Developer owner) {
        Map<Long, Developer> targetById = new LinkedHashMap<>();
        for (Developer member : targetMembers) {
            targetById.put(member.getId(), member);
        }

        List<ProjectMember> currentMembers = project.getMembers();
        if (currentMembers == null) {
            currentMembers = new ArrayList<>();
            project.setMembers(currentMembers);
        }

        currentMembers.removeIf(existing ->
                existing.getDeveloper() == null || !targetById.containsKey(existing.getDeveloper().getId()));

        Set<Long> existingDeveloperIds = new LinkedHashSet<>();
        for (ProjectMember existing : currentMembers) {
            Long devId = existing.getDeveloper().getId();
            existingDeveloperIds.add(devId);
            existing.setRole(devId.equals(owner.getId()) ? ProjectMemberRole.ADMIN : ProjectMemberRole.MEMBER);
        }

        for (Developer target : targetById.values()) {
            if (!existingDeveloperIds.contains(target.getId())) {
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(target);
                newMember.setRole(target.getId().equals(owner.getId()) ? ProjectMemberRole.ADMIN : ProjectMemberRole.MEMBER);
                currentMembers.add(newMember);
            }
        }

        project.setMemberIds(new ArrayList<>(targetById.keySet()));
    }

    private void validateRequiredFields(String title, String description, Long ownerId) {
        if (isBlank(title) || isBlank(description) || ownerId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "projectTitle, projectDescription, and ownerId are required"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String trimOrNull(String value) {
        return value == null ? null : value.trim();
    }
}
