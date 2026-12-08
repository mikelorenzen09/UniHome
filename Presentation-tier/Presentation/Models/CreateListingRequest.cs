using System.Globalization;
using System.Text.Json.Serialization;

namespace Presentation.Models;

// form for the 'Create listing' page, sent as JSON to POST api/listings.
// No landlord id: ListingService sends the signed-in user as the X-User-Id header.
public class CreateListingRequest
{
    public string Type { get; set; } = "APARTMENT";
    public string Title { get; set; } = "";
    public string Description { get; set; } = "";
    public string Street { get; set; } = "";
    public string PostalCode { get; set; } = "";
    public string City { get; set; } = "";
    public string Country { get; set; } = "Denmark";
    public string UniversityName { get; set; } = "";
    public decimal? UniversityDistanceKm { get; set; }
    public List<UnitDraft> Units { get; set; } = [new()];
}

// the standalone apartment, or one apartment type in a building ("Quantity" identical apartments)
public class UnitDraft
{
    // null when creating; when editing, the existing apartment type (null = a new one)
    public int? Id { get; set; }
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
    // null when creating; when editing, the existing rental period (null = a new one)
    public int? Id { get; set; }
    public DateOnly? StartDate { get; set; }
    public DateOnly? EndDate { get; set; }
}

public record FieldError(string Field, string Message);

// the edit form starts from the listing as it is now, keeping the ids so the server knows what changed
public static class ListingDrafts
{
    public static CreateListingRequest FromListing(Listing listing) => new()
    {
        Type = listing.Type,
        Title = listing.Title,
        Description = listing.Description,
        Street = listing.Street,
        PostalCode = listing.PostalCode,
        City = listing.City,
        UniversityName = listing.UniversityName,
        UniversityDistanceKm = listing.UniversityDistanceKm,
        Units = listing.Units.Select(unit => new UnitDraft
        {
            Id = unit.Id,
            Name = unit.Name,
            SizeM2 = unit.SizeM2,
            Furnished = unit.Furnished,
            NumberOfRooms = unit.NumberOfRooms,
            MonthlyRent = unit.MonthlyRent,
            FixedUtilities = unit.FixedUtilities,
            Deposit = unit.Deposit,
            Quantity = unit.Quantity,
            ApartmentNumbersText = string.Join(", ", unit.ApartmentNumbers),
            Periods = unit.Periods.Select(period => new PeriodDraft
            {
                Id = period.Id,
                StartDate = DateOnly.TryParseExact(period.StartDate, "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out var start) ? start : null,
                EndDate = DateOnly.TryParseExact(period.EndDate, "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out var end) ? end : null
            }).ToList()
        }).ToList()
    };
}

// what happened when the listing was submitted (FR06 step 6 and ALT*1-3)
// also used for editing a listing: Published = the changes were saved
public abstract record CreateListingResult
{
    public sealed record Published(Listing Listing) : CreateListingResult;
    public sealed record Invalid(string Message, List<FieldError> Errors) : CreateListingResult;
    public sealed record Refused(string Message) : CreateListingResult;
    public sealed record NotConfirmed : CreateListingResult;
}
