package dk.via.unihome.datatier.model;

public record AccountRecord(int id, String email, String password, String firstName, String lastName,
                            String phone, String role) {
}
