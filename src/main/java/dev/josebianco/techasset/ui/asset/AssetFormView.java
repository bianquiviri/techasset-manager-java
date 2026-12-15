package dev.josebianco.techasset.ui.asset;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.binder.ValidationException;
import com.vaadin.flow.data.validator.StringLengthValidator;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import dev.josebianco.techasset.asset.application.AssetCommand;
import dev.josebianco.techasset.asset.application.AssetNotFoundException;
import dev.josebianco.techasset.asset.application.AssetService;
import dev.josebianco.techasset.asset.application.AssetValidationException;
import dev.josebianco.techasset.asset.domain.AssetRecord;
import dev.josebianco.techasset.asset.domain.AssetStatus;
import dev.josebianco.techasset.ui.layout.MainLayout;

import java.util.UUID;

@Route(value = "assets/form", layout = MainLayout.class)
@PageTitle("Asset | TechAsset Manager")
public class AssetFormView extends VerticalLayout implements BeforeEnterObserver {

    public static final String ID_PARAM = "id";

    private final AssetService assetService;
    private final Binder<AssetFormData> binder = new Binder<>(AssetFormData.class);
    private final H2 title = new H2("New asset");

    private final TextField assetTag = new TextField("Asset tag");
    private final TextField name = new TextField("Name");
    private final TextField type = new TextField("Type");
    private final ComboBox<AssetStatus> status = new ComboBox<>("Status");
    private final TextField serialNumber = new TextField("Serial number");
    private final TextField assignedTo = new TextField("Assigned to");
    private final TextArea notes = new TextArea("Notes");

    private UUID editingId;

    public AssetFormView(AssetService assetService) {
        this.assetService = assetService;
        setSizeFull();
        setMaxWidth("900px");
        getStyle().set("margin", "0 auto");

        configureFields();
        configureBinder();

        Button save = new Button("Save", e -> save());
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.setId("save-asset");
        Button cancel = new Button("Cancel", e -> getUI().ifPresent(ui -> ui.navigate(AssetListView.class)));
        cancel.setId("cancel-asset");

        FormLayout form = new FormLayout(assetTag, name, type, status, serialNumber, assignedTo, notes);
        form.setColspan(notes, 2);
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("600px", 2)
        );

        add(title,
                new Paragraph("Shared contract: UI uses AssetService port and DTOs only (no repository access)."),
                form,
                new HorizontalLayout(save, cancel));
    }

    private void configureFields() {
        assetTag.setRequiredIndicatorVisible(true);
        assetTag.setPlaceholder("LAP-1001");
        assetTag.setId("asset-tag");
        name.setRequiredIndicatorVisible(true);
        name.setId("asset-name");
        type.setRequiredIndicatorVisible(true);
        type.setPlaceholder("Laptop / Monitor / Server");
        type.setId("asset-type");
        status.setItems(AssetStatus.values());
        status.setRequiredIndicatorVisible(true);
        status.setId("asset-status");
        serialNumber.setId("asset-serial");
        assignedTo.setId("asset-assigned-to");
        notes.setMaxLength(500);
        notes.setId("asset-notes");
    }

    private void configureBinder() {
        binder.forField(assetTag)
                .asRequired("Asset tag is required")
                .withValidator(new StringLengthValidator("Asset tag must be 3-50 characters", 3, 50))
                .bind(AssetFormData::getAssetTag, AssetFormData::setAssetTag);
        binder.forField(name).asRequired("Name is required")
                .bind(AssetFormData::getName, AssetFormData::setName);
        binder.forField(type).asRequired("Type is required")
                .bind(AssetFormData::getType, AssetFormData::setType);
        binder.forField(status).asRequired("Status is required")
                .bind(AssetFormData::getStatus, AssetFormData::setStatus);
        binder.bind(serialNumber, AssetFormData::getSerialNumber, AssetFormData::setSerialNumber);
        binder.bind(assignedTo, AssetFormData::getAssignedTo, AssetFormData::setAssignedTo);
        binder.bind(notes, AssetFormData::getNotes, AssetFormData::setNotes);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String idParam = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault(ID_PARAM, java.util.List.of())
                .stream().findFirst().orElse(null);
        if (idParam == null || idParam.isBlank()) {
            editingId = null;
            title.setText("New asset");
            binder.readBean(new AssetFormData());
            return;
        }
        try {
            UUID id = UUID.fromString(idParam);
            AssetRecord record = assetService.getById(id)
                    .orElseThrow(() -> new AssetNotFoundException(id));
            editingId = record.id();
            title.setText("Edit asset");
            binder.readBean(fromRecord(record));
        } catch (IllegalArgumentException | AssetNotFoundException ex) {
            Notification.show("Asset not found").addThemeVariants(NotificationVariant.LUMO_ERROR);
            event.forwardTo(AssetListView.class);
        }
    }

    private void save() {
        AssetFormData data = new AssetFormData();
        try {
            binder.writeBean(data);
        } catch (ValidationException e) {
            return;
        }
        try {
            if (editingId == null) {
                assetService.create(new AssetCommand.CreateAsset(
                        data.getAssetTag(), data.getName(), data.getType(), data.getStatus(),
                        data.getSerialNumber(), data.getAssignedTo(), data.getNotes()));
                Notification.show("Asset created").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } else {
                assetService.update(new AssetCommand.UpdateAsset(
                        editingId,
                        data.getAssetTag(), data.getName(), data.getType(), data.getStatus(),
                        data.getSerialNumber(), data.getAssignedTo(), data.getNotes()));
                Notification.show("Asset updated").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            }
            getUI().ifPresent(ui -> ui.navigate(AssetListView.class));
        } catch (AssetValidationException | AssetNotFoundException ex) {
            Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    private static AssetFormData fromRecord(AssetRecord r) {
        AssetFormData d = new AssetFormData();
        d.setAssetTag(r.assetTag());
        d.setName(r.name());
        d.setType(r.type());
        d.setStatus(r.status());
        d.setSerialNumber(r.serialNumber());
        d.setAssignedTo(r.assignedTo());
        d.setNotes(r.notes());
        return d;
    }

    public static class AssetFormData {
        private String assetTag;
        private String name;
        private String type;
        private AssetStatus status = AssetStatus.AVAILABLE;
        private String serialNumber;
        private String assignedTo;
        private String notes;

        public String getAssetTag() { return assetTag; }
        public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public AssetStatus getStatus() { return status; }
        public void setStatus(AssetStatus status) { this.status = status; }
        public String getSerialNumber() { return serialNumber; }
        public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
        public String getAssignedTo() { return assignedTo; }
        public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }
}
