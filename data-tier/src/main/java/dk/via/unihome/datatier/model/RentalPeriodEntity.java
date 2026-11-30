package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

// A period in which a unit is offered for rent
@Entity
@Table(name = "rental_period", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class RentalPeriodEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "period_id")
  private Integer id;

  // The default would be "unit_unit_id", so the real column name is needed here
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "unit_id")
  private UnitEntity unit;

  private LocalDate startDate;
  private LocalDate endDate;
  private String status; // OFFERED or WITHDRAWN
}
