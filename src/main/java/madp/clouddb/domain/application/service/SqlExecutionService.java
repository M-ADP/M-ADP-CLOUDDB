package madp.clouddb.domain.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import madp.clouddb.domain.domain.entity.CloudDbEntity;
import madp.clouddb.domain.domain.repository.CloudDbRepository;
import madp.clouddb.domain.exception.CloudDbNotFoundException;
import madp.clouddb.domain.exception.SqlExecutionException;
import madp.clouddb.domain.infrastructure.client.ResourceServerClient;
import madp.clouddb.domain.infrastructure.client.request.InfraSqlExecuteRequestDto;
import madp.clouddb.domain.infrastructure.client.response.SqlExecuteResponseDto;
import madp.clouddb.global.presentation.dto.response.ApiResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SqlExecutionService {
    private final CloudDbRepository cloudDbRepository;
    private final ResourceServerClient resourceServerClient;
    private final SqlValidator sqlValidator;

    @Transactional(readOnly = true)
    public SqlExecuteResponseDto executeSql(String cloudDbId, String projectId, String sql) {
        log.info("[executeSql] 요청 - cloudDbId={}, projectId={}, sql={}",
            cloudDbId, projectId, maskSql(sql));

        CloudDbEntity entity = cloudDbRepository.findByCloudDbIdAndProjectId(cloudDbId, projectId)
            .orElseThrow(() -> new CloudDbNotFoundException(cloudDbId));

        sqlValidator.validate(sql);

        InfraSqlExecuteRequestDto request = InfraSqlExecuteRequestDto.builder()
            .sql(sql)
            .database("madp")
            .build();

        try {
            @SuppressWarnings("unchecked")
            ApiResponseDto<SqlExecuteResponseDto> response =
                (ApiResponseDto<SqlExecuteResponseDto>) resourceServerClient.executeSql(
                    cloudDbId, projectId, request
                );

            log.info("[executeSql] 완료 - cloudDbId={}, executionTimeMs={}",
                cloudDbId, response.data().data().executionTimeMs());

            return response.data();
        } catch (Exception e) {
            log.error("[executeSql] 실패 - cloudDbId={}, error={}", cloudDbId, e.getMessage());
            throw new SqlExecutionException(e.getMessage());
        }
    }

    private String maskSql(String sql) {
        if (sql == null) return null;
        if (sql.length() <= 50) return sql;
        return sql.substring(0, 50) + "...";
    }
}
