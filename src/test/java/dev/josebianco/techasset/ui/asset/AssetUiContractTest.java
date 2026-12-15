package dev.josebianco.techasset.ui.asset;

import com.bianquiviri.techasset.application.asset.AssetCommand;
import com.bianquiviri.techasset.application.asset.AssetResponse;
import com.bianquiviri.techasset.application.asset.AssetService;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssetUiContractTest {

    @Test
    void formMapsToCanonicalCreateCommand() {
        AssetFormView.AssetFormData data = new AssetFormView.AssetFormData();
        data.setAssetTag("TAB-9001");
        data.setName("Demo tablet");
        data.setCategory("Tablet");
        data.setStatus(AssetStatus.AVAILABLE);
        data.setSerialNumber("SN-9001");
        data.setPurchaseDate(LocalDate.of(2026, 1, 15));
        data.setNotes("Fictional device");

        AssetCommand command = AssetFormView.toCommand(data);

        assertEquals("TAB-9001", command.assetTag());
        assertEquals("Demo tablet", command.name());
        assertEquals("Tablet", command.category());
        assertEquals("SN-9001", command.serialNumber());
        assertEquals(LocalDate.of(2026, 1, 15), command.purchaseDate());
        assertEquals("Fictional device", command.notes());
    }

    @Test
    void formMapsCanonicalResponseForEditing() {
        AssetResponse response = new AssetResponse(
                7L, "LAP-1001", "Dell Latitude", "Laptop", "SN-1",
                AssetStatus.IN_MAINTENANCE, LocalDate.of(2024, 3, 10), "Repair", 2L);

        AssetFormView.AssetFormData data = AssetFormView.fromResponse(response);

        assertEquals(7L, response.id());
        assertEquals("LAP-1001", data.getAssetTag());
        assertEquals("Laptop", data.getCategory());
        assertEquals(AssetStatus.IN_MAINTENANCE, data.getStatus());
        assertEquals(LocalDate.of(2024, 3, 10), data.getPurchaseDate());
        assertEquals(2L, response.version());
    }

    @Test
    void formRejectsInvalidStatusTransitionsBeforeWriting() {
        assertTrue(AssetFormView.canApplyStatusChange(AssetStatus.AVAILABLE, AssetStatus.ASSIGNED));
        assertTrue(AssetFormView.canApplyStatusChange(AssetStatus.IN_MAINTENANCE, AssetStatus.AVAILABLE));
        assertTrue(AssetFormView.canApplyStatusChange(AssetStatus.RETIRED, AssetStatus.RETIRED));
        assertFalse(AssetFormView.canApplyStatusChange(AssetStatus.RETIRED, AssetStatus.AVAILABLE));
    }

    @Test
    void listViewUsesBackendAssetService() {
        AssetService service = mock(AssetService.class);
        when(service.list("")).thenReturn(List.of(
                new AssetResponse(1L, "LAP-1001", "Dell", "Laptop", "SN-1",
                        AssetStatus.AVAILABLE, null, null, 0L),
                new AssetResponse(2L, "MON-2001", "Dell", "Monitor", "SN-2",
                        AssetStatus.ASSIGNED, null, null, 0L)
        ));
        when(service.list("MON")).thenReturn(List.of(
                new AssetResponse(2L, "MON-2001", "Dell", "Monitor", "SN-2",
                        AssetStatus.ASSIGNED, null, null, 0L)
        ));

        AssetListView view = new AssetListView(service);
        Grid<?> grid = (Grid<?>) view.getChildren().filter(Grid.class::isInstance).findFirst().orElseThrow();
        assertEquals(2, grid.getListDataView().getItemCount());

        TextField search = view.getChildren()
                .flatMap(child -> child.getChildren())
                .filter(TextField.class::isInstance)
                .map(TextField.class::cast)
                .filter(field -> "asset-search".equals(field.getId().orElse(null)))
                .findFirst().orElseThrow();
        search.setValue("MON");
        verify(service).list("MON");
        assertEquals(1, grid.getListDataView().getItemCount());
    }
}
