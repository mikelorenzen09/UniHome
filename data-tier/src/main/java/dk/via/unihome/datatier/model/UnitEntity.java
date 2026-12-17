package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * One apartment type in a listing. The rental periods cascade and are loaded eagerly.
 * apartmentNumbers is a comma-separated list with one number per apartment of this type,
 * and rent, utilities and deposit are in DKK.
 */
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

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "listing_id")
  private ListingEntity listing;

  private String name;
  private Integer size;
  private boolean furnished;
  private BigDecimal monthlyRent;
  private BigDecimal fixedUtilities;
  private BigDecimal deposit;
  private String status;
  private Integer numberOfRooms;
  private Integer quantity;
  private String apartmentNumbers;

  @OneToMany(mappedBy = "unit", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @OrderBy("startDate")
  private Set<RentalPeriodEntity> periods = new LinkedHashSet<>();

  public void addPeriod(RentalPeriodEntity period) {
    period.setUnit(this);
    periods.add(period);
  }
}
