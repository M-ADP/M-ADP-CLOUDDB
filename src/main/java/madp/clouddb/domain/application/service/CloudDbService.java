package madp.clouddb.domain.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import madp.clouddb.domain.domain.entity.CloudDbEntity;
import madp.clouddb.domain.domain.enums.CloudDbStatus;
import madp.clouddb.domain.domain.enums.CloudDbType;
import madp.clouddb.domain.domain.repository.CloudDbRepository;
import madp.clouddb.domain.exception.CloudDbConflictException;
import madp.clouddb.domain.exception.CloudDbNotFoundException;
import madp.clouddb.domain.infrastructure.client.ResourceServerClient;
import madp.clouddb.domain.infrastructure.client.request.InfraCreateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.request.InfraUpdateCloudDbRequestDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbCreateResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbDeleteResponseDto;
import madp.clouddb.domain.infrastructure.client.response.CloudDbUpdateResponseDto;
import madp.clouddb.domain.presentation.dto.request.CreateCloudDbRequestDto;
import madp.clouddb.domain.presentation.dto.request.UpdateCloudDbRequestDto;
import madp.clouddb.global.presentation.dto.response.ApiResponseDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudDbService {
    private final CloudDbRepository cloudDbRepository;
    private final ResourceServerClient resourceServerClient;
    private final CloudDbIdGenerator cloudDbIdGenerator;

    @Transactional
    public CloudDbCreateResponseDto createCloudDb(CreateCloudDbRequestDto dto) {
        log.info("[createCloudDb] 요청 - projectId={}, replicas={}, type={}",
            dto.projectId(), dto.replicas(), dto.type());

        String cloudDbId = cloudDbIdGenerator.generate(dto.projectId());
        log.info("[createCloudDb] 인스턴스 ID 생성 - cloudDbId={}", cloudDbId);

        if (cloudDbRepository.existsByCloudDbId(cloudDbId)) {
            throw new CloudDbConflictException(cloudDbId);
        }

        InfraCreateCloudDbRequestDto request = buildCreateRequest(dto, cloudDbId);
        ApiResponseDto<CloudDbCreateResponseDto> response = resourceServerClient.createDatabase(request);

        CloudDbEntity entity = CloudDbEntity.builder()
            .projectId(dto.projectId())
            .cloudDbId(cloudDbId)
            .type(CloudDbType.MYSQL)
            .namespace(dto.projectId())
            .replicas(dto.replicas())
            .status(CloudDbStatus.CREATING)
            .build();

        cloudDbRepository.save(entity);
        log.info("[createCloudDb] 완료 - cloudDbId={}", cloudDbId);

        return response.data();
    }

    private InfraCreateCloudDbRequestDto buildCreateRequest(CreateCloudDbRequestDto dto, String cloudDbId) {
        List<InfraCreateCloudDbRequestDto.ContainerDto> containers = dto.containers().stream()
            .map(c -> InfraCreateCloudDbRequestDto.ContainerDto.builder()
                .name(c.name())
                .disk(InfraCreateCloudDbRequestDto.DiskDto.builder().size(c.disk().size()).build())
                .resources(InfraCreateCloudDbRequestDto.ResourcesDto.builder()
                    .limits(InfraCreateCloudDbRequestDto.ResourceLimitDto.builder()
                        .cpu(c.resources().limits().cpu())
                        .memory(c.resources().limits().memory())
                        .build())
                    .requests(InfraCreateCloudDbRequestDto.ResourceLimitDto.builder()
                        .cpu(c.resources().requests().cpu())
                        .memory(c.resources().requests().memory())
                        .build())
                    .build())
                .build())
            .toList();

        return InfraCreateCloudDbRequestDto.builder()
            .name(cloudDbId)
            .namespace(dto.projectId())
            .replicas(dto.replicas())
            .type(dto.type())
            .containers(containers)
            .build();
    }

    @Transactional(readOnly = true)
    public List<CloudDbCreateResponseDto> getCloudDbs(String projectId) {
        log.info("[getCloudDbs] 요청 - projectId={}", projectId);

        ApiResponseDto<Object> response = resourceServerClient.getDatabases(projectId);
        log.info("[getCloudDbs] 완료 - projectId={}", projectId);

        return List.of();
    }

    @Transactional(readOnly = true)
    public CloudDbCreateResponseDto getCloudDb(String cloudDbId, String projectId) {
        log.info("[getCloudDb] 요청 - cloudDbId={}, projectId={}", cloudDbId, projectId);

        CloudDbEntity entity = cloudDbRepository.findByCloudDbIdAndProjectId(cloudDbId, projectId)
            .orElseThrow(() -> new CloudDbNotFoundException(cloudDbId));

        ApiResponseDto<Object> response = resourceServerClient.getDatabase(cloudDbId, projectId);
        log.info("[getCloudDb] 완료 - cloudDbId={}", cloudDbId);

        return CloudDbCreateResponseDto.builder()
            .message("CloudDB 상세 조회 성공")
            .data(CloudDbCreateResponseDto.DataDto.builder()
                .name(entity.getCloudDbId())
                .namespace(entity.getNamespace())
                .replicas(entity.getReplicas())
                .build())
            .build();
    }

    @Transactional
    public CloudDbUpdateResponseDto updateCloudDb(String cloudDbId, String projectId, UpdateCloudDbRequestDto dto) {
        log.info("[updateCloudDb] 요청 - cloudDbId={}, projectId={}", cloudDbId, projectId);

        CloudDbEntity entity = cloudDbRepository.findByCloudDbIdAndProjectId(cloudDbId, projectId)
            .orElseThrow(() -> new CloudDbNotFoundException(cloudDbId));

        InfraUpdateCloudDbRequestDto request = InfraUpdateCloudDbRequestDto.builder()
            .containerName(dto.containerName())
            .replicas(dto.replicas())
            .limits(dto.limits() != null ? InfraUpdateCloudDbRequestDto.LimitsDto.builder()
                .cpu(dto.limits().cpu())
                .memory(dto.limits().memory())
                .build() : null)
            .disk(dto.disk() != null ? InfraUpdateCloudDbRequestDto.DiskDto.builder()
                .size(dto.disk().size())
                .build() : null)
            .build();

        ApiResponseDto<CloudDbUpdateResponseDto> response = resourceServerClient.updateDatabase(
            cloudDbId, projectId, request
        );

        entity.updateStatus(CloudDbStatus.UPDATING);
        if (dto.replicas() != null) {
            entity.updateReplicas(dto.replicas());
        }
        cloudDbRepository.save(entity);

        log.info("[updateCloudDb] 완료 - cloudDbId={}", cloudDbId);
        return response.data();
    }

    @Transactional
    public CloudDbDeleteResponseDto deleteCloudDb(String cloudDbId, String projectId) {
        log.info("[deleteCloudDb] 요청 - cloudDbId={}, projectId={}", cloudDbId, projectId);

        CloudDbEntity entity = cloudDbRepository.findByCloudDbIdAndProjectId(cloudDbId, projectId)
            .orElseThrow(() -> new CloudDbNotFoundException(cloudDbId));

        ApiResponseDto<CloudDbDeleteResponseDto> response = resourceServerClient.deleteDatabase(
            cloudDbId, projectId
        );

        entity.updateStatus(CloudDbStatus.DELETING);
        cloudDbRepository.save(entity);

        cloudDbRepository.delete(entity);
        log.info("[deleteCloudDb] 완료 - cloudDbId={}", cloudDbId);

        return response.data();
    }
}
