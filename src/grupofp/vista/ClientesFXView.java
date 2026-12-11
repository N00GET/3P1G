package grupofp.vista;

import grupofp.controlador.ClienteController;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ClientesFXView {
    private final ClienteController clienteCtrl;

    public ClientesFXView(ClienteController clienteCtrl) {
        this.clienteCtrl = clienteCtrl;
    }

    public VBox getVista() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(20));
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Gestión de Clientes"),
                new Label("Módulo conectado a ClienteController. Pendiente de añadir TableView y formulario.")
        );
        return panel;
    }
}