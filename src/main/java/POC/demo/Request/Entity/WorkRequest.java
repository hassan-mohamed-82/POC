package POC.demo.Request.Entity;

import POC.demo.common.Enums.RequestStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "request")
@Getter
@Setter
@NoArgsConstructor
public class WorkRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_type_id", nullable = false)
    private Long requestTypeId;

    @Column(name = "requester_id", nullable = false)
    private Long requesterId;

    // القيم اللي اليوزر ملاها للحقول المعرّفة على النوع، مثلا {"from_date":"2026-12-20","reason":"Trip"}
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "field_values", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> fieldValues;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;
}