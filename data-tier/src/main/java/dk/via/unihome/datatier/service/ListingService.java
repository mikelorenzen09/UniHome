package dk.via.unihome.datatier.service;

import org.springframework.stereotype.Service;

import dk.via.unihome.datatier.model.ListingRecord;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ListingService {

  private final Map<String, ListingRecord> listingMap = new ConcurrentHashMap<>();


  public ListingRecord createListing(String name, String description) {
    var id = UUID.randomUUID().toString();
    var listing = new ListingRecord(id, name, description);
    listingMap.put(id, listing);
    return listing;
  }

  public List<ListingRecord> getListings() {
    return List.copyOf(listingMap.values());
  }

  public ListingRecord getListingById(String id) {
    return listingMap.get(id);
  }
}
