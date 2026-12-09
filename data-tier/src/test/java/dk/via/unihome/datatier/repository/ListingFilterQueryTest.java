package dk.via.unihome.datatier.repository;

import dk.via.unihome.datatier.model.ListingEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "spring.grpc.server.port=0")
@Transactional
class ListingFilterQueryTest {

  private static final LocalDate START = LocalDate.of(2027, 2, 1);
  private static final LocalDate END = LocalDate.of(2028, 1, 31);
  private static final BigDecimal RENT_AND_UTILITIES = new BigDecimal("5500.00");

  @Autowired
  private ListingRepository listings;

  @Autowired
  private JdbcTemplate jdbc;

  private final String city = "Testby " + UUID.randomUUID();

  private int landlord() {
    return jdbc.queryForObject("""
        INSERT INTO unihome_eer.account(email,password,first_name,last_name,role)
        VALUES (gen_random_uuid() || '@filter-test.dk','!NO_LOGIN!','Test','Landlord','LANDLORD')
        RETURNING account_id""", Integer.class);
  }

  private int period(String unitStatus, int quantity, String periodStatus) {
    int listing = jdbc.queryForObject("""
        INSERT INTO unihome_eer.listing(landlord_id,title,description,street,postal_code,city,listing_type,status,
                                        university_name,university_distance_km)
        VALUES (?, 'Test filter listing','d','s','8700',?,'APARTMENT','AVAILABLE','VIA',1.0) RETURNING listing_id""",
        Integer.class, landlord(), city);
    int unit = jdbc.queryForObject("""
        INSERT INTO unihome_eer.unit(listing_id,name,size,furnished,monthly_rent,fixed_utilities,deposit,status,quantity)
        VALUES (?, 'Test unit',20,true,5000.00,500.00,0,?,?) RETURNING unit_id""",
        Integer.class, listing, unitStatus, quantity);
    return jdbc.queryForObject("""
        INSERT INTO unihome_eer.rental_period(unit_id,start_date,end_date,status)
        VALUES (?, ?, ?, ?) RETURNING period_id""", Integer.class, unit, START, END, periodStatus);
  }

  private int offeredPeriod(int quantity) {
    return period("PUBLISHED", quantity, "OFFERED");
  }

  private void lease(int period, LocalDate cancellationNoticeDate) {
    lease(period, cancellationNoticeDate, END);
  }

  private void lease(int period, LocalDate cancellationNoticeDate, LocalDate endDate) {
    lease(period, "", START, cancellationNoticeDate, endDate);
  }

  private void lease(int period, String apartmentNumber, LocalDate startDate, LocalDate cancellationNoticeDate,
                     LocalDate endDate) {
    int tenant = jdbc.queryForObject("""
        INSERT INTO unihome_eer.account(email,password,first_name,last_name,role)
        VALUES (gen_random_uuid() || '@filter-test.dk','!NO_LOGIN!','Test','Tenant','TENANT') RETURNING account_id""",
        Integer.class);
    jdbc.update("""
        INSERT INTO unihome_eer.lease(period_id,tenant_id,apartment_number,start_date,end_date,original_end_date,
          monthly_rent,fixed_utilities,deposit,contract_text,accepted_at,cancellation_notice_date)
        VALUES (?, ?, ?, ?, ?, ?, 5000.00, 500.00, 0, 'test', now(), ?)""",
        period, tenant, apartmentNumber, startDate, endDate, END, cancellationNoticeDate);
  }

  private List<ListingEntity> search(String city, BigDecimal maxPrice, LocalDate startBy, LocalDate endAfter) {
    return listings.findByFilter("AVAILABLE", city, maxPrice, startBy, endAfter, PageRequest.of(0, 10)).getContent();
  }

  private int found(BigDecimal maxPrice, LocalDate startBy, LocalDate endAfter) {
    return search(city, maxPrice, startBy, endAfter).size();
  }

  private int found() {
    return found(RENT_AND_UTILITIES, START, START);
  }

  @Test
  void cityWithoutListingsGivesNothing() {
    assertEquals(0, found());
  }

  @Test
  void offeredListingInBudgetIsFound() {
    offeredPeriod(1);

    assertEquals(1, found());
  }

  @Test
  void cityMatchesAnyPartIgnoringCase() {
    offeredPeriod(1);

    assertEquals(1, search(city.substring(2).toUpperCase(), RENT_AND_UTILITIES, START, START).size());
  }

  @Test
  void priceIsRentPlusUtilitiesUpToTheMaxIncluded() {
    offeredPeriod(1);

    assertEquals(1, found(RENT_AND_UTILITIES, START, START));
    assertEquals(0, found(new BigDecimal("5499.99"), START, START));
  }

  @Test
  void periodMustStartOnOrBeforeTheMoveInDate() {
    offeredPeriod(1);

    assertEquals(1, found(RENT_AND_UTILITIES, START, START));
    assertEquals(0, found(RENT_AND_UTILITIES, START.minusDays(1), START));
  }

  @Test
  void periodMustStillRunAfterTheMoveInDate() {
    offeredPeriod(1);

    assertEquals(1, found(RENT_AND_UTILITIES, START, END.minusDays(1)));
    assertEquals(0, found(RENT_AND_UTILITIES, START, END));
  }

  @Test
  void withdrawnUnitOrPeriodIsHidden() {
    period("WITHDRAWN", 1, "OFFERED");
    period("PUBLISHED", 1, "WITHDRAWN");

    assertEquals(0, found());
  }

  @Test
  void fullyLeasedUnitIsHidden() {
    lease(offeredPeriod(1), null);

    assertEquals(0, found());
  }

  @Test
  void unitWithAnApartmentLeftIsStillFound() {
    lease(offeredPeriod(2), null);

    assertEquals(1, found());
  }

  @Test
  void cancelledLeaseFreesTheApartmentWhenTheTenantMovesOut() {
    var movesOut = START.plusMonths(2);
    lease(offeredPeriod(1), START, movesOut);

    assertEquals(0, found(RENT_AND_UTILITIES, movesOut.minusDays(1), movesOut.minusDays(1)));
    assertEquals(1, found(RENT_AND_UTILITIES, movesOut, movesOut));
  }

  @Test
  void reRentedApartmentCountsOnceSoTheOtherApartmentIsStillFound() {
    var movesOut = START.plusMonths(2);
    var period = offeredPeriod(2);
    lease(period, "1", START, START, movesOut);
    lease(period, "1", movesOut, null, END);

    assertEquals(1, found(RENT_AND_UTILITIES, START, START));
    assertEquals(1, found(RENT_AND_UTILITIES, movesOut, movesOut));
  }

  @Test
  void manyMatchingListingsAreAllFound() {
    offeredPeriod(1);
    offeredPeriod(1);
    offeredPeriod(1);

    assertEquals(3, found());
  }
}
