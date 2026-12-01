using System.ComponentModel.DataAnnotations;

namespace Presentation.Models;

public record BuildingAnnouncement(int Id, int ListingId, string Title, string Message, DateTimeOffset CreatedAt,
    string? BuildingTitle = null);

public sealed class BuildingAnnouncementDraft
{
    [Required(ErrorMessage = "Choose a building.")]
    public int? ListingId { get; set; }

    [Required(ErrorMessage = "Enter a title.")]
    [StringLength(255, ErrorMessage = "Use 255 characters or fewer for the title.")]
    public string Title { get; set; } = "";

    [Required(ErrorMessage = "Enter a message.")]
    [StringLength(4000, ErrorMessage = "Use 4,000 characters or fewer for the message.")]
    public string Message { get; set; } = "";
}
