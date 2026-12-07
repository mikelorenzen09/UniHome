package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "lease", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class LeaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "lease_id")
  private Integer id;

  private Integer periodId;
  private Integer tenantId;
  private String apartmentNumber;
  private LocalDate startDate;
  private LocalDate endDate;
  private LocalDate originalEndDate;
  private BigDecimal monthlyRent;
  private BigDecimal fixedUtilities;
  private BigDecimal deposit;
  private String contractText;
  private OffsetDateTime acceptedAt;
  private OffsetDateTime depositRefundedAt;
  private LocalDate cancellationNoticeDate;
}
