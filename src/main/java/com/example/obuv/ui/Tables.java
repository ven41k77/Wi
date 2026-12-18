package com.example.obuv.ui;

import java.util.function.Function;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public final class Tables {

    private Tables() {
    }

    public static <T> TableColumn<T, String> column(String title, double width, boolean alignRight,
                                                    Function<T, String> valueOf) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(valueOf.apply(data.getValue())));
        if (alignRight) {
            column.setComparator(java.util.Comparator.comparing(value ->
                    new java.math.BigDecimal(value.replace(" руб.", "").replace(" ", "").replace(',', '.'))));
            column.setStyle("-fx-alignment: " + Pos.CENTER_RIGHT.name().replace('_', '-') + ";");
        }
        return column;
    }

    /** Столбец с индексом stretchIndex занимает всё свободное место, остальные имеют фиксированную ширину. */
    public static <T> void stretchColumn(TableView<T> table, int stretchIndex) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        for (int i = 0; i < table.getColumns().size(); i++) {
            TableColumn<T, ?> column = table.getColumns().get(i);
            if (i != stretchIndex) {
                column.setMinWidth(column.getPrefWidth());
                column.setMaxWidth(column.getPrefWidth());
            }
        }
    }
}
