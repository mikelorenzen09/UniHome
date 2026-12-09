package dk.via.unihome.datatier.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeaseCancelEndDateTest {

  private static void endsOn(String expected, String cancelledOn) {
    assertEquals(LocalDate.parse(expected), LeaseService.cancelEndDate(LocalDate.parse(cancelledOn)));
  }

  @Test
  void midMonthEndsAtTheEndOfTheMonthTwoMonthsLater() {
    endsOn("2027-05-31", "2027-03-15");
  }

  @Test
  void firstAndLastDayOfAMonthGiveTheSameEnd() {
    endsOn("2027-05-31", "2027-03-01");
    endsOn("2027-05-31", "2027-03-31");
  }

  @Test
  void decemberRollsIntoTheNextYear() {
    endsOn("2028-02-29", "2027-12-31");
  }

  @Test
  void februaryHas28DaysOutsideALeapYear() {
    endsOn("2027-02-28", "2026-12-10");
  }

  @Test
  void thirtyDayMonthEndsOnThe30th() {
    endsOn("2027-06-30", "2027-04-30");
  }
}
