package dk.via.unihome.applicationtier.auth;

public interface AuthService {

    UserDto register(RegisterRequestDto request);

    UserDto login(LoginRequestDto request);
}
