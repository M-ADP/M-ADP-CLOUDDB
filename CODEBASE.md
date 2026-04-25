# MADP Microservices Codebase Documentation

## Architecture Overview

MADP는 **Spring Boot 4.0.4 + Java 21** 기반의 Microservices 아키텍처로, **OAuth2 + JWT** 기반 인증/인가를 사용합니다. 각 서비스는 독립적으로 배포되며, 서비스 간 통신에는 **OpenFeign**을 사용합니다.

---

## 공통 프레임워크 (Global Layer)

### 1. Exception Hierarchy

```
MadpException (RuntimeException)
├── MadpBusinessException  → 비즈니스 로직 예외 (HTTP Status 직접 지정)
├── MadpSystemError       → 시스템 에러
└── [Domain-specific Exceptions] (InvalidAppDeploymentException 등)
```

**사용 패턴:**
```java
// 비즈니스 예외 생성
throw new InvalidAppDeploymentException("앱 이름은 필수입니다.");

// 또는 직접 상태 코드 지정
throw new MadpBusinessException("메시지", HttpStatus.BAD_REQUEST);
```

**GlobalExceptionHandler**가 모든 `MadpException`을 감지하여 `ErrorResponse`로 변환:
```java
@ExceptionHandler(MadpException.class)
public ResponseEntity<ErrorResponse> handleMadpException(MadpException e) {
    ErrorResponse errorResponse = ErrorResponse.of(e.getStatus().value(), e.getMessage());
    return ResponseEntity.status(e.getStatus()).body(errorResponse);
}
```

**ErrorResponse 구조:**
```java
@Builder
public record ErrorResponse(
    int status,
    String message,
    LocalDateTime timestamp
) {}
```

### 2. BaseEntity (ID 생성 전략)

모든 엔티티는 `SonyflakeId`를 사용하여 분산 환경에서 유니크한 ID를 생성합니다.

```java
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public class BaseEntity {
    @Id
    @SonyflakeId
    private Long id;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
```

### 3. Role Enum

전역 역할 enumeration으로, 사용자 권한 관리에 사용됩니다.

```java
@Getter
@RequiredArgsConstructor
public enum Role {
    GUEST("ROLE_GUEST"),
    PARTIAL_AUTH("ROLE_PARTIAL_AUTH"),
    USER("ROLE_USER"),
    ADMIN("ROLE_ADMIN");

    private final String value;

    public static Role of(String roleString) {
        return TYPE_MAP.getOrDefault(roleString, GUEST);
    }
}
```

### 4. Security Configuration

**Stateless JWT 기반 인증**으로, 모든 요청은 `X-User-Id`와 `X-User-Role` 헤더에서 인증 정보를 추출합니다.

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .anonymous(anonymous -> anonymous
                .principal(Role.GUEST.name())
                .authorities(Role.GUEST.getValue()))
            .addFilterAfter(new MadpUserInfoExtractorFilter(),
                SecurityContextHolderFilter.class);
    }
}
```

### 5. MadpUserInfoExtractorFilter

Gateway에서 전달된 `X-User-Id`, `X-User-Role` 헤더를 읽어 Spring Security Context에 인증 정보를 설정합니다.

```java
public class MadpUserInfoExtractorFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) {
        String userId = request.getHeader("X-User-Id");
        String role = request.getHeader("X-User-Role");

        if (userId != null && role != null) {
            Long userId = Long.valueOf(userIdRequestHeader);
            Role role = Role.of(roleRequestHeader);
            Collection<GrantedAuthority> authorities =
                Collections.singleton(new SimpleGrantedAuthority(role.getValue()));

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userId, null, authorities);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }
}
```

**SecurityContext에서 사용자 정보 추출:**
```java
Long userId = (Long) SecurityContextHolder.getContext()
    .getAuthentication().getPrincipal();
```

### 6. Feign Client Configuration

**OpenFeign**을 사용한 서비스 간 통신:

```java
@Configuration
@EnableFeignClients(basePackages = "madp.appdeployment")
public class FeignClientConfiguration {
    @Bean
    public ErrorDecoder errorDecoder() {
        return new FeignClientErrorDecoder(); // 커스텀 에러 디코딩
    }

    @Bean
    public Retryer retryer() {
        return new Retryer.Default(); // 기본 재시도 전략
    }
}
```

**FeignClientErrorDecoder**: HTTP 상태 코드에 따라 적절한 예외로 변환:
- 401 → `FeignClientUnauthorizedException`
- 408/504 → `FeignClientTimeoutException`
- 4xx → `FeignClientBadRequestException`
- 5xx → `FeignClientServiceUnavailableException`

**Fallback 패턴**:
```java
@FeignClient(
    name = "project-client",
    fallback = ProjectClientFallback.class,
    configuration = InternalServiceCommunicationConfiguration.class
)
public interface ProjectClient { ... }
```

### 7. Internal Service Communication

서비스 간 통신에서 `X-User-Id`, `X-User-Role` 헤더를 전파:

```java
@Component
public class InternalRequestInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate template) {
        ServletRequestAttributes attributes =
            (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        HttpServletRequest request = attributes.getRequest();
        template.header("X-User-Id", request.getHeader("X-User-Id"));
        template.header("X-User-Ride", request.getHeader("X-User-Role"));
    }
}
```

### 8. CachedBodyFilter

Request Body를 여러 번 읽을 수 있도록 캐싱하는 필터. Webhook 처리 등에 필요합니다.

```java
@Component
@Order(0)
public class CachedBodyFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain) {
        CachedBodyHttpServletRequest cachedRequest =
            new CachedBodyHttpServletRequest(request);
        filterChain.doFilter(cachedRequest, response);
    }
}
```

### 9. API Response Format

모든 API 응답은 `ApiResponseDto` 래퍼를 사용:

```java
@Builder
public record ApiResponseDto<T>(
    @JsonProperty("message")
    String message,

    @JsonProperty("data")
    T data
) {
    public static <T> ApiResponseDto<T> of(String message, T data) {
        return ApiResponseDto.<T>builder()
            .message(message)
            .data(data)
            .build();
    }
}
```

**응답 예시:**
```json
{
    "message": "애플리케이션이 생성되었습니다.",
    "data": 12345
}
```

---

## Domain Layer Architecture

### 계층 구조

```
domain/
├── application/       # 서비스 로직 (Service)
│   └── service/
├── domain/            # 도메인 모델 (Entity, Repository, VO, Enum)
│   ├── entity/
│   ├── enums/
│   ├── repository/
│   └── vo/
├── infrastructure/   # 외부 통신 (Feign Client, GitHub API 등)
│   └── client/
└── presentation/     # API Controller, DTO
    ├── controller/
    └── dto/
        ├── request/
        └── response/
```

### Entity 작성 규칙

1. **Builder 패턴 사용** - 생성자 대신 Builder로 객체 생성
2. **validation 로직은 entity 내부에** - 도메인 객체가 자신의 유효성을 검증
3. **비즈니스 메서드 제공** - 상태 변경은 entity 메서드로 수행

```java
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(uniqueConstraints = {
    @UniqueConstraint(columnNames = {"project_id", "name"})
})
public class AppDeploymentEntity extends BaseEntity {
    @Column(name = "name", nullable = false)
    private String name;

    @Builder
    public AppDeploymentEntity(String name, String projectId, ...) {
        validateFields(name, projectId, ...);
        this.name = name;
        ...
    }

    public void updateResourceInfo(ResourceInfo resourceInfo) {
        if (resourceInfo == null) {
            throw new InvalidAppDeploymentException("리소스 정보는 필수입니다.");
        }
        this.resourceInfo = resourceInfo;
    }

    private void validateFields(String name, ...) {
        if (name == null) {
            throw new InvalidAppDeploymentException("앱 이름은 필수입니다.");
        }
    }
}
```

### Repository 패턴

JPA Repository는 interface로 정의하고, 복잡한 쿼리는 `@Query` 어노테이션 사용:

```java
@Repository
public interface AppDeploymentRepository extends JpaRepository<AppDeploymentEntity, Long> {

    @Query("select ad from AppDeploymentEntity ad " +
           "join fetch ad.githubRepository gr " +
           "join fetch gr.installation " +
           "where gr.repositoryId = :repositoryId")
    Optional<AppDeploymentEntity> findByGithubRepository_RepositoryId(Long repositoryId);

    @Query("""
        select new madp.appdeployment.domain.domain.repository.dto.ProjectResourceUsageSumDto(
            coalesce(sum(ad.resourceInfo.cpu), 0.0),
            ...
        )
        from AppDeploymentEntity ad
        where ad.projectId = :projectId
        """)
    ProjectResourceUsageSumDto sumResourceUsageByProjectId(String projectId);
}
```

### Service 작성 규칙

1. **@Transactional 기본** - 읽기 전용 조회에는 `readOnly = true`
2. **락 관리** - 분산 환경에서는 `ProjectResourceLockManager` 사용
3. **외부 서비스 호출 포함** - Feign Client를 통한 타 서비스 통신
4. **로깅 필수** - 요청/응답 로그 기록

```java
@Slf4j
@Service
@RequiredArgsConstructor
public class AppDeploymentService {
    private final AppDeploymentRepository appDeploymentRepository;
    private final ProjectClient projectClient;
    private final ProjectResourceLockManager projectResourceLockManager;

    @Transactional
    public Long createAppDeployment(CreateAppDeploymentRequestDto dto) {
        log.info("[createAppDeployment] 요청 - projectId={}, name={}",
            dto.projectId(), dto.name());

        return projectResourceLockManager.executeWithLock(dto.projectId(), () -> {
            if (!projectClient.getProjectOwner(dto.projectId()).data().status()) {
                throw new ProjectAccessDeniedException();
            }
            // ...
            Long savedId = appDeploymentRepository.save(entity).getId();
            log.info("[createAppDeployment] 완료 - appDeploymentId={}", savedId);
            return savedId;
        });
    }

    @Transactional(readOnly = true)
    public List<AppDeploymentStatusResponseDto> getAppDeployments(String projectId) {
        // ...
    }
}
```

### Controller 작성 규칙

1. **@Validated + @Valid** - DTO 유효성 검증
2. **ResponseEntity 사용** - HTTP 상태 코드 명시적 관리
3. **204 No Content** - 수정/삭제 성공 시

```java
@Validated
@RestController
@RequestMapping("/apps")
@RequiredArgsConstructor
public class AppDeploymentController {
    private final AppDeploymentService appDeploymentService;

    @PostMapping
    public ResponseEntity<ApiResponseDto<Long>> createAppDeployment(
            @Valid @RequestBody CreateAppDeploymentRequestDto dto
    ) {
        return ResponseEntity.ok(
            ApiResponseDto.of(
                "애플리케이션이 생성되었습니다.",
                appDeploymentService.createAppDeployment(dto)
            )
        );
    }

    @PatchMapping("/github")
    public ResponseEntity<Void> updateGithubInfo(
            @Valid @RequestBody UpdateGithubInfoRequestDto dto
    ) {
        appDeploymentService.updateGithubInfo(dto);
        return ResponseEntity.noContent().build();
    }
}
```

---

## DTO 작성 규칙

### Request DTO

```java
public record CreateAppDeploymentRequestDto(
    String projectId,
    String name,
    Integer port,
    Double cpu,
    Double memory,
    Integer disk
) {}
```

### Response DTO

```java
@Builder
public record AppDeploymentStatusResponseDto(
    String appId,
    Integer cpuUsagePercentage,
    Integer memoryUsagePercentage,
    Integer port,
    Integer podCount
) {}
```

---

## 프로젝트별 서비스 특징

### madp-appdeployment

**주요 기능:** GitHub 연동 CI/CD 파이프라인, Kubernetes 리소스 관리

**핵심 흐름:**
1. GitHub Webhook → Jenkins 트리거 → 배포
2. Resource 모니터링 (CPU, Memory, Disk)
3. 프로젝트별 리소스 한도 관리

**Lock Manager:** 분산 환경에서 동일 프로젝트에 대한 동시 수정 방지

### madp-auth

**주요 기능:** OAuth2 인증 (Google, GitHub), JWT 토큰 관리

**핵심 구성:**
- `JwtManager`: JWT 생성/검증
- `OAuth2Strategy`: OAuth2 제공자별 전략 패턴
- `RedisOAuth2AuthorizationRequestRepository`: 세션리스 OAuth2 상태 관리

### madp-user

**주요 기능:** 사용자 프로필 관리, OAuth2 사용자 정보 연동

---

## 기술 스택 요약

| 카테고리 | 기술 |
|---------|------|
| Framework | Spring Boot 4.0.4, Spring Cloud 2025.1.0 |
| Language | Java 21 |
| Database | JPA (MySQL) |
| Cache | Redis |
| Auth | JWT, OAuth2 (Google, GitHub) |
| ID Generation | Sonyflake |
| Communication | OpenFeign |
| Build | Gradle |
