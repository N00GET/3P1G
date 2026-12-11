package grupofp.vista;

import grupofp.controlador.ReservasController;
import grupofp.modelo.Hotel;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ReservasFXView {
    private final ReservasController reservasCtrl;
    private final Hotel hotelActivo;

    public ReservasFXView(ReservasController reservasCtrl, Hotel hotelActivo) {
        this.reservasCtrl = reservasCtrl;
        this.hotelActivo = hotelActivo;
    }

    public VBox getVista() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(20));
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Reservas - " + hotelActivo.getNombre()),
                new Label("Módulo conectado a ReservasController. Pendiente de añadir TableView y formulario.")
        );
        return panel;
    }
}