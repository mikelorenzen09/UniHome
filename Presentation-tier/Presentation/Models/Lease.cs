namespace Presentation.Models;

public record RentOption(int UnitId, int PeriodId, List<string> ApartmentNumbers);

public record RentRequest(int PeriodId, string ApartmentNumber, bool ContractAccepted);

public record Lease(int Id, int PeriodId, string ApartmentNumber, string StartDate, string EndDate,
    decimal MonthlyRent, decimal FixedUtilities, decimal Deposit, decimal PaidNow, string ContractText);
