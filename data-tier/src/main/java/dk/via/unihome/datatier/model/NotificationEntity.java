package dk.via.unihome.datatier.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;

import java.time.Instant;

@Entity
@Table(name = "notification", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class NotificationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notification_id")
    private Integer id;

    private Integer tenantId;
    private Integer unitId;
    private String content;

    @CreationTimestamp(source = SourceType.DB)
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "is_read")
    private boolean read;

    private Instant availabilityEventAt;

    public NotificationEntity(Integer tenantId, Integer unitId, String content, Instant availabilityEventAt) {
        this.tenantId = tenantId;
        this.unitId = unitId;
        this.content = content;
        this.availabilityEventAt = availabilityEventAt;
    }
}
