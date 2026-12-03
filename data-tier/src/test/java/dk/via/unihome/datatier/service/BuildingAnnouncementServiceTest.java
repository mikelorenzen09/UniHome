package dk.via.unihome.datatier.service;

import dk.via.unihome.datatier.model.AccountEntity;
import dk.via.unihome.datatier.model.AnnouncementRecord;
import dk.via.unihome.datatier.repository.AccountRepository;
import dk.via.unihome.datatier.repository.AnnouncementRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static dk.via.unihome.datatier.service.AnnouncementException.Reason.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BuildingAnnouncementServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final AnnouncementRepository announcements = mock(AnnouncementRepository.class);
    private final BuildingAnnouncementService service = new BuildingAnnouncementService(accounts, announcements);

    @Test
    void publishesTrimmedContentThroughTheOwnerScopedRepository() {
        accountWithRole(3, "LANDLORD");
        var saved = new AnnouncementRecord(7, 5, "Water outage", "Starts at noon.", Instant.EPOCH, null);
        when(announcements.createForBuildingOwner(3, 5, "Water outage", "Starts at noon."))
                .thenReturn(Optional.of(saved));

        assertEquals(saved, service.publish(3, 5, "  Water outage  ", " Starts at noon. "));
    }

    @Test
    void rejectsBlankContentBeforeWriting() {
        accountWithRole(3, "LANDLORD");

        var error = assertThrows(AnnouncementException.class, () -> service.publish(3, 5, " ", "Message"));
        assertEquals(INVALID_INPUT, error.reason());
        verifyNoInteractions(announcements);
    }

    @Test
    void tenantsCannotReachTheDeleteQuery() {
        accountWithRole(4, "TENANT");

        var error = assertThrows(AnnouncementException.class, () -> service.delete(4, 7));
        assertEquals(ACCESS_DENIED, error.reason());
        verifyNoInteractions(announcements);
    }

    @Test
    void deletesThroughTheOwnerScopedRepository() {
        accountWithRole(3, "LANDLORD");
        when(announcements.deleteForBuildingOwner(3, 7)).thenReturn(true);

        service.delete(3, 7);

        verify(announcements).deleteForBuildingOwner(3, 7);
    }

    @Test
    void aNoticeUnavailableToTheLandlordIsReportedAsNotFound() {
        accountWithRole(3, "LANDLORD");
        when(announcements.deleteForBuildingOwner(3, 7)).thenReturn(false);

        var error = assertThrows(AnnouncementException.class, () -> service.delete(3, 7));
        assertEquals(NOT_FOUND, error.reason());
    }

    private void accountWithRole(int accountId, String role) {
        var account = new AccountEntity();
        account.setRole(role);
        when(accounts.findById(accountId)).thenReturn(Optional.of(account));
    }
}
