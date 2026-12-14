# DevConnect — Group C (Lab 01)

Completed Spring Boot REST API for the **Developer** and **Project** modules, built on the Group C starter (`DevConnectGroupC`) with DTO boundaries, service mapping, and Spring Data JPA queries.

## Setup & Database Configuration

Credentials are intentionally excluded from version control and read from environment variables in `src/main/resources/application.properties`:

- `DB_URL` (default: `jdbc:postgresql://localhost:5432/devconnectc`)
- `DB_USERNAME` (default: `devconnect_c`)
- `DB_PASSWORD` (default: empty)
- `DB_DRIVER` (default: `org.postgresql.Driver`)

### Local PostgreSQL Setup

1. Create the PostgreSQL database and user:
   ```sql
   CREATE DATABASE devconnectc;
   CREATE USER devconnect_c WITH PASSWORD 'your_local_password';
   GRANT ALL PRIVILEGES ON DATABASE devconnectc TO devconnect_c;
   ```
2. Export environment variables and run the application (Java 17+):
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectc
   export DB_USERNAME=devconnect_c
   export DB_PASSWORD=your_local_password
   ./mvnw spring-boot:run
   ```

## Endpoints

### Developer Module (`/api/v1/developers`)

| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer profile | `201`, `400`, `409` |
| `GET` | `/api/v1/developers` | List all developers | `200` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200`, `404` |
| `GET` | `/api/v1/developers/search?skill=...&name=...` | Case-insensitive skill search (optional `name` filter) | `200`, `400` |
| `PUT` | `/api/v1/developers/{id}` | Full replacement of developer profile | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer profile | `200`, `400`, `404`, `409` |

### Project Module (`/api/v1/projects`)

| Method | Endpoint | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project with owner and optional members | `201`, `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | List all projects | `200` |
| `GET` | `/api/v1/projects/{projectId}` | Retrieve project by ID | `200`, `404` |
| `GET` | `/api/v1/projects/search?skill=...` | Case-insensitive search across `skills` and `techStack` | `200`, `400` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects owned or joined by a developer | `200`, `404` |
| `PUT` | `/api/v1/projects/{projectId}` | Full replacement of project | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of project | `200`, `400`, `404`, `409` |

## DTO Contracts & Update Semantics

### Developer DTOs
- **`CreateDeveloperRequest` / `UpdateDeveloperRequest`**:
  - Required: `name`, `email`, `phoneNumber`, `bio`
  - Optional: `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills` (`List<String>`)
  - Excluded (server-controlled): `id`, `createdAt`, `updatedAt`, `ownedProjects`, `joinedProjects`
- **`PatchDeveloperRequest`**:
  - All fields optional (`name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills`).
- **`DeveloperResponse`**:
  - Returns `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedInUrl`, `skills`, `ownedProjects` (`ProjectSummaryResponse`: `projectId`, `projectTitle`, `githubUrl`), `createdAt`, `updatedAt`.

### Project DTOs
- **`CreateProjectRequest` / `UpdateProjectRequest`**:
  - Required: `projectTitle`, `projectDescription`, `ownerId`
  - Optional: `skills` (`List<String>`), `techStack` (`List<String>` resolved to `Skill` entities), `memberIds` (`List<Long>`), `githubUrl`
  - Excluded (server-controlled): `projectId`, `projectCreatedAt`
- **`PatchProjectRequest`**:
  - All fields optional (`projectTitle`, `projectDescription`, `skills`, `techStack`, `ownerId`, `memberIds`, `githubUrl`).
- **`ProjectResponse`**:
  - Returns `projectId`, `projectTitle`, `projectDescription`, `skills`, `techStack`, `owner` (`DeveloperSummaryResponse`: `id`, `name`, `email`), `memberIds`, `members` (`ProjectMemberResponse`: `developerId`, `developerName`, `role`, `joinedAt`), `githubUrl`, `projectCreatedAt`.

### PUT vs PATCH & Explicit `null` Handling
- **`PUT` (Full Update)**: Replaces all writable fields on the target resource. Omitted optional fields overwrite prior optional values with `null` (or empty collections for `skills`/`techStack`/`memberIds`), while server-managed `id`/`projectId` and `createdAt`/`projectCreatedAt` are preserved.
- **`PATCH` (Partial Update)**: Only non-null fields present in the request DTO are applied. Both omitted fields and explicit `null` values in JSON leave the existing persisted field value unchanged (and blank non-null strings on required fields return `400 Bad Request`).

## Verification Performed

- Automated end-to-end Spring Boot integration tests (`src/test/java/com/devconnect/DevConnect/DevConnectApiIntegrationTest.java`) run via `./mvnw test` / `mvn test` using H2 in PostgreSQL compatibility mode:
  - Developer create, retrieve by ID, list all, full update (`PUT`), partial update (`PATCH` verifying untouched and explicit `null` fields remain unchanged), skill search (matching case-insensitive & non-matching), unknown ID (`404`), duplicate email/phone conflict (`409`), and blank field validation (`400`).
  - Project create with owner & member resolution, retrieve by ID, list all, full update (`PUT`), partial update (`PATCH`), skill search across both `skills` and `techStack` without duplicates, projects-by-developer lookup (owner & member without duplicates), unknown IDs (`404`), and duplicate title-per-owner conflict (`409`).
  - Restart persistence verified across two sequential Spring Boot application contexts sharing a file-backed database (`ddl-auto=update`).
- A Postman collection is included in `DevConnectGroupC.postman_collection.json`.
- **Note on local PostgreSQL**: PostgreSQL was not installed/running in the local verification environment, so automated tests used H2 (`MODE=PostgreSQL`) in `test` scope; live PostgreSQL startup should be run against a local `devconnectc` instance using the steps above.
