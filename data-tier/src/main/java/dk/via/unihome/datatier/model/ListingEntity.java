package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

// Column names come from the field names: landlordId -> landlord_id, postalCode -> postal_code
@Entity
@Table(name = "listing", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class ListingEntity {

  // The default would be "id", so the real column name is needed here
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
  private String listingType; // APARTMENT or BUILDING
  private String status; // AVAILABLE, RENTED (nothing in it is free) or WITHDRAWN (old deleted listings)

  // Saving a listing also saves its units (and their periods).
  // EAGER loads the units together with the listing, so they can be read after the repository call.
  // A Set (not a List) lets Hibernate load two levels of collections eagerly.
  @OneToMany(mappedBy = "listing", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
  @OrderBy("id")
  private Set<UnitEntity> units = new LinkedHashSet<>();

  public void addUnit(UnitEntity unit) {
    unit.setListing(this);
    units.add(unit);
  }
}
