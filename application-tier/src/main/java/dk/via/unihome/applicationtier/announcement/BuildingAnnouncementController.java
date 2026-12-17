package dk.via.unihome.applicationtier.announcement;

import dk.via.unihome.applicationtier.chat.user.CurrentUser;
import dk.via.unihome.applicationtier.listing.NotALandlordException;
import dk.via.unihome.applicationtier.listing.NotATenantException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Announcements for the tenants of a building. The user comes from the X-User-Id header.
 * Errors: 400 invalid announcement, 403 not allowed, 404 not found, 503 data tier unavailable.
 */
@RestController
@RequestMapping("/api/building-announcements")
public class BuildingAnnouncementController {

    private final BuildingAnnouncementService announcementService;

    public BuildingAnnouncementController(BuildingAnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    public List<AnnouncementDto> getAnnouncements(@CurrentUser int landlordId) {
        try {
            return announcementService.getLandlordAnnouncements(landlordId);
        } catch (NotALandlordException e) {
            throw notTheLandlord();
        } catch (InvalidAnnouncementException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (AnnouncementNotFoundException e) {
            throw notFound();
        } catch (AnnouncementsUnavailableException e) {
            throw unavailable(e);
        }
    }

    @GetMapping("/tenant-feed")
    public List<AnnouncementDto> getTenantFeed(@CurrentUser int tenantId) {
        try {
            return announcementService.getTenantAnnouncements(tenantId);
        } catch (NotATenantException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only tenants can view this feed.");
        } catch (AnnouncementsUnavailableException e) {
            throw unavailable(e);
        }
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementDto createAnnouncement(@CurrentUser int landlordId,
                                              @RequestBody CreateAnnouncementDto announcement) {
        try {
            return announcementService.createAnnouncement(landlordId, announcement);
        } catch (InvalidAnnouncementException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (NotALandlordException e) {
            throw notTheLandlord();
        } catch (AnnouncementNotFoundException e) {
            throw notFound();
        } catch (AnnouncementsUnavailableException e) {
            throw unavailable(e);
        }
    }

    @DeleteMapping("/{announcementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAnnouncement(@CurrentUser int landlordId, @PathVariable int announcementId) {
        try {
            announcementService.deleteAnnouncement(landlordId, announcementId);
        } catch (InvalidAnnouncementException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (NotALandlordException e) {
            throw notTheLandlord();
        } catch (AnnouncementNotFoundException e) {
            throw notFound();
        } catch (AnnouncementsUnavailableException e) {
            throw unavailable(e);
        }
    }

    private static ResponseStatusException notTheLandlord() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Building announcements are only available to the building's landlord.");
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Announcement not found.");
    }

    private static ResponseStatusException unavailable(AnnouncementsUnavailableException e) {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not reach the announcement feed.", e);
    }
}
