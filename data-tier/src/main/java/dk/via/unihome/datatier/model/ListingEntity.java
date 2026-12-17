package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.Set;

/** A listing owned by a landlord. Saving it cascades to its units, which are loaded eagerly. */
@Entity
@Table(name = "listing", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class ListingEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "listing_id")
  private Integer id;

  private Integer landlordId;
  private String title;
  private String description;
  private String street;
  private String postalCode;
  private String city;
  private String universityName;
  private BigDecimal universityDistanceKm;
  private String listingType;
  private String status;

  @OneToMany(mappedBy = "listing", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @OrderBy("id")
  private Set<UnitEntity> units = new LinkedHashSet<>();

  public void addUnit(UnitEntity unit) {
    unit.setListing(this);
    units.add(unit);
  }
}
