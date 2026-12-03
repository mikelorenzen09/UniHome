namespace Presentation.Models;

// a listing as returned by the application tier (amounts in DKK)
public record Listing(int Id, int LandlordId, string Type, string Title, string Description,
    string Street, string PostalCode, string City, List<ListingUnit> Units, List<int> ImageIds, int MainImageId)
{
    public string MainImage => MainImageId > 0 ? $"listing-images/{Id}/{MainImageId}" : "images/no-photo.svg";

    public List<int> OtherImageIds => ImageIds.Where(id => id != MainImageId).ToList();
}

// one apartment type: Quantity identical apartments with these ApartmentNumbers.
// MonthlyTotal = rent + fixed utilities
public record ListingUnit(int Id, string Name, int SizeM2, bool Furnished, int? NumberOfRooms,
    decimal MonthlyRent, decimal FixedUtilities, decimal Deposit, decimal MonthlyTotal,
    int Quantity, List<string> ApartmentNumbers, List<ListingPeriod> Periods);

public record ListingPeriod(int Id, string StartDate, string EndDate);

// one page of listings from GET api/listings/page (pages start at 1)
public record ListingPage(List<Listing> Listings, int Page, int PageSize, long TotalCount, int TotalPages);

public record ListingImage(byte[] Data, string ContentType);
