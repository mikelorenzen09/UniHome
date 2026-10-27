using System.ComponentModel.DataAnnotations;

namespace Presentation.Models;

// form for the 'Create listing' page
public class CreateListingRequest
{
    [Required(ErrorMessage = "Name is required")]
    [StringLength(120, ErrorMessage = "Name can be at most 120 characters")]
    public string Name { get; set; } = "";

    [Required(ErrorMessage = "Description is required")]
    public string Description { get; set; } = "";
}
