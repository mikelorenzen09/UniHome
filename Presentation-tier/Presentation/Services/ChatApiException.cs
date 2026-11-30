namespace Presentation.Services;

// A chat request that could not be completed (backend unreachable, refused, or not signed in).
public class ChatApiException(string message, Exception? inner = null) : Exception(message, inner);
