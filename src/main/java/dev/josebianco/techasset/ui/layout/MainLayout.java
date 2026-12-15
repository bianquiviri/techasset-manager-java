package dev.josebianco.techasset.ui.layout;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.theme.lumo.LumoUtility;
import dev.josebianco.techasset.ui.asset.AssetListView;

@Layout
public class MainLayout extends AppLayout {

    public MainLayout() {
        setPrimarySection(Section.DRAWER);
        addToNavbar(createHeader());
        addToDrawer(createDrawerContent());
    }

    private Header createHeader() {
        H1 appName = new H1("TechAsset Manager");
        appName.addClassNames(LumoUtility.FontSize.LARGE, LumoUtility.Margin.NONE);
        appName.getStyle().set("font-size", "var(--lumo-font-size-l)");

        Header header = new Header(new DrawerToggle(), appName);
        header.addClassNames(LumoUtility.AlignItems.CENTER, LumoUtility.Display.FLEX,
                LumoUtility.Padding.Horizontal.MEDIUM, LumoUtility.Width.FULL);
        return header;
    }

    private com.vaadin.flow.component.Component createDrawerContent() {
        Span appLabel = new Span("RCS V2 / IT Assets");
        appLabel.addClassNames(LumoUtility.FontWeight.SEMIBOLD, LumoUtility.Padding.MEDIUM);

        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Assets", AssetListView.class));

        Scroller scroller = new Scroller(nav);
        scroller.addClassNames(LumoUtility.Padding.SMALL);
        com.vaadin.flow.component.orderedlayout.VerticalLayout layout =
                new com.vaadin.flow.component.orderedlayout.VerticalLayout(appLabel, scroller);
        layout.setPadding(false);
        layout.setSpacing(false);
        return layout;
    }
}
