package dk.via.unihome.datatier.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "listing_image", schema = "unihome_eer")
@Getter
@Setter
@NoArgsConstructor
public class ListingImageEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "image_id")
  private Integer id;

  private Integer listingId;
  private String contentType;
  private byte[] data;

  @Column(name = "is_main")
  private boolean main;
}
