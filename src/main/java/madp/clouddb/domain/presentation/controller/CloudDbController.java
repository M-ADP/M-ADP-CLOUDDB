package madp.clouddb.domain.presentation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import madp.clouddb.domain.application.service.CloudDbService;
import madp.clouddb.domain.application.service.SqlExecutionService;
import madp.clouddb.domain.infrastructure.client.response.CloudDbCreateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.SqlExecuteResponseDto;
import madp.clouddb.domain.presentation.dto.request.CreateCloudDbRequestDto;
import madp.clouddb.domain.presentation.dto.request.SqlExecuteRequestDto;
import madp.clouddb.domain.presentation.dto.request.UpdateCloudDbRequestDto;
import madp.clouddb.global.presentation.dto.response.ApiResponseDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequestMapping("/clouddb")
@RequiredArgsConstructor
public class CloudDbController {
    private final CloudDbService cloudDbService;
    private final SqlExecutionService sqlExecutionService;

    @PostMapping
    public ResponseEntity<ApiResponseDto<CloudDbCreateResponseDto>> createCloudDb(
        @Valid @RequestBody CreateCloudDbRequestDto request
    ) {
        CloudDbCreateResponseDto response = cloudDbService.createCloudDb(request);
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(ApiResponseDto.of("CloudDB 인스턴스가 생성되었습니다.", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponseDto<List<CloudDbCreateResponseDto>>> getCloudDbs(
        @RequestParam("project_id") String projectId
    ) {
        List<CloudDbCreateResponseDto> response = cloudDbService.getCloudDbs(projectId);
        return ResponseEntity.ok(
            ApiResponseDto.of("CloudDB 목록 조회 성공", response)
        );
    }

    @GetMapping("/{cloudDbId}")
    public ResponseEntity<ApiResponseDto<CloudDbCreateResponseDto>> getCloudDb(
        @PathVariable("cloudDbId") String cloudDbId,
        @RequestParam("project_id") String projectId
    ) {
        CloudDbCreateResponseDto response = cloudDbService.getCloudDb(cloudDbId, projectId);
        return ResponseEntity.ok(
            ApiResponseDto.of("CloudDB 상세 조회 성공", response)
        );
    }

    @PatchMapping("/{cloudDbId}")
    public ResponseEntity<Void> updateCloudDb(
        @PathVariable("cloudDbId") String cloudDbId,
        @RequestParam("project_id") String projectId,
        @Valid @RequestBody UpdateCloudDbRequestDto request
    ) {
        cloudDbService.updateCloudDb(cloudDbId, projectId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{cloudDbId}")
    public ResponseEntity<Void> deleteCloudDb(
        @PathVariable("cloudDbId") String cloudDbId,
        @RequestParam("project_id") String projectId
    ) {
        cloudDbService.deleteCloudDb(cloudDbId, projectId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{cloudDbId}/sql")
    public ResponseEntity<ApiResponseDto<SqlExecuteResponseDto>> executeSql(
        @PathVariable("cloudDbId") String cloudDbId,
        @RequestParam("project_id") String projectId,
        @Valid @RequestBody SqlExecuteRequestDto request
    ) {
        SqlExecuteResponseDto response = sqlExecutionService.executeSql(
            cloudDbId, projectId, request.sql()
        );
        return ResponseEntity.ok(
            ApiResponseDto.of("SQL 실행 성공", response)
        );
    }
}
