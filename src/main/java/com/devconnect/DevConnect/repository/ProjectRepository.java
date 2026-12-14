package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByProjectTitleIgnoreCaseAndProjectOwnerId(String projectTitle, Long ownerId);

    boolean existsByProjectTitleIgnoreCaseAndProjectOwnerIdAndProjectIdNot(String projectTitle, Long ownerId, Long projectId);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.skills s LEFT JOIN p.techStack t WHERE LOWER(s) = LOWER(:skill) OR LOWER(t.name) = LOWER(:skill)")
    List<Project> findBySkillIgnoreCase(@Param("skill") String skill);

    @Query("SELECT DISTINCT p FROM Project p LEFT JOIN p.members m WHERE p.projectOwner.id = :developerId OR m.developer.id = :developerId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}
