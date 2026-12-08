package dk.via.unihome.applicationtier.auth;

public record RegisterRequestDto(String email, String password, String firstName, String lastName,
                                 String phone, String role, boolean studentStatus) {
}
