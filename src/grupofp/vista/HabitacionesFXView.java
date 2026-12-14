package grupofp.vista;

import grupofp.controlador.HabitacionController;
import grupofp.modelo.Habitacion;
import grupofp.modelo.HabitacionEstandar;
import grupofp.modelo.HabitacionSuperior;
import grupofp.modelo.Hotel;
import grupofp.modelo.Suite;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public class HabitacionesFXView {
    private final HabitacionController habitacionCtrl;
    private final Hotel hotelActivo;
    private final ObservableList<Habitacion> datosHabitaciones = FXCollections.observableArrayList();
    private TableView<Habitacion> tablaHabitaciones;
    private TextField txtNumero;
    private TextField txtCapacidad;
    private TextField txtPrecio;
    private ComboBox<String> comboCategoria;
    private Label lblExtra;
    private TextField txtExtra;
    private ComboBox<String> comboExtra;
    private Label lblMensaje;
    private Habitacion habitacionSeleccionada;

    public HabitacionesFXView(HabitacionController habitacionCtrl, Hotel hotelActivo) {
        this.habitacionCtrl = habitacionCtrl;
        this.hotelActivo = hotelActivo;
    }

    public VBox getVista() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("panel");

        tablaHabitaciones = crearTabla();
        GridPane formulario = crearFormulario();
        HBox botonera = crearBotonera();
        lblMensaje = new Label();
        lblMensaje.setWrapText(true);

        VBox.setVgrow(tablaHabitaciones, Priority.ALWAYS);
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Habitaciones - " + hotelActivo.getNombre()),
                tablaHabitaciones,
                formulario,
                botonera,
                lblMensaje
        );

        cargarDatos();
        return panel;
    }

    private TableView<Habitacion> crearTabla() {
        TableView<Habitacion> tabla = new TableView<>(datosHabitaciones);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Habitacion, String> colNumero = new TableColumn<>("Número");
        colNumero.setCellValueFactory(new PropertyValueFactory<>("numero"));

        TableColumn<Habitacion, String> colCategoria = new TableColumn<>("Categoría");
        colCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));

        TableColumn<Habitacion, Integer> colCapacidad = new TableColumn<>("Capacidad");
        colCapacidad.setCellValueFactory(new PropertyValueFactory<>("capacidad"));

        TableColumn<Habitacion, Double> colPrecio = new TableColumn<>("Precio por noche");
        colPrecio.setCellValueFactory(new PropertyValueFactory<>("precioNoche"));

        TableColumn<Habitacion, String> colExtra = new TableColumn<>("Detalle");
        colExtra.setCellValueFactory(new PropertyValueFactory<>("detalleExtra"));

        tabla.getColumns().addAll(colNumero, colCategoria, colCapacidad, colPrecio, colExtra);
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            habitacionSeleccionada = actual;
            limpiarMensaje();
            if (actual != null) {
                txtNumero.setText(actual.getNumero());
                txtNumero.setDisable(true);
                txtCapacidad.setText(String.valueOf(actual.getCapacidad()));
                txtPrecio.setText(String.valueOf(actual.getPrecioNoche()));
                comboCategoria.setValue(actual.getCategoria());
                actualizarCampoExtra();
                if (actual instanceof HabitacionEstandar estandar) {
                    txtExtra.setText(estandar.getTipoCama());
                } else if (actual instanceof HabitacionSuperior superior) {
                    comboExtra.setValue(superior.isTieneBalcon() ? "Sí" : "No");
                } else if (actual instanceof Suite suite) {
                    comboExtra.setValue(suite.isTieneJacuzzi() ? "Sí" : "No");
                }
            }
        });
        return tabla;
    }

    private GridPane crearFormulario() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        Label lblNumero = new Label("Número *");
        lblNumero.getStyleClass().add("etiqueta");
        Label lblCapacidad = new Label("Capacidad *");
        lblCapacidad.getStyleClass().add("etiqueta");
        Label lblPrecio = new Label("Precio por noche *");
        lblPrecio.getStyleClass().add("etiqueta");
        Label lblCategoria = new Label("Categoría *");
        lblCategoria.getStyleClass().add("etiqueta");

        txtNumero = new TextField();
        txtNumero.setPromptText("Ej. 101");
        txtCapacidad = new TextField();
        txtCapacidad.setPromptText("Ej. 2");
        txtPrecio = new TextField();
        txtPrecio.setPromptText("Ej. 89.99");

        comboCategoria = new ComboBox<>(FXCollections.observableArrayList("Estándar", "Superior", "Suite"));
        comboCategoria.setPromptText("Selecciona el tipo");
        comboCategoria.setMaxWidth(Double.MAX_VALUE);
        comboCategoria.setOnAction(e -> actualizarCampoExtra());

        lblExtra = new Label("Tipo de cama *");
        lblExtra.getStyleClass().add("etiqueta");
        txtExtra = new TextField();
        txtExtra.setPromptText("Ej. Matrimonial");
        comboExtra = new ComboBox<>(FXCollections.observableArrayList("Sí", "No"));
        comboExtra.setMaxWidth(Double.MAX_VALUE);

        grid.add(lblNumero, 0, 0);
        grid.add(txtNumero, 1, 0);
        grid.add(lblCapacidad, 2, 0);
        grid.add(txtCapacidad, 3, 0);
        grid.add(lblPrecio, 4, 0);
        grid.add(txtPrecio, 5, 0);
        grid.add(lblCategoria, 0, 1);
        grid.add(comboCategoria, 1, 1);
        grid.add(lblExtra, 2, 1);
        grid.add(txtExtra, 3, 1);
        grid.add(comboExtra, 3, 1);
        actualizarCampoExtra();
        return grid;
    }

    private void actualizarCampoExtra() {
        if (lblExtra == null || txtExtra == null || comboExtra == null) return;
        String categoria = comboCategoria.getValue();
        boolean estandar = "Estándar".equals(categoria);
        boolean superior = "Superior".equals(categoria);
        lblExtra.setText(estandar ? "Tipo de cama *" : superior ? "¿Tiene balcón? *" : "¿Tiene jacuzzi? *");
        txtExtra.setVisible(estandar);
        txtExtra.setManaged(estandar);
        comboExtra.setVisible(!estandar);
        comboExtra.setManaged(!estandar);
        if (estandar) {
            comboExtra.setValue(null);
        } else {
            txtExtra.clear();
        }
    }

    private HBox crearBotonera() {
        Button btnLimpiar = new Button("Limpiar selección");
        btnLimpiar.getStyleClass().add("boton-secundario");
        Button btnCrear = new Button("Registrar habitación");
        btnCrear.getStyleClass().add("boton-primario");
        Button btnActualizar = new Button("Actualizar seleccionada");
        btnActualizar.getStyleClass().add("boton-secundario");
        Button btnEliminar = new Button("Eliminar seleccionada");
        btnEliminar.getStyleClass().add("boton-peligro");
        Button btnRecargar = new Button("Recargar");

        btnLimpiar.setOnAction(e -> limpiarFormulario());
        btnCrear.setOnAction(e -> registrarHabitacion());
        btnActualizar.setOnAction(e -> actualizarHabitacion());
        btnEliminar.setOnAction(e -> eliminarHabitacion());
        btnRecargar.setOnAction(e -> cargarDatos());
        return new HBox(10, btnLimpiar, btnCrear, btnActualizar, btnEliminar, btnRecargar);
    }

    private Habitacion crearDesdeFormulario() {
        String numero = txtNumero.getText().trim();
        int capacidad = Integer.parseInt(txtCapacidad.getText().trim());
        double precio = Double.parseDouble(txtPrecio.getText().trim().replace(',', '.'));
        String categoria = comboCategoria.getValue();

        return switch (categoria) {
            case "Superior" -> new HabitacionSuperior(numero, capacidad, precio, "Sí".equals(comboExtra.getValue()));
            case "Suite" -> new Suite(numero, capacidad, precio, "Sí".equals(comboExtra.getValue()));
            default -> new HabitacionEstandar(numero, capacidad, precio, txtExtra.getText().trim());
        };
    }

    private boolean validarCampos() {
        if (txtNumero.getText() == null || txtNumero.getText().trim().isEmpty()) {
            mostrarError("Escribe el número de habitación.");
            txtNumero.requestFocus();
            return false;
        }
        if (comboCategoria.getValue() == null) {
            mostrarError("Selecciona una categoría de habitación.");
            comboCategoria.requestFocus();
            return false;
        }
        try {
            int capacidad = Integer.parseInt(txtCapacidad.getText().trim());
            double precio = Double.parseDouble(txtPrecio.getText().trim().replace(',', '.'));
            if (capacidad <= 0 || precio <= 0) {
                mostrarError("La capacidad y el precio deben ser mayores que cero.");
                return false;
            }
        } catch (NumberFormatException e) {
            mostrarError("La capacidad debe ser un número entero y el precio un número válido.");
            return false;
        }
        if ("Estándar".equals(comboCategoria.getValue())) {
            if (txtExtra.getText() == null || txtExtra.getText().trim().isEmpty()) {
                mostrarError("Escribe el tipo de cama para una habitación Estándar.");
                txtExtra.requestFocus();
                return false;
            }
        } else if (comboExtra.getValue() == null) {
            mostrarError("Indica si la habitación tiene el extra correspondiente.");
            comboExtra.requestFocus();
            return false;
        }
        if (habitacionSeleccionada != null
                && !habitacionSeleccionada.getCategoria().equals(comboCategoria.getValue())) {
            mostrarError("Para cambiar la categoría, elimina la habitación y vuelve a registrarla con el nuevo tipo.");
            comboCategoria.requestFocus();
            return false;
        }
        return true;
    }

    private void registrarHabitacion() {
        if (!validarCampos()) return;
        try {
            habitacionCtrl.registrarHabitacion(crearDesdeFormulario());
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Habitación registrada en " + hotelActivo.getNombre() + ".");
        } catch (Exception e) {
            mostrarError("No se pudo registrar la habitación: " + e.getMessage());
        }
    }

    private void actualizarHabitacion() {
        if (habitacionSeleccionada == null) {
            mostrarError("Selecciona una habitación de la tabla antes de actualizar.");
            return;
        }
        if (!validarCampos()) return;
        try {
            Habitacion editada = crearDesdeFormulario();
            editada.setIdHabitacion(habitacionSeleccionada.getIdHabitacion());
            habitacionCtrl.actualizarHabitacion(editada);
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Habitación actualizada correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo actualizar la habitación: " + e.getMessage());
        }
    }

    private void eliminarHabitacion() {
        if (habitacionSeleccionada == null) {
            mostrarError("Selecciona una habitación de la tabla antes de eliminar.");
            return;
        }
        if (!VistaUtil.confirmar("Confirmar eliminación",
                "¿Seguro que deseas eliminar la habitación " + habitacionSeleccionada.getNumero() + "?")) {
            return;
        }
        try {
            habitacionCtrl.eliminarHabitacion(habitacionSeleccionada.getNumero());
            limpiarFormulario();
            cargarDatos();
            mostrarOk("Habitación eliminada correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo eliminar la habitación: " + e.getMessage());
        }
    }

    private void cargarDatos() {
        try {
            datosHabitaciones.setAll(habitacionCtrl.obtenerHabitacionesDelHotel());
            limpiarMensaje();
        } catch (Exception e) {
            mostrarError("No se pudieron cargar las habitaciones: " + e.getMessage());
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
        habitacionSeleccionada = null;
        txtNumero.clear();
        txtNumero.setDisable(false);
        txtCapacidad.clear();
        txtPrecio.clear();
        comboCategoria.setValue(null);
        txtExtra.clear();
        comboExtra.setValue(null);
        tablaHabitaciones.getSelectionModel().clearSelection();
        actualizarCampoExtra();
        limpiarMensaje();
    }
}
