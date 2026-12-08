package dk.via.unihome.applicationtier.announcement;

public class InvalidAnnouncementException extends RuntimeException {

    public InvalidAnnouncementException(String message) {
        super(message);
    }
}
