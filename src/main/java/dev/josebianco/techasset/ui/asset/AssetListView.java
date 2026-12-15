package dev.josebianco.techasset.ui.asset;

import com.bianquiviri.techasset.application.asset.AssetResponse;
import com.bianquiviri.techasset.application.asset.AssetService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import dev.josebianco.techasset.ui.layout.MainLayout;

import java.util.Map;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Assets | TechAsset Manager")
public class AssetListView extends VerticalLayout {

    private final AssetService assetService;
    private final Grid<AssetResponse> grid = new Grid<>(AssetResponse.class, false);
    private final TextField search = new TextField();

    public AssetListView(AssetService assetService) {
        this.assetService = assetService;
        setSizeFull();

        H2 title = new H2("Assets");
        Paragraph subtitle = new Paragraph("MVP asset registry: search, create and edit through the shared application service.");

        configureSearch();
        configureGrid();

        Button add = new Button("New asset", VaadinIcon.PLUS.create(),
                e -> getUI().ifPresent(ui -> ui.navigate(AssetFormView.class)));
        add.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        add.setId("new-asset");

        HorizontalLayout toolbar = new HorizontalLayout(search, add);
        toolbar.setWidthFull();
        toolbar.setAlignItems(Alignment.END);
        search.setWidthFull();
        toolbar.expand(search);

        add(title, subtitle, toolbar, grid);
        refresh();
    }

    private void configureSearch() {
        search.setPlaceholder("Search by tag, name, category, status, serial...");
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.setId("asset-search");
        search.addValueChangeListener(e -> refresh());
    }

    private void configureGrid() {
        grid.addColumn(AssetResponse::assetTag).setHeader("Tag").setAutoWidth(true).setSortable(true);
        grid.addColumn(AssetResponse::name).setHeader("Name").setAutoWidth(true).setSortable(true);
        grid.addColumn(AssetResponse::category).setHeader("Category").setAutoWidth(true);
        grid.addColumn(a -> a.status().name()).setHeader("Status").setAutoWidth(true);
        grid.addColumn(a -> nullToEmpty(a.serialNumber())).setHeader("Serial").setAutoWidth(true);
        grid.addColumn(a -> a.purchaseDate() == null ? "" : a.purchaseDate().toString()).setHeader("Purchased").setAutoWidth(true);
        grid.addColumn(a -> String.valueOf(a.version())).setHeader("Version").setAutoWidth(true);
        grid.addComponentColumn(asset -> {
            Button edit = new Button("Edit", e -> getUI().ifPresent(ui ->
                    ui.navigate(AssetFormView.class,
                            QueryParameters.simple(Map.of(AssetFormView.ID_PARAM, asset.id().toString())))));
            edit.addThemeVariants(ButtonVariant.LUMO_SMALL);
            edit.setId("edit-" + asset.assetTag());
            return edit;
        }).setHeader("Actions").setAutoWidth(true).setFlexGrow(0);

        grid.setSizeFull();
        grid.setId("asset-grid");
        grid.getColumns().forEach(c -> c.setResizable(true));
    }

    private void refresh() {
        grid.setItems(assetService.list(search.getValue()));
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
