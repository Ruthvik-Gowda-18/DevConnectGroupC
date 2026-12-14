package com.devconnect.DevConnect;

import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class DevConnectApiIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private DeveloperRepository developerRepository;

    @Autowired
    private SkillRepository skillRepository;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        projectRepository.deleteAll();
        developerRepository.deleteAll();
        skillRepository.deleteAll();
    }

    @Test
    void developerCrudSearchAndConflictLifecycle() throws Exception {
        String createPayload = """
                {
                  "name": "Alice Johnson",
                  "email": "alice@devconnect.io",
                  "phoneNumber": "+1-555-0101",
                  "bio": "Backend Java & Spring Boot engineer",
                  "city": "Bengaluru",
                  "yearsOfExperience": 4.5,
                  "githubUrl": "https://github.com/alice",
                  "linkedInUrl": "https://linkedin.com/in/alice",
                  "skills": ["Java", "Spring Boot", "java"]
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Alice Johnson"))
                .andExpect(jsonPath("$.email").value("alice@devconnect.io"))
                .andExpect(jsonPath("$.skills", hasSize(2)))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "Spring Boot")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.joinedProjects").doesNotExist())
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long aliceId = createdJson.get("id").asLong();
        String originalCreatedAt = createdJson.get("createdAt").asText();

        // Duplicate email or phone -> 409 Conflict
        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice Clone",
                                  "email": "ALICE@devconnect.io",
                                  "phoneNumber": "+1-555-9999",
                                  "bio": "Clone"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bob",
                                  "email": "bob@devconnect.io",
                                  "phoneNumber": "+1-555-0101",
                                  "bio": "Same phone"
                                }
                                """))
                .andExpect(status().isConflict());

        // List all & Get by ID
        mockMvc.perform(get("/api/v1/developers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/{id}", aliceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice Johnson"));

        // Unknown ID -> 404
        mockMvc.perform(get("/api/v1/developers/{id}", 99999L))
                .andExpect(status().isNotFound());

        // Skill search (case-insensitive matching + nonmatching)
        mockMvc.perform(get("/api/v1/developers/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(aliceId));

        mockMvc.perform(get("/api/v1/developers/search").param("skill", "Rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // PUT full update (omits optional city & linkedInUrl -> replaced with null; id & createdAt preserved)
        mockMvc.perform(put("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice J.",
                                  "email": "alice@devconnect.io",
                                  "phoneNumber": "+1-555-0101",
                                  "bio": "Staff Backend Engineer",
                                  "yearsOfExperience": 5.0,
                                  "skills": ["Java", "PostgreSQL"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceId))
                .andExpect(jsonPath("$.name").value("Alice J."))
                .andExpect(jsonPath("$.city").value(nullValue()))
                .andExpect(jsonPath("$.linkedInUrl").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").value(originalCreatedAt))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // PATCH partial update (explicit null & omitted fields remain unchanged)
        mockMvc.perform(patch("/api/v1/developers/{id}", aliceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "city": "Hyderabad",
                                  "bio": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Hyderabad"))
                .andExpect(jsonPath("$.bio").value("Staff Backend Engineer"))
                .andExpect(jsonPath("$.name").value("Alice J."))
                .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "PostgreSQL")));

        // Skill + optional name filter search
        mockMvc.perform(get("/api/v1/developers/search")
                        .param("skill", "Java")
                        .param("name", "Ali"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Second developer for PUT/PATCH conflict & blank validation checks
        long bobId = createDeveloper("Bob Smith", "bob.smith@devconnect.io", "+1-555-0202");

        mockMvc.perform(put("/api/v1/developers/{id}", bobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bob Smith",
                                  "email": "alice@devconnect.io",
                                  "phoneNumber": "+1-555-0202",
                                  "bio": "Conflict email"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/developers/{id}", bobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void projectCrudSkillSearchDeveloperLookupAndConflicts() throws Exception {
        long ownerId = createDeveloper("Owner Dev", "owner@devconnect.io", "+1-555-1001");
        long memberId = createDeveloper("Member Dev", "member@devconnect.io", "+1-555-1002");

        String createProjectPayload = """
                {
                  "projectTitle": "DevConnect API",
                  "projectDescription": "Developer collaboration platform",
                  "skills": ["Java", "Spring Boot"],
                  "techStack": ["PostgreSQL", "Docker"],
                  "ownerId": %d,
                  "memberIds": [%d, %d],
                  "githubUrl": "https://github.com/org/devconnect"
                }
                """.formatted(ownerId, ownerId, memberId);

        MvcResult createResult = mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").isNumber())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API"))
                .andExpect(jsonPath("$.owner.id").value(ownerId))
                .andExpect(jsonPath("$.owner.ownedProjects").doesNotExist())
                .andExpect(jsonPath("$.memberIds", hasSize(2)))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.projectCreatedAt").isNotEmpty())
                .andReturn();

        long projectId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .get("projectId").asLong();

        // Duplicate project title for same owner -> 409 Conflict
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createProjectPayload))
                .andExpect(status().isConflict());

        // Missing owner -> 404 Not Found
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "Orphan Project",
                                  "projectDescription": "No owner",
                                  "ownerId": 99999
                                }
                                """))
                .andExpect(status().isNotFound());

        // List all & Get by ID
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect API"));

        mockMvc.perform(get("/api/v1/projects/{id}", 99999L))
                .andExpect(status().isNotFound());

        // Skill search across both skills and techStack, without duplicates
        mockMvc.perform(get("/api/v1/projects/search").param("skill", "java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "postgresql"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/search").param("skill", "Elixir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Lookup by developer ID (owner & member, no duplicates!)
        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].projectId").value(projectId));

        mockMvc.perform(get("/api/v1/projects/developer/{developerId}", 99999L))
                .andExpect(status().isNotFound());

        // PUT full update: change members to just [memberId]
        mockMvc.perform(put("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "projectTitle": "DevConnect v2",
                                  "projectDescription": "Updated description",
                                  "skills": ["Java"],
                                  "techStack": ["Spring Boot"],
                                  "ownerId": %d,
                                  "memberIds": [%d]
                                }
                                """.formatted(ownerId, memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect v2"))
                .andExpect(jsonPath("$.githubUrl").value(nullValue()))
                .andExpect(jsonPath("$.memberIds", contains((int) memberId)));

        // PATCH partial update: update githubUrl only, keep title/description/members intact
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "githubUrl": "https://github.com/org/devconnect-v2"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectTitle").value("DevConnect v2"))
                .andExpect(jsonPath("$.projectDescription").value("Updated description"))
                .andExpect(jsonPath("$.githubUrl").value("https://github.com/org/devconnect-v2"))
                .andExpect(jsonPath("$.memberIds", contains((int) memberId)));
    }

    @Test
    void dataPersistsAcrossApplicationRestart() throws Exception {
        Path tempDir = Files.createTempDirectory("devconnect-restart-test");
        String dbUrl = "jdbc:h2:file:" + tempDir.resolve("devconnectdb").toAbsolutePath() + ";MODE=PostgreSQL";

        long devId;
        long projectId;

        String[] restartArgs = new String[]{
                "--server.port=0",
                "--spring.datasource.url=" + dbUrl,
                "--spring.datasource.driver-class-name=org.h2.Driver",
                "--spring.datasource.username=sa",
                "--spring.datasource.password=",
                "--spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
                "--spring.jpa.hibernate.ddl-auto=update"
        };

        try (ConfigurableApplicationContext firstRun = new SpringApplicationBuilder(DevConnectApplication.class)
                .run(restartArgs)) {

            MockMvc mvc1 = MockMvcBuilders.webAppContextSetup((WebApplicationContext) firstRun).build();
            MvcResult devRes = mvc1.perform(post("/api/v1/developers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": "Persist User",
                                      "email": "persist@devconnect.io",
                                      "phoneNumber": "+1-555-7777",
                                      "bio": "Testing restart durability",
                                      "skills": ["Java", "JPA"]
                                    }
                                    """))
                    .andExpect(status().isCreated())
                    .andReturn();

            devId = objectMapper.readTree(devRes.getResponse().getContentAsString()).get("id").asLong();

            MvcResult projRes = mvc1.perform(post("/api/v1/projects")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "projectTitle": "Persistent Project",
                                      "projectDescription": "Survives restart",
                                      "skills": ["JPA"],
                                      "ownerId": %d
                                    }
                                    """.formatted(devId)))
                    .andExpect(status().isCreated())
                    .andReturn();

            projectId = objectMapper.readTree(projRes.getResponse().getContentAsString()).get("projectId").asLong();
        }

        // Second application startup against the exact same file database
        try (ConfigurableApplicationContext secondRun = new SpringApplicationBuilder(DevConnectApplication.class)
                .run(restartArgs)) {

            MockMvc mvc2 = MockMvcBuilders.webAppContextSetup((WebApplicationContext) secondRun).build();
            mvc2.perform(get("/api/v1/developers/{id}", devId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Persist User"))
                    .andExpect(jsonPath("$.skills", containsInAnyOrder("Java", "JPA")));

            mvc2.perform(get("/api/v1/projects/{id}", projectId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.projectTitle").value("Persistent Project"))
                    .andExpect(jsonPath("$.owner.id").value(devId));
        }
    }

    private long createDeveloper(String name, String email, String phone) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/developers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "email": "%s",
                                  "phoneNumber": "%s",
                                  "bio": "Software Engineer"
                                }
                                """.formatted(name, email, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
}
