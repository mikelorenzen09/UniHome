using System.Text.Json.Serialization;

namespace Presentation.Models;

// form for the 'Create listing' page, sent as JSON to POST api/listings
public class CreateListingRequest
{
    public int? LandlordId { get; set; }
    public string Type { get; set; } = "APARTMENT";
    public string Title { get; set; } = "";
    public string Description { get; set; } = "";
    public string Street { get; set; } = "";
    public string PostalCode { get; set; } = "";
    public string City { get; set; } = "";
    public string Country { get; set; } = "Denmark";
    public List<UnitDraft> Units { get; set; } = [new()];
}

// the standalone apartment, or one apartment type in a building ("Quantity" identical apartments)
public class UnitDraft
{
    public string Name { get; set; } = "";
    public int? SizeM2 { get; set; }
    public bool Furnished { get; set; }
    public int? NumberOfRooms { get; set; }
    public decimal? MonthlyRent { get; set; }
    public decimal? FixedUtilities { get; set; }
    public decimal? Deposit { get; set; }
    public int? Quantity { get; set; } = 1;
    public List<string> ApartmentNumbers { get; set; } = [];
    public List<PeriodDraft> Periods { get; set; } = [new()];

    // what the landlord types, e.g. "1, 2, 3"; turned into ApartmentNumbers before sending
    [JsonIgnore]
    public string ApartmentNumbersText { get; set; } = "";
}

// sent as "YYYY-MM-DD"; the end date is exclusive
public class PeriodDraft
{
    public DateOnly? StartDate { get; set; }
    public DateOnly? EndDate { get; set; }
}

public record FieldError(string Field, string Message);

// what happened when the listing was submitted (FR06 step 6 and ALT*1-3)
public abstract record CreateListingResult
{
    public sealed record Published(Listing Listing) : CreateListingResult;
    public sealed record Invalid(string Message, List<FieldError> Errors) : CreateListingResult;
    public sealed record Refused(string Message) : CreateListingResult;
    public sealed record NotConfirmed : CreateListingResult;
}
