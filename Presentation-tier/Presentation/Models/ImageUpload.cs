using Microsoft.AspNetCore.Components.Forms;

namespace Presentation.Models;

// a photo picked in the form that is not uploaded yet
public record ImageUpload(string Name, string ContentType, byte[] Data)
{
    public const long MaxSize = 2 * 1024 * 1024;

    public string Url => $"data:{ContentType};base64,{Convert.ToBase64String(Data)}";

    // null when the file is ok
    public static string? Check(IBrowserFile file)
    {
        if (file.ContentType != "image/jpeg" && file.ContentType != "image/png")
            return $"{file.Name} is not a JPEG or PNG image.";
        if (file.Size > MaxSize)
            return $"{file.Name} is bigger than 2 MB.";
        return null;
    }

    public static async Task<ImageUpload> ReadAsync(IBrowserFile file)
    {
        using var stream = new MemoryStream();
        await file.OpenReadStream(MaxSize).CopyToAsync(stream);
        return new ImageUpload(file.Name, file.ContentType, stream.ToArray());
    }
}
