package dev.josebianco.techasset.ui.asset;

import com.bianquiviri.techasset.application.asset.AssetCommand;
import com.bianquiviri.techasset.application.asset.AssetResponse;
import com.bianquiviri.techasset.application.asset.AssetService;
import com.bianquiviri.techasset.domain.asset.AssetNotFoundException;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import com.bianquiviri.techasset.domain.shared.DomainException;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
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
import dev.josebianco.techasset.ui.layout.MainLayout;

import java.time.LocalDate;

@Route(value = "assets/form", layout = MainLayout.class)
@PageTitle("Asset | TechAsset Manager")
public class AssetFormView extends VerticalLayout implements BeforeEnterObserver {

    public static final String ID_PARAM = "id";

    private final AssetService assetService;
    private final Binder<AssetFormData> binder = new Binder<>(AssetFormData.class);
    private final H2 title = new H2("New asset");

    private final TextField assetTag = new TextField("Asset tag");
    private final TextField name = new TextField("Name");
    private final TextField category = new TextField("Category");
    private final ComboBox<AssetStatus> status = new ComboBox<>("Status");
    private final TextField serialNumber = new TextField("Serial number");
    private final DatePicker purchaseDate = new DatePicker("Purchase date");
    private final TextArea notes = new TextArea("Notes");

    private Long editingId;
    private AssetStatus originalStatus;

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

        FormLayout form = new FormLayout(assetTag, name, category, status, serialNumber, purchaseDate, notes);
        form.setColspan(notes, 2);
        form.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0", 1),
                new FormLayout.ResponsiveStep("600px", 2)
        );

        add(title,
                new Paragraph("Uses the shared application contract; no repository or JPA access from the UI."),
                form,
                new HorizontalLayout(save, cancel));
    }

    private void configureFields() {
        assetTag.setRequiredIndicatorVisible(true);
        assetTag.setPlaceholder("LAP-1001");
        assetTag.setId("asset-tag");
        name.setRequiredIndicatorVisible(true);
        name.setId("asset-name");
        category.setRequiredIndicatorVisible(true);
        category.setPlaceholder("Laptop / Monitor / Network / Mobile");
        category.setId("asset-category");
        status.setItems(AssetStatus.values());
        status.setRequiredIndicatorVisible(true);
        status.setId("asset-status");
        serialNumber.setId("asset-serial");
        purchaseDate.setId("asset-purchase-date");
        notes.setMaxLength(1000);
        notes.setId("asset-notes");
    }

    private void configureBinder() {
        binder.forField(assetTag)
                .asRequired("Asset tag is required")
                .withValidator(new StringLengthValidator("Asset tag must be 3-50 characters", 3, 50))
                .bind(AssetFormData::getAssetTag, AssetFormData::setAssetTag);
        binder.forField(name).asRequired("Name is required")
                .withValidator(new StringLengthValidator("Name must be at most 120 characters", 0, 120))
                .bind(AssetFormData::getName, AssetFormData::setName);
        binder.forField(category).asRequired("Category is required")
                .withValidator(new StringLengthValidator("Category must be at most 80 characters", 0, 80))
                .bind(AssetFormData::getCategory, AssetFormData::setCategory);
        binder.forField(status).asRequired("Status is required")
                .bind(AssetFormData::getStatus, AssetFormData::setStatus);
        binder.forField(serialNumber)
                .withValidator(new StringLengthValidator("Serial number must be at most 120 characters", 0, 120))
                .bind(AssetFormData::getSerialNumber, AssetFormData::setSerialNumber);
        binder.forField(purchaseDate)
                .withValidator(date -> date == null || !date.isAfter(LocalDate.now()), "Purchase date cannot be in the future")
                .bind(AssetFormData::getPurchaseDate, AssetFormData::setPurchaseDate);
        binder.forField(notes)
                .withValidator(new StringLengthValidator("Notes must be at most 1000 characters", 0, 1000))
                .bind(AssetFormData::getNotes, AssetFormData::setNotes);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        String idParam = event.getLocation().getQueryParameters().getParameters()
                .getOrDefault(ID_PARAM, java.util.List.of())
                .stream().findFirst().orElse(null);
        if (idParam == null || idParam.isBlank()) {
            editingId = null;
            originalStatus = AssetStatus.AVAILABLE;
            title.setText("New asset");
            assetTag.setReadOnly(false);
            binder.readBean(new AssetFormData());
            return;
        }
        try {
            Long id = Long.valueOf(idParam);
            AssetResponse record = assetService.getById(id);
            editingId = record.id();
            originalStatus = record.status();
            title.setText("Edit asset");
            // The backend keeps asset tag as stable identity on update.
            assetTag.setReadOnly(true);
            binder.readBean(fromResponse(record));
        } catch (NumberFormatException | AssetNotFoundException ex) {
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
        if (data.getStatus() == null) {
            return;
        }
        if (editingId != null && !canApplyStatusChange(originalStatus, data.getStatus())) {
            Notification.show("Invalid status transition: " + originalStatus + " -> " + data.getStatus())
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }
        AssetCommand command = toCommand(data);
        try {
            if (editingId == null) {
                assetService.create(command);
                Notification.show("Asset created").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            } else {
                assetService.update(editingId, command);
                if (originalStatus != data.getStatus()) {
                    assetService.changeStatus(editingId, data.getStatus());
                }
                Notification.show("Asset updated").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            }
            getUI().ifPresent(ui -> ui.navigate(AssetListView.class));
        } catch (DomainException ex) {
            Notification.show(ex.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }

    static boolean canApplyStatusChange(AssetStatus current, AssetStatus target) {
        if (current == null || target == null) {
            return false;
        }
        return current == target || current.canTransitionTo(target);
    }

    static AssetCommand toCommand(AssetFormData data) {
        return new AssetCommand(
                data.getAssetTag(),
                data.getName(),
                data.getCategory(),
                data.getSerialNumber(),
                data.getPurchaseDate(),
                data.getNotes()
        );
    }

    static AssetFormData fromResponse(AssetResponse r) {
        AssetFormData d = new AssetFormData();
        d.setAssetTag(r.assetTag());
        d.setName(r.name());
        d.setCategory(r.category());
        d.setStatus(r.status());
        d.setSerialNumber(r.serialNumber());
        d.setPurchaseDate(r.purchaseDate());
        d.setNotes(r.notes());
        return d;
    }

    public static class AssetFormData {
        private String assetTag;
        private String name;
        private String category;
        private AssetStatus status = AssetStatus.AVAILABLE;
        private String serialNumber;
        private LocalDate purchaseDate;
        private String notes;

        public String getAssetTag() { return assetTag; }
        public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public AssetStatus getStatus() { return status; }
        public void setStatus(AssetStatus status) { this.status = status; }
        public String getSerialNumber() { return serialNumber; }
        public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
        public LocalDate getPurchaseDate() { return purchaseDate; }
        public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }
}
