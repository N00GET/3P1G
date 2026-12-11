package grupofp.vista;

import grupofp.controlador.HabitacionController;
import grupofp.modelo.Hotel;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class HabitacionesFXView {
    private final HabitacionController habitacionCtrl;
    private final Hotel hotelActivo;

    public HabitacionesFXView(HabitacionController habitacionCtrl, Hotel hotelActivo) {
        this.habitacionCtrl = habitacionCtrl;
        this.hotelActivo = hotelActivo;
    }

    public VBox getVista() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(20));
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Habitaciones - " + hotelActivo.getNombre()),
                new Label("Módulo conectado a HabitacionController. Pendiente de añadir TableView y formulario.")
        );
        return panel;
    }
}