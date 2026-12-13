package grupofp.vista;

import grupofp.controlador.ClienteController;
import grupofp.modelo.Cliente;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class ClientesFXView {
    private final ClienteController clienteCtrl;
    private final ObservableList<Cliente> datosClientes = FXCollections.observableArrayList();
    private TableView<Cliente> tablaClientes;
    private TextField txtNombre;
    private TextField txtApellido;
    private TextField txtEmail;
    private Label lblMensaje;
    private Cliente clienteSeleccionado;

    public ClientesFXView(ClienteController clienteCtrl) {
        this.clienteCtrl = clienteCtrl;
    }

    public VBox getVista() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("panel");

        tablaClientes = crearTabla();
        GridPane formulario = crearFormulario();
        HBox botonera = crearBotonera();
        lblMensaje = new Label();
        lblMensaje.setWrapText(true);

        VBox.setVgrow(tablaClientes, Priority.ALWAYS);
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Gestión de Clientes"),
                tablaClientes,
                formulario,
                botonera,
                lblMensaje
        );

        cargarDatos();
        return panel;
    }

    private TableView<Cliente> crearTabla() {
        TableView<Cliente> tabla = new TableView<>(datosClientes);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Cliente, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idCliente"));
        colId.setMaxWidth(80);

        TableColumn<Cliente, String> colNombre = new TableColumn<>("Nombre");
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));

        TableColumn<Cliente, String> colApellido = new TableColumn<>("Apellido");
        colApellido.setCellValueFactory(new PropertyValueFactory<>("apellido"));

        TableColumn<Cliente, String> colEmail = new TableColumn<>("Email");
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        tabla.getColumns().addAll(colId, colNombre, colApellido, colEmail);
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            clienteSeleccionado = actual;
            limpiarMensaje();
            if (actual != null) {
                txtNombre.setText(actual.getNombre());
                txtApellido.setText(actual.getApellido());
                txtEmail.setText(actual.getEmail());
            }
        });
        return tabla;
    }

    private GridPane crearFormulario() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        Label lblNombre = new Label("Nombre *");
        lblNombre.getStyleClass().add("etiqueta");
        Label lblApellido = new Label("Apellido *");
        lblApellido.getStyleClass().add("etiqueta");
        Label lblEmail = new Label("Email *");
        lblEmail.getStyleClass().add("etiqueta");

        txtNombre = new TextField();
        txtNombre.setPromptText("Nombre");
        txtApellido = new TextField();
        txtApellido.setPromptText("Apellido");
        txtEmail = new TextField();
        txtEmail.setPromptText("nombre@ejemplo.com");

        grid.add(lblNombre, 0, 0);
        grid.add(txtNombre, 1, 0);
        grid.add(lblApellido, 2, 0);
        grid.add(txtApellido, 3, 0);
        grid.add(lblEmail, 4, 0);
        grid.add(txtEmail, 5, 0);
        return grid;
    }

    private HBox crearBotonera() {
        Button btnLimpiar = new Button("Limpiar selección");
        btnLimpiar.getStyleClass().add("boton-secundario");
        Button btnCrear = new Button("Registrar cliente");
        btnCrear.getStyleClass().add("boton-primario");
        Button btnActualizar = new Button("Actualizar seleccionado");
        btnActualizar.getStyleClass().add("boton-secundario");
        Button btnEliminar = new Button("Eliminar seleccionado");
        btnEliminar.getStyleClass().add("boton-peligro");
        Button btnRecargar = new Button("Recargar");

        btnLimpiar.setOnAction(e -> limpiarFormulario());
        btnCrear.setOnAction(e -> registrarCliente());
        btnActualizar.setOnAction(e -> actualizarCliente());
        btnEliminar.setOnAction(e -> eliminarCliente());
        btnRecargar.setOnAction(e -> cargarDatos());

        return new HBox(10, btnLimpiar, btnCrear, btnActualizar, btnEliminar, btnRecargar);
    }

    private boolean validarCampos() {
        String nombre = texto(txtNombre);
        String apellido = texto(txtApellido);
        String email = texto(txtEmail);

        if (nombre.isEmpty() || apellido.isEmpty() || email.isEmpty()) {
            mostrarError("Nombre, apellido y email son obligatorios.");
            if (nombre.isEmpty()) {
                txtNombre.requestFocus();
            } else if (apellido.isEmpty()) {
                txtApellido.requestFocus();
            } else {
                txtEmail.requestFocus();
            }
            return false;
        }
        if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            mostrarError("Escribe un email válido, por ejemplo nombre@ejemplo.com.");
            txtEmail.requestFocus();
            return false;
        }
        return true;
    }

    private String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private Cliente crearDesdeFormulario() {
        Cliente cliente = new Cliente();
        cliente.setNombre(texto(txtNombre));
        cliente.setApellido(texto(txtApellido));
        cliente.setEmail(texto(txtEmail));
        if (clienteSeleccionado != null) {
            cliente.setIdCliente(clienteSeleccionado.getIdCliente());
        }
        return cliente;
    }

    private void registrarCliente() {
        if (!validarCampos()) return;
        try {
            clienteCtrl.registrarCliente(crearDesdeFormulario());
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Cliente registrado correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo registrar el cliente: " + e.getMessage());
        }
    }

    private void actualizarCliente() {
        if (clienteSeleccionado == null) {
            mostrarError("Selecciona un cliente de la tabla antes de actualizar.");
            return;
        }
        if (!validarCampos()) return;
        try {
            clienteCtrl.actualizarCliente(crearDesdeFormulario());
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Cliente actualizado correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo actualizar el cliente: " + e.getMessage());
        }
    }

    private void eliminarCliente() {
        if (clienteSeleccionado == null) {
            mostrarError("Selecciona un cliente de la tabla antes de eliminar.");
            return;
        }
        if (!VistaUtil.confirmar("Confirmar eliminación",
                "¿Seguro que deseas eliminar a " + clienteSeleccionado.getNombre() + " "
                        + clienteSeleccionado.getApellido() + "?")) {
            return;
        }
        try {
            clienteCtrl.eliminarCliente(clienteSeleccionado.getIdCliente());
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Cliente eliminado correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo eliminar el cliente: " + e.getMessage());
        }
    }

    private void cargarDatos() {
        try {
            datosClientes.setAll(clienteCtrl.obtenerTodosLosClientes());
            limpiarMensaje();
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los clientes: " + e.getMessage());
        }
    }

    private void mostrarError(String texto) {
        lblMensaje.getStyleClass().remove("mensaje-ok");
        if (!lblMensaje.getStyleClass().contains("mensaje-error")) {
            lblMensaje.getStyleClass().add("mensaje-error");
        }
        lblMensaje.setText(texto);
    }

    private void mostrarOk(String texto) {
        lblMensaje.getStyleClass().remove("mensaje-error");
        if (!lblMensaje.getStyleClass().contains("mensaje-ok")) {
            lblMensaje.getStyleClass().add("mensaje-ok");
        }
        lblMensaje.setText(texto);
    }

    private void limpiarMensaje() {
        lblMensaje.getStyleClass().removeAll("mensaje-error", "mensaje-ok");
        lblMensaje.setText("");
    }

    private void limpiarFormulario() {
        clienteSeleccionado = null;
        txtNombre.clear();
        txtApellido.clear();
        txtEmail.clear();
        tablaClientes.getSelectionModel().clearSelection();
        limpiarMensaje();
    }
}
