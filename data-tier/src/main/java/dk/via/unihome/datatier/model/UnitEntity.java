package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

// A rentable unit: the whole apartment, or one room in a building
@Entity
@Table(name = "unit", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class UnitEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "unit_id")
  private Integer id;

  // The default would be "listing_listing_id", so the real column name is needed here
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "listing_id")
  private ListingEntity listing;

  private String name;
  private Integer size;
  private boolean furnished;
  private BigDecimal monthlyRent; // DKK
  private BigDecimal fixedUtilities; // DKK
  private BigDecimal deposit; // DKK
  private String status; // PUBLISHED or WITHDRAWN
  private Integer numberOfRooms;
  private Integer quantity; // how many identical apartments
  private String apartmentNumbers; // e.g. "1, 2, 3, 4"

  @OneToMany(mappedBy = "unit", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @OrderBy("startDate")
  private Set<RentalPeriodEntity> periods = new LinkedHashSet<>();

  public void addPeriod(RentalPeriodEntity period) {
    period.setUnit(this);
    periods.add(period);
  }
}
