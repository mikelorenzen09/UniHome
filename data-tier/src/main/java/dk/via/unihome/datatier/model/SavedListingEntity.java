package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A listing a tenant has saved. unit_id null for now
@Entity
@Table(name = "saved_listing", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class SavedListingEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "saved_id")
  private Integer id;

  private Integer tenantId;
  private Integer listingId;
  private Integer unitId;

  public SavedListingEntity(Integer tenantId, Integer listingId) {
    this.tenantId = tenantId;
    this.listingId = listingId;
  }
}
