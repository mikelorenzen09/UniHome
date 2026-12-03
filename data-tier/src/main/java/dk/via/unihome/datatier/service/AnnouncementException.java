package dk.via.unihome.datatier.service;

final class AnnouncementException extends RuntimeException {
    enum Reason { ACCESS_DENIED, INVALID_INPUT, NOT_FOUND }

    private final Reason reason;

    AnnouncementException(Reason reason) {
        super(reason.name());
        this.reason = reason;
    }

    Reason reason() {
        return reason;
    }
}
