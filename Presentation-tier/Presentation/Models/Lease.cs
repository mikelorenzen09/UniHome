namespace Presentation.Models;

// StartDates: apartment number -> first day it can be rented, later than the period start
// when the last tenant cancelled and moves out during the period
public record RentOption(int UnitId, int PeriodId, List<string> ApartmentNumbers,
    Dictionary<string, string> StartDates);

public record RentRequest(int PeriodId, string ApartmentNumber, bool ContractAccepted);

public record Lease(int Id, int PeriodId, string ApartmentNumber, string StartDate, string EndDate,
    decimal MonthlyRent, decimal FixedUtilities, decimal MonthlyTotal, decimal Deposit, decimal PaidNow,
    string ContractText, int ListingId, string ListingTitle, string Address, string UnitName,
    string OriginalEndDate, string CancelledOn);

public record LeaseCancellation(int LeaseId, bool BeforeStart, string EndDate, decimal Deposit, decimal Unpaid,
    decimal Refund);

// an apartment that is rented in this rental period ("" when it has no number). After a cancellation the same
// apartment can have two tenants: the one moving out (EndDate before the period end) and the next one
public record RentedApartment(int PeriodId, string ApartmentNumber, string TenantName, string StartDate,
    string EndDate);

// Status: PAID, OVERDUE, DUE or NOT_DUE_YET
public record Payment(int Id, string PeriodStart, string PeriodEnd, string DueDate, decimal Rent,
    decimal Utilities, decimal Deposit, decimal Total, string Status, string PaidAt);

// NextPayment is null when every month of the lease is paid
public record LeasePayments(List<Payment> Payments, Payment? NextPayment);

public record PayRequest(bool Confirmed);
