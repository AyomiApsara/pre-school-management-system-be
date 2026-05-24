# Preschool Management System - Backend Architecture

## Project Structure Overview

This document describes the industry-standard layered architecture for the Preschool Management System backend, organized with clean separation of concerns.

```
src/main/java/com/preschool/management/
├── config/              # Spring configuration and setup
├── controller/          # REST API endpoints
├── dto/                 # Data Transfer Objects
├── entity/              # JPA entities (database models)
├── enums/               # Application enumerations
├── exception/           # Custom exceptions and handlers
├── repository/          # Data access layer
├── security/            # Authentication and authorization
├── service/             # Business logic layer
└── PreschoolManagementApplication.java  # Application entry point
```

---

## Layer Descriptions

### 1. **Controller Layer** (`controller/`)
**Purpose:** Handle HTTP requests and responses
- REST endpoint definitions (`@RestController`, `@GetMapping`, `@PostMapping`, etc.)
- Request validation and parameter extraction
- Response formatting (JSON serialization)
- HTTP status codes and error handling
- API documentation (Swagger/OpenAPI annotations)
- **Important:** Keep business logic out; delegate to services

**Example Pattern:**
```java
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {
    @GetMapping("/{id}")
    public ResponseEntity<StudentDTO> getStudent(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }
}
```

---

### 2. **Service Layer** (`service/`)
**Purpose:** Implement business logic and workflows
- Core application logic and rules
- Data validation and transformation
- Transaction management (`@Transactional`)
- Orchestration of repository calls
- Business calculations and workflows
- Error handling and logging

**Typical Structure:**
- `*Service` interfaces (define contracts)
- `*ServiceImpl` implementations

**Example Pattern:**
```java
@Service
public class StudentServiceImpl implements StudentService {
    @Transactional
    public StudentDTO createStudent(CreateStudentDTO dto) {
        // Business logic here
    }
}
```

---

### 3. **Repository Layer** (`repository/`)
**Purpose:** Abstract database operations
- Spring Data JPA repositories extending `JpaRepository<Entity, ID>`
- Custom query methods with `@Query` annotations
- Database persistence operations (CRUD and custom queries)
- Transaction handling
- Database constraints and relationships

**Example Pattern:**
```java
@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    List<Student> findByClassroomId(Long classroomId);
    
    @Query("SELECT s FROM Student s WHERE s.status = :status")
    List<Student> findActiveStudents(@Param("status") StudentStatus status);
}
```

---

### 4. **Entity Layer** (`entity/`)
**Purpose:** Define database models and relationships
- JPA entity classes mapped to database tables (`@Entity`, `@Table`)
- Entity relationships (`@OneToMany`, `@ManyToOne`, `@ManyToMany`)
- Database column definitions (`@Column`, `@Id`)
- Entity lifecycle callbacks (`@PrePersist`, `@PreUpdate`)
- Getters, setters, equals, hashCode
- Cascade and fetch strategy configurations

**Example Pattern:**
```java
@Entity
@Table(name = "students")
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private String firstName;
    
    @ManyToOne
    @JoinColumn(name = "classroom_id")
    private Classroom classroom;
}
```

---

### 5. **DTO Layer** (`dto/`)
**Purpose:** Transfer data between API and services
- Request DTOs for incoming API data (`*RequestDTO`, `*CreateDTO`, `*UpdateDTO`)
- Response DTOs for outgoing API data (`*ResponseDTO`, `*DTO`)
- Data validation annotations (`@NotNull`, `@Email`, `@Size`, etc.)
- Decouples API contracts from entity models
- Smaller, focused objects for specific operations

**Example Pattern:**
```java
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StudentCreateDTO {
    @NotBlank(message = "First name is required")
    private String firstName;
    
    @Email
    private String email;
}

@Data
@NoArgsConstructor
public class StudentResponseDTO {
    private Long id;
    private String firstName;
    private String email;
}
```

---

### 6. **Enum Layer** (`enums/`)
**Purpose:** Define type-safe constants
- Status enumerations (`ACTIVE`, `INACTIVE`, `PENDING`)
- User roles (`ADMIN`, `TEACHER`, `PARENT`, `STUDENT`)
- Entity states and workflow statuses
- Prevents invalid string values and provides compile-time safety

**Example Pattern:**
```java
public enum StudentStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    TRANSFERRED("Transferred"),
    GRADUATED("Graduated");
    
    private final String displayName;
}
```

---

### 7. **Exception Layer** (`exception/`)
**Purpose:** Handle application errors consistently
- Custom exception classes extending `RuntimeException` or `Exception`
- Global exception handlers (`@ControllerAdvice`)
- Error response objects with error codes and messages
- Standardized error handling across the application

**Example Pattern:**
```java
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<?> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(404).body(new ErrorResponse(ex.getMessage()));
    }
}
```

---

### 8. **Security Layer** (`security/`)
**Purpose:** Handle authentication and authorization
- JWT token utilities and token filters
- Custom authentication providers
- Role-based access control (RBAC)
- Security utilities (password encoding, encryption)
- Spring Security configurations
- OAuth2 implementations (if applicable)

**Example Pattern:**
```java
@Service
public class JwtTokenProvider {
    public String generateToken(UserDetails userDetails) {
        // Token generation logic
    }
}

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    protected void doFilterInternal(HttpServletRequest request, ...) {
        // Token validation logic
    }
}
```

---

### 9. **Config Layer** (`config/`)
**Purpose:** Spring framework configuration
- Security configuration (`@EnableWebSecurity`, `SecurityConfig`)
- Web configuration (CORS, interceptors, formatters)
- Database configuration (if not using application.properties)
- Custom bean definitions
- Application properties management
- Third-party library configurations

**Example Pattern:**
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        // Security configuration
    }
}
```

---

## Data Flow Architecture

```
HTTP Request
    ↓
[Controller] - Validate & extract data
    ↓
[DTO] - Transform to internal format
    ↓
[Service] - Execute business logic & validation
    ↓
[Repository] - Query/update database
    ↓
[Entity] - Database model
    ↓
[Repository] - Return data
    ↓
[Service] - Transform results
    ↓
[DTO] - Format for API response
    ↓
[Controller] - Send HTTP response
    ↓
HTTP Response
```

---

## Best Practices Enforced by This Structure

1. **Separation of Concerns** - Each layer has a single responsibility
2. **Dependency Inversion** - Depend on abstractions (interfaces), not concrete classes
3. **Testability** - Each layer can be tested independently
4. **Reusability** - Services can be reused by different controllers
5. **Maintainability** - Clear structure makes code easier to navigate and modify
6. **Scalability** - Easy to add new features without modifying existing code
7. **Security** - Centralized security handling and validation
8. **API Versioning** - Using `/api/v1/` prefix allows for future API versions

---

## Getting Started

1. Create domain entities in `entity/` package
2. Create repositories in `repository/` package
3. Define DTOs in `dto/` package
4. Implement business logic in `service/` package
5. Create REST endpoints in `controller/` package
6. Add custom exceptions to `exception/` package
7. Configure security in `security/` and `config/` packages

---

## Application Entry Point

**[PreschoolManagementApplication.java](../PreschoolManagementApplication.java)** - Main Spring Boot application class with `@SpringBootApplication` annotation that starts the application.

