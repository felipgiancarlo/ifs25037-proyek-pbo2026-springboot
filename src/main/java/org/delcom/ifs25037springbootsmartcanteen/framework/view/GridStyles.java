package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;

public final class GridStyles {

    private GridStyles() {
    }

    public static <T> void applyStandard(Grid<T> grid) {
        grid.addClassName("sc-grid");
        grid.addThemeVariants(
                GridVariant.LUMO_NO_BORDER,
                GridVariant.LUMO_WRAP_CELL_CONTENT
        );
        grid.setWidthFull();
    }
}
