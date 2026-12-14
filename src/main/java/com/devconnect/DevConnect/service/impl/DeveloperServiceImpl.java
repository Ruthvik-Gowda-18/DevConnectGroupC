package com.devconnect.DevConnect.service.impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.DeveloperResponse;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequest;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequest;
import com.devconnect.DevConnect.mapper.DeveloperMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final DeveloperMapper developerMapper;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(
            DeveloperRepository developerRepository,
            DeveloperMapper developerMapper,
            SkillResolver skillResolver
    ) {
        this.developerRepository = developerRepository;
        this.developerMapper = developerMapper;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getAllDevelopers() {
        return developerMapper.toResponseList(developerRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponse getDeveloperById(Long id) {
        Developer developer = findDeveloperOrThrow(id);
        return developerMapper.toResponse(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponse> getDevelopersBySkill(String skill, String name) {
        if (skill == null || skill.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Skill query parameter must not be blank");
        }
        String trimmedSkill = skill.trim();
        List<Developer> developers;
        if (name != null && !name.trim().isEmpty()) {
            developers = developerRepository.getDeveloperBySkillAndName(trimmedSkill, name.trim());
        } else {
            developers = developerRepository.getDeveloperBySkill(trimmedSkill);
        }
        return developerMapper.toResponseList(developers);
    }

    @Override
    @Transactional
    public DeveloperResponse createDeveloper(CreateDeveloperRequest request) {
        validateRequiredFields(request.getName(), request.getEmail(), request.getPhoneNumber(), request.getBio());
        validateYearsOfExperience(request.getYearsOfExperience());

        String email = request.getEmail().trim();
        String phone = request.getPhoneNumber().trim();

        if (developerRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Developer with this email already exists");
        }
        if (developerRepository.existsByPhoneNumber(phone)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Developer with this phone number already exists");
        }

        List<Skill> skills = skillResolver.resolveSkills(request.getSkills());
        Developer developer = developerMapper.toEntity(request, skills);
        Developer saved = developerRepository.save(developer);
        return developerMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse replaceDeveloper(Long id, UpdateDeveloperRequest request) {
        Developer existing = findDeveloperOrThrow(id);
        validateRequiredFields(request.getName(), request.getEmail(), request.getPhoneNumber(), request.getBio());
        validateYearsOfExperience(request.getYearsOfExperience());

        String email = request.getEmail().trim();
        String phone = request.getPhoneNumber().trim();

        if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another developer already uses this email");
        }
        if (developerRepository.existsByPhoneNumberAndIdNot(phone, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Another developer already uses this phone number");
        }

        List<Skill> skills = skillResolver.resolveSkills(request.getSkills());
        developerMapper.applyFullUpdate(existing, request, skills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public DeveloperResponse updateDeveloper(Long id, PatchDeveloperRequest request) {
        Developer existing = findDeveloperOrThrow(id);

        if (request.getName() != null && request.getName().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
        }
        if (request.getBio() != null && request.getBio().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bio must not be blank");
        }
        if (request.getEmail() != null) {
            String email = request.getEmail().trim();
            if (email.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email must not be blank");
            }
            if (developerRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Another developer already uses this email");
            }
        }
        if (request.getPhoneNumber() != null) {
            String phone = request.getPhoneNumber().trim();
            if (phone.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phone number must not be blank");
            }
            if (developerRepository.existsByPhoneNumberAndIdNot(phone, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Another developer already uses this phone number");
            }
        }
        validateYearsOfExperience(request.getYearsOfExperience());

        List<Skill> resolvedSkills = request.getSkills() != null
                ? skillResolver.resolveSkills(request.getSkills())
                : null;
        developerMapper.applyPartialUpdate(existing, request, resolvedSkills);
        Developer saved = developerRepository.save(existing);
        return developerMapper.toResponse(saved);
    }

    private Developer findDeveloperOrThrow(Long id) {
        return developerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Developer not found with id: " + id));
    }

    private void validateRequiredFields(String name, String email, String phoneNumber, String bio) {
        if (isBlank(name) || isBlank(email) || isBlank(phoneNumber) || isBlank(bio)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "name, email, phoneNumber, and bio are required and must not be blank"
            );
        }
    }

    private void validateYearsOfExperience(Double years) {
        if (years != null && (years < 0 || years > 60)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "yearsOfExperience must be between 0 and 60"
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
