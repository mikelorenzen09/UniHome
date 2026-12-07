namespace Presentation.Models;

public record RentOption(int UnitId, int PeriodId, List<string> ApartmentNumbers);

public record RentRequest(int PeriodId, string ApartmentNumber, bool ContractAccepted);

public record Lease(int Id, int PeriodId, string ApartmentNumber, string StartDate, string EndDate,
    decimal MonthlyRent, decimal FixedUtilities, decimal MonthlyTotal, decimal Deposit, decimal PaidNow,
    string ContractText);

// an apartment that is rented in this rental period ("" when it has no number)
public record RentedApartment(int PeriodId, string ApartmentNumber, string TenantName);

// Status: PAID, OVERDUE, DUE or NOT_DUE_YET
public record Payment(int Id, string PeriodStart, string PeriodEnd, string DueDate, decimal Rent,
    decimal Utilities, decimal Deposit, decimal Total, string Status, string PaidAt);

// NextPayment is null when every month of the lease is paid
public record LeasePayments(List<Payment> Payments, Payment? NextPayment);

public record PayRequest(bool Confirmed);
