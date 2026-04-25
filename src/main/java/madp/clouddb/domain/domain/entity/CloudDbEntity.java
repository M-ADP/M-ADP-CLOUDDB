package madp.clouddb.domain.domain.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import madp.clouddb.domain.domain.enums.CloudDbStatus;
import madp.clouddb.domain.domain.enums.CloudDbType;
import madp.clouddb.global.entity.BaseEntity;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "cloud_db",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"project_id", "cloud_db_id"})
    }
)
public class CloudDbEntity extends BaseEntity {

    @Column(name = "project_id", nullable = false)
    private String projectId;

    @Column(name = "cloud_db_id", nullable = false, unique = true)
    private String cloudDbId;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private CloudDbType type;

    @Column(name = "namespace", nullable = false)
    private String namespace;

    @Column(name = "replicas", nullable = false)
    private Integer replicas;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private CloudDbStatus status;

    @Column(name = "resource_version")
    private String resourceVersion;

    @Builder
    public CloudDbEntity(String projectId, String cloudDbId, CloudDbType type,
                        String namespace, Integer replicas, CloudDbStatus status) {
        this.projectId = projectId;
        this.cloudDbId = cloudDbId;
        this.type = type;
        this.namespace = namespace;
        this.replicas = replicas;
        this.status = status;
        this.resourceVersion = null;
    }

    public void updateReplicas(Integer replicas) {
        this.replicas = replicas;
    }

    public void updateStatus(CloudDbStatus status) {
        this.status = status;
    }

    public void updateResourceVersion(String resourceVersion) {
        this.resourceVersion = resourceVersion;
    }
}
