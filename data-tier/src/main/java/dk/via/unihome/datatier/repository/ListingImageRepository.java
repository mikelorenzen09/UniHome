package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingImageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ListingImageRepository extends JpaRepository<ListingImageEntity, Integer> {

  @Query("select i.id from ListingImageEntity i where i.listingId = :listingId order by i.main desc, i.id")
  List<Integer> findImageIds(Integer listingId);

  @Query("select i.id from ListingImageEntity i where i.listingId = :listingId and i.main = true")
  List<Integer> findMainImageIds(Integer listingId);

  Optional<ListingImageEntity> findByIdAndListingId(Integer id, Integer listingId);

  @Modifying
  @Query("update ListingImageEntity i set i.main = false where i.listingId = :listingId")
  void clearMain(Integer listingId);
}
