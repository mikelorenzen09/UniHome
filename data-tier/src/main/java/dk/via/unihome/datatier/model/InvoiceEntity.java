package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "invoice", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class InvoiceEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "invoice_id")
  private Integer id;

  private Integer leaseId;
  private LocalDate periodStart;
  private LocalDate periodEnd;
  private LocalDate dueDate;
  private BigDecimal rentAmount;
  private BigDecimal utilitiesAmount;
  private BigDecimal depositAmount;
  private OffsetDateTime paidAt;
}
