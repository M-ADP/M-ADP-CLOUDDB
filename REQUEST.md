# CloudDB Service Requirements

## Overview

CloudDB 서비스는 데이터베이스 인스턴스(CTF용 MySQL)의 생성, 조회, 수정, 삭제 기능을 제공합니다. 실제 데이터베이스 프로비저닝은 **ResourceServer**가 담당하며, CloudDB는 ResourceServer에 API 요청을 위임하는 Gateway 역할을 합니다.

---

## Architecture

```
┌─────────────┐     ┌─────────────┐     ┌─────────────────┐
│   Client    │────▶│  CloudDB    │────▶│  ResourceServer │
│             │◀────│  Service    │◀────│                 │
└─────────────┘     └─────────────┘     └─────────────────┘
                           │                     │
                           ▼                     ▼
                    ┌─────────────┐     ┌─────────────────┐
                    │  Database   │     │   K8s Cluster   │
                    │  (MySQL)    │     │   (Actual DB)   │
                    └─────────────┘     └─────────────────┘
```

### ResourceServer API Contract

**Base URL**: Vault/Config Server에서 `resource-server.url` 설정

---

## 1. CloudDB 생성 (Create)

### DB 인스턴스 명명 규칙

인스턴스 이름은 **서버에서 자동 생성**되며, 사용자에게 name 입력을 받지 않습니다.

| 구분 | 생성 방식 | 예시 |
|------|----------|------|
| 인스턴스 ID | `SHA-256(project_id + timestamp + random)` → base62 인코딩 → 처음 16자 | `a1b2c3d4e5f6g7h8` |
| Database 스키마 이름 | `madp` (고정) | `madp` |

### Request (Client → CloudDB)

```json
POST /clouddb

{
    "project_id": "proj_123",
    "replicas": 1,
    "type": "mysql",
    "containers": [
        {
            "name": "main",
            "disk": {
                "size": "1024Mi"
            },
            "resources": {
                "requests": {
                    "cpu": "100m",
                    "memory": "128Mi"
                },
                "limits": {
                    "cpu": "500m",
                    "memory": "512Mi"
                }
            }
        }
    ]
}
```

### Field Specifications

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| project_id | String | Yes | 프로젝트 ID |
| name | - | - | **서버 자동 생성** (필드 없음) |
| replicas | Integer | Yes | Pod 복제본 수 (기본값: 1) |
| type | String | Yes | 데이터베이스 타입 (현재: `mysql`만) |
| containers[].name | String | Yes | 컨테이너 이름 |
| containers[].disk.size | String | Yes | PVC 크기 (예: "1024Mi", "10Gi") |
| containers[].resources.requests.cpu | String | Yes | CPU 요청량 (예: "100m") |
| containers[].resources.requests.memory | String | Yes | 메모리 요청량 (예: "128Mi") |
| containers[].resources.limits.cpu | String | Yes | CPU 제한량 |
| containers[].resources.limits.memory | String | Yes | 메모리 제한량 |

### Validation Rules

1. **project_id**: 필수, 비어있지 않음
2. **replicas**: 1 ~ 10 사이
3. **disk.size**: 유효한 K8s 용량 표기법 (Mi, Gi, Ti)
4. **resources**: limits >= requests
5. **containers**: 최소 1개 필수

### ResourceServer로 전달하는 요청 형식

CloudDB 서버에서 인스턴스 ID를 자동 생성하여 전달:

```json
{
    "containers": [
        {
            "disk": {
                "size": "1024Mi"
            },
            "name": "main",
            "resources": {
                "limits": {
                    "cpu": "500m",
                    "memory": "512Mi"
                },
                "requests": {
                    "cpu": "100m",
                    "memory": "128Mi"
                }
            }
        }
    ],
    "name": "a1b2c3d4e5f6g7h8",
    "namespace": "proj_123",
    "replicas": 1,
    "type": "mysql"
}
```

**인스턴스 ID 생성 로직:**
```java
public String generateCloudDbId(String projectId) {
    String input = projectId + ":" + System.currentTimeMillis() + ":" + UUID.randomUUID();
    byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes());
    return Base62.encode(hash).substring(0, 16).toLowerCase();
}
```

### Response (CloudDB → Client)

**Status: 201 Created**

```json
{
    "message": "CloudDB 인스턴스가 생성되었습니다.",
    "data": {
        "cloud_db_id": "a1b2c3d4e5f6g7h8",
        "namespace": "proj_123",
        "replicas": 1,
        "containers": [
            {
                "name": "main",
                "image": "mysql:8.0"
            }
        ],
        "pvcs": [
            {
                "name": "a1b2c3d4e5f6g7h8-main-pvc",
                "size": "1024Mi",
                "mount_path": "/var/lib/mysql",
                "storage_class": "standard",
                "phase": "Bound"
            }
        ],
        "labels": {
            "app": "clouddb",
            "project_id": "proj_123",
            "type": "mysql"
        },
        "status": {
            "replicas": 1,
            "ready_replicas": 1,
            "available_replicas": 1,
            "updated_replicas": 1
        }
    }
}
```

**주요 응답 필드:**

| Field | Type | Description |
|-------|------|-------------|
| cloud_db_id | String | 서버가 생성한 인스턴스 ID (16자) |
| namespace | String | 프로젝트 ID 기반 namespace |
| ... | | |

### Error Responses

| Status | Condition |
|--------|-----------|
| 400 Bad Request | 유효하지 않은 파라미터 |
| 409 Conflict | 동일한 이름의 DB 인스턴스가 이미 존재 |
| 502 Bad Gateway | ResourceServer 응답 실패 |

---

## 2. CloudDB 조회 (Read)

### Request (Client → CloudDB)

```json
GET /clouddb?project_id={project_id}
GET /clouddb/{cloudDbId}?project_id={project_id}
```

**파라미터:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| project_id | String | Yes | 프로젝트 ID |
| cloudDbId | Path | Yes | CloudDB 인스턴스 ID |

### Response - 목록 조회

**Status: 200 OK**

```json
{
    "message": "CloudDB 목록 조회 성공",
    "data": [
        {
            "cloud_db_id": "a1b2c3d4e5f6g7h8",
            "namespace": "proj_123",
            "replicas": 1,
            "containers": [...],
            "pvcs": [...],
            "labels": {...},
            "status": {...}
        }
    ]
}
```

### Response - 단건 조회

**Status: 200 OK**

```json
{
    "message": "CloudDB 상세 조회 성공",
    "data": {
        "cloud_db_id": "a1b2c3d4e5f6g7h8",
        "namespace": "proj_123",
        "replicas": 1,
        "containers": [...],
        "pvcs": [...],
        "labels": {...},
        "status": {...}
    }
}
```

---

## 3. CloudDB 수정 (Update)

### Request (Client → CloudDB)

```json
PATCH /clouddb/{cloudDbId}?project_id={project_id}

{
    "container_name": "main",
    "replicas": 2,
    "limits": {
        "cpu": "1000m",
        "memory": "1Gi"
    },
    "disk": {
        "size": "2048Mi"
    }
}
```

### Field Specifications

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| container_name | String | Yes | 수정할 컨테이너 이름 |
| replicas | Integer | No | 변경할 복제본 수 |
| limits.cpu | String | No | 새로운 CPU 제한 |
| limits.memory | String | No | 새로운 메모리 제한 |
| disk.size | String | No | 새로운 PVC 크기 |

### ResourceServer로 전달하는 요청 형식

```json
{
    "container_name": "main",
    "limits": {
        "cpu": "1000m",
        "memory": "1Gi"
    },
    "disk": {
        "size": "2048Mi"
    },
    "replicas": 2
}
```

### Response (CloudDB → Client)

**Status: 200 OK**

```json
{
    "message": "CloudDB 인스턴스가 수정되었습니다.",
    "data": {
        "cloud_db_id": "a1b2c3d4e5f6g7h8",
        "namespace": "proj_123",
        "replicas": 2,
        "container_name": "main",
        "resources": {
            "requests": {
                "cpu": "100m",
                "memory": "128Mi"
            },
            "limits": {
                "cpu": "1000m",
                "memory": "1Gi"
            }
        },
        "pvc": {
            "name": "a1b2c3d4e5f6g7h8-main-pvc",
            "size": "2048Mi",
            "mount_path": "/var/lib/mysql",
            "storage_class": "standard",
            "phase": "Bound"
        }
    }
}
```

---

## 4. CloudDB 삭제 (Delete)

### Request (Client → CloudDB)

```json
DELETE /clouddb/{cloudDbId}?project_id={project_id}
```

### Response (CloudDB → Client)

**Status: 200 OK**

```json
{
    "message": "CloudDB 인스턴스가 삭제되었습니다.",
    "data": {
        "cloud_db_id": "a1b2c3d4e5f6g7h8",
        "namespace": "proj_123",
        "deleted": true
    }
}
```

### Error Responses

| Status | Condition |
|--------|-----------|
| 404 Not Found | 존재하지 않는 DB 인스턴스 |
| 409 Conflict | 삭제 중이거나 잠겨있는 상태 |

---

## 5. SQL 실행 API ⚠️ SECURITY CRITICAL

### Request (Client → CloudDB)

```json
POST /clouddb/{cloudDbId}/sql?project_id={project_id}

{
    "sql": "SELECT * FROM users WHERE id = 1;"
}
```

**파라미터:**

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| project_id | Query | Yes | 프로젝트 ID |
| cloudDbId | Path | Yes | CloudDB 인스턴스 ID |

### ⚠️ 보안 취약점 및 완화措施

**취약점 유형:**

1. **SQL Injection**: 사용자 입력directly SQL에 삽입
2. **데이터 유출**: `DROP DATABASE`, `DELETE FROM` 등 destructive queries
3. **정보 탈취**: `SHOW DATABASES`, `SELECT * FROM mysql.user` 등 민감 정보 접근
4. **서비스 방해**: 무한 루프나 heavy queries로 DB 부하

**Implemented Mitigations:**

1. **화이트리스트 기반 검증**
   - 허용된 SQL 문: `SELECT`, `INSERT`, `UPDATE`, `DELETE`
   - 금지 키워드: `DROP`, `CREATE`, `ALTER`, `TRUNCATE`, `GRANT`, `REVOKE`, `EXECUTE`, `EXEC`

2. **테이블/컬럼 블랙리스트**
   - 시스템 DB 접근 차단: `mysql`, `information_schema`, `performance_schema`, `sys`

3. **실행 시간 제한**
   - Query timeout: 30초

4. **결과 집합 제한**
   - 최대 행 수: 1000행

5. **로깅 및 모니터링**
   - 모든 SQL 실행 요청 로깅
   - 의심스러운 쿼리 패턴 탐지

### Validation Rules

```java
// 1. 허용된 문장 유형만 실행
ALLOWED_STATEMENTS = ["SELECT", "INSERT", "UPDATE", "DELETE"]

// 2. 위험한 키워드 필터링
BLOCKED_KEYWORDS = [
    "DROP", "CREATE", "ALTER", "TRUNCATE",
    "GRANT", "REVOKE", "EXECUTE", "EXEC",
    "INFORMATION_SCHEMA", "MYSQL", "PERFORMANCE_SCHEMA", "SYS",
    "LOAD_FILE", "INTO OUTFILE", "INTO DUMPFILE"
]

// 3. SQL 구조 검증
- 세미콜론(;) 이후 추가 SQL 차단
- 주석(--, /* */) 제거 후 검증
- UNION, JOIN 등 복잡한 쿼리 제한 가능
```

### Response

**Status: 200 OK**

```json
{
    "message": "SQL 실행 성공",
    "data": {
        "columns": ["id", "name", "email"],
        "rows": [
            [1, "John", "john@example.com"],
            [2, "Jane", "jane@example.com"]
        ],
        "affected_rows": 0,
        "execution_time_ms": 15
    }
}
```

**Status: 400 Bad Request (유효하지 않은 SQL)**

```json
{
    "message": "허용되지 않는 SQL 문입니다.",
    "data": null
}
```

---

## 6. Domain Layer Structure

```
src/main/java/madp/clouddb/
├── ClouddbApplication.java
├── domain/
│   ├── application/
│   │   └── service/
│   │       ├── CloudDbService.java
│   │       └── SqlExecutionService.java
│   ├── domain/
│   │   ├── entity/
│   │   │   └── CloudDbEntity.java
│   │   ├── enums/
│   │   │   ├── CloudDbStatus.java
│   │   │   └── CloudDbType.java
│   │   └── repository/
│   │       └── CloudDbRepository.java
│   ├── infrastructure/
│   │   └── client/
│   │       ├── ResourceServerClient.java
│   │       ├── request/
│   │       │   ├── CreateCloudDbRequestDto.java
│   │       │   ├── UpdateCloudDbRequestDto.java
│   │       │   └── SqlExecuteRequestDto.java
│   │       └── response/
│   │           ├── CloudDbResponseDto.java
│   │           ├── CloudDbUpdateResponseDto.java
│   │           ├── CloudDbDeleteResponseDto.java
│   │           └── SqlExecuteResponseDto.java
│   └── presentation/
│       ├── controller/
│       │   └── CloudDbController.java
│       └── dto/
│           ├── request/
│           │   ├── CreateCloudDbRequestDto.java
│           │   ├── UpdateCloudDbRequestDto.java
│           │   └── SqlExecuteRequestDto.java
│           └── response/
│               └── ApiResponseDto.java
└── global/
    ├── annotation/
    │   └── Trace.java
    ├── aspect/
    │   └── LoggingAspect.java
    ├── configuration/
    ├── entity/
    │   └── BaseEntity.java
    ├── enums/
    │   └── Role.java
    ├── exception/
    │   ├── CloudDbException.java
    │   ├── CloudDbNotFoundException.java
    │   ├── CloudDbConflictException.java
    │   ├── InvalidSqlException.java
    │   ├── SqlExecutionException.java
    │   └── GlobalExceptionHandler.java
    ├── filter/
    ├── infrastructure/
    │   ├── feign/
    │   └── internal/
    ├── properties/
    └── response/
```

---

## 7. Entity Design

```java
@Entity
@Table(name = "cloud_db",
    uniqueConstraints = @UniqueConstraint(columnNames = {"project_id", "cloud_db_id"}))
public class CloudDbEntity extends BaseEntity {

    @Column(name = "project_id", nullable = false)
    private String projectId;

    @Column(name = "cloud_db_id", nullable = false, unique = true)
    private String cloudDbId;  // 서버 생성 ID (16자 해시)

    @Column(name = "name", nullable = false)
    private String name;  // K8s 리소스 이름 (cloud_db_id와 동일)

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private CloudDbType type;  // MYSQL

    @Column(name = "namespace", nullable = false)
    private String namespace;

    @Column(name = "replicas", nullable = false)
    private Integer replicas;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private CloudDbStatus status;

    @Column(name = "resource_version")
    private String resourceVersion;  // K8s resource version for optimistic locking
}

public enum CloudDbType {
    MYSQL
}

public enum CloudDbStatus {
    PENDING,
    CREATING,
    RUNNING,
    UPDATING,
    DELETING,
    ERROR
}
```

---

## 8. Exception Design

```java
// 404 - 존재하지 않음
public class CloudDbNotFoundException extends CloudDbException {
    public CloudDbNotFoundException(String cloudDbId) {
        super("CloudDB 인스턴스를 찾을 수 없습니다: " + cloudDbId, HttpStatus.NOT_FOUND);
    }
}

// 409 - 이미 존재
public class CloudDbConflictException extends CloudDbException {
    public CloudDbConflictException(String cloudDbId) {
        super("이미 존재하는 CloudDB 인스턴스입니다: " + cloudDbId, HttpStatus.CONFLICT);
    }
}

// 400 - 유효하지 않은 SQL
public class InvalidSqlException extends CloudDbException {
    public InvalidSqlException(String reason) {
        super("SQL 검증 실패: " + reason, HttpStatus.BAD_REQUEST);
    }
}

// 502 - SQL 실행 실패
public class SqlExecutionException extends CloudDbException {
    public SqlExecutionException(String reason) {
        super("SQL 실행 실패: " + reason, HttpStatus.BAD_GATEWAY);
    }
}

// 기본 예외
public class CloudDbException extends MadpBusinessException {
    public CloudDbException(String message, HttpStatus status) {
        super(message, status);
    }
}
```

---

## 9. SQL Validator Design

```java
@Component
public class SqlValidator {

    private static final Set<String> ALLOWED_STATEMENTS = Set.of(
        "SELECT", "INSERT", "UPDATE", "DELETE"
    );

    private static final Set<String> BLOCKED_KEYWORDS = Set.of(
        "DROP", "CREATE", "ALTER", "TRUNCATE",
        "GRANT", "REVOKE", "EXECUTE", "EXEC",
        "INTO OUTFILE", "INTO DUMPFILE", "LOAD_FILE",
        "INFORMATION_SCHEMA", "PERFORMANCE_SCHEMA", "SYS"
    );

    private static final Pattern SEMICOLON_PATTERN = Pattern.compile(";");
    private static final Pattern COMMENT_PATTERN = Pattern.compile("(--.*$)|(/\\*.*?\\*/)",
        Pattern.MULTILINE | Pattern.DOTALL);

    public void validate(String sql) {
        // 1. 세미콜론 이후 내용 제거 (다중 쿼리 방지)
        // 2. 주석 제거
        // 3. 공백 정규화
        // 4. SQL 유형 확인
        // 5. 금지 키워드 검사
        // 6. 위험한 패턴 검사 (UNION, etc.)
    }
}
```

---

## 10. CloudDb ID Generator

```java
@Component
public class CloudDbIdGenerator {

    private static final String BASE62_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";

    public String generate(String projectId) {
        String input = projectId + ":" + System.currentTimeMillis() + ":" + UUID.randomUUID();
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes());
        return base62Encode(hash).substring(0, 16).toLowerCase();
    }

    private String base62Encode(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        int value = 0;
        int bits = 0;
        for (byte b : bytes) {
            value = (value << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 6) {
                bits -= 6;
                sb.append(BASE62_CHARS.charAt((value >> bits) & 0x3F));
            }
        }
        if (bits > 0) {
            sb.append(BASE62_CHARS.charAt((value << (6 - bits)) & 0x3F));
        }
        return sb.toString();
    }
}
```

---

## 11. Configurations Required

### application.yml

```yaml
resource-server:
  url: ${RESOURCE_SERVER_URL:http://localhost:8081}

clouddb:
  sql:
    timeout-seconds: 30
    max-rows: 1000
```

---

## 12. Open Questions - Resolved

| Item | Resolution |
|------|----------|
| Auto-scaling | 미지원 (수동 replicas 변경만) |
| 백업/복원 | ResourceServer 담당 |
| 모니터링 | 미지원 |
| 이벤트 로그 | 미지원 |
| Connection Pool | ResourceServer 담당 |
| 초기 스키마 | 빈 DB로 생성 (madp 스키마 자동 선택) |
| DB 이름 | `madp` 고정 |
| 인스턴스 name | 서버 자동 생성 (SHA-256 해시 → base62) |
