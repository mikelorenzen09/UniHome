package dk.via.unihome.applicationtier.auth;

public record UserDto(int id, String email, String firstName, String lastName, String role) {
}
