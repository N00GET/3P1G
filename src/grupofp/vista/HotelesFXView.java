package grupofp.vista;

import grupofp.controlador.HotelController;
import grupofp.modelo.Hotel;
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

public class HotelesFXView {

    private static final String CLASE_CAMPO_ERROR = "campo-error";

    private final HotelController hotelCtrl;
    private final Runnable alCambiarHoteles;

    private final ObservableList<Hotel> datosHoteles = FXCollections.observableArrayList();
    private TableView<Hotel> tablaHoteles;
    private TextField txtNombre;
    private TextField txtCiudad;
    private Label lblMensaje;
    private Hotel hotelSeleccionado;

    public HotelesFXView(HotelController hotelCtrl, Runnable alCambiarHoteles) {
        this.hotelCtrl = hotelCtrl;
        this.alCambiarHoteles = alCambiarHoteles;
    }

    public VBox getVista() {
        VBox panel = new VBox(16);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("panel");

        tablaHoteles = crearTabla();
        GridPane formulario = crearFormulario();
        HBox botonera = crearBotonera();

        lblMensaje = new Label();
        lblMensaje.setWrapText(true);

        VBox.setVgrow(tablaHoteles, Priority.ALWAYS);
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Gestión de Hoteles"),
                tablaHoteles,
                formulario,
                botonera,
                lblMensaje
        );

        cargarDatos();
        return panel;
    }

    private TableView<Hotel> crearTabla() {
        TableView<Hotel> tabla = new TableView<>(datosHoteles);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        TableColumn<Hotel, Integer> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(new PropertyValueFactory<>("idHotel"));
        colId.setMaxWidth(90);

        TableColumn<Hotel, String> colNombre = new TableColumn<>("Nombre del Hotel");
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));

        TableColumn<Hotel, String> colCiudad = new TableColumn<>("Ciudad");
        colCiudad.setCellValueFactory(new PropertyValueFactory<>("ciudad"));

        tabla.getColumns().addAll(colId, colNombre, colCiudad);

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            hotelSeleccionado = actual;
            limpiarEstilosError();
            limpiarMensaje();
            if (actual != null) {
                txtNombre.setText(actual.getNombre());
                txtCiudad.setText(actual.getCiudad());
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

        Label lblCiudad = new Label("Ciudad *");
        lblCiudad.getStyleClass().add("etiqueta");

        txtNombre = new TextField();
        txtNombre.setPromptText("Ej. Hotel Madrid Centro");
        txtNombre.setPrefWidth(260);
        txtNombre.textProperty().addListener((obs, oldVal, newVal) -> quitarErrorCampo(txtNombre));

        txtCiudad = new TextField();
        txtCiudad.setPromptText("Ej. Madrid");
        txtCiudad.setPrefWidth(260);
        txtCiudad.textProperty().addListener((obs, oldVal, newVal) -> quitarErrorCampo(txtCiudad));

        grid.add(lblNombre, 0, 0);
        grid.add(txtNombre, 1, 0);
        grid.add(lblCiudad, 2, 0);
        grid.add(txtCiudad, 3, 0);

        return grid;
    }

    private HBox crearBotonera() {
        Button btnLimpiar = new Button("Limpiar selección");
        btnLimpiar.getStyleClass().add("boton-secundario");

        Button btnCrear = new Button("Registrar hotel");
        btnCrear.getStyleClass().add("boton-primario");

        Button btnActualizar = new Button("Actualizar seleccionado");
        btnActualizar.getStyleClass().add("boton-secundario");

        Button btnEliminar = new Button("Eliminar seleccionado");
        btnEliminar.getStyleClass().add("boton-peligro");

        btnLimpiar.setOnAction(e -> limpiarFormulario());
        btnCrear.setOnAction(e -> registrarHotel());
        btnActualizar.setOnAction(e -> actualizarHotel());
        btnEliminar.setOnAction(e -> eliminarHotel());

        return new HBox(10, btnLimpiar, btnCrear, btnActualizar, btnEliminar);
    }

    private boolean validarCamposObligatorios() {
        limpiarEstilosError();

        String nombre = txtNombre.getText() != null ? txtNombre.getText().trim() : "";
        String ciudad = txtCiudad.getText() != null ? txtCiudad.getText().trim() : "";

        boolean nombreVacio = nombre.isEmpty();
        boolean ciudadVacia = ciudad.isEmpty();

        if (nombreVacio) {
            marcarErrorCampo(txtNombre);
        }
        if (ciudadVacia) {
            marcarErrorCampo(txtCiudad);
        }

        if (nombreVacio && ciudadVacia) {
            mostrarError("Completa los campos obligatorios marcados en rojo: Nombre y Ciudad.");
            txtNombre.requestFocus();
            return false;
        }
        if (nombreVacio) {
            mostrarError("El campo Nombre es obligatorio antes de guardar.");
            txtNombre.requestFocus();
            return false;
        }
        if (ciudadVacia) {
            mostrarError("El campo Ciudad es obligatorio antes de guardar.");
            txtCiudad.requestFocus();
            return false;
        }

        return true;
    }

    private void marcarErrorCampo(TextField campo) {
        if (!campo.getStyleClass().contains(CLASE_CAMPO_ERROR)) {
            campo.getStyleClass().add(CLASE_CAMPO_ERROR);
        }
    }

    private void quitarErrorCampo(TextField campo) {
        campo.getStyleClass().remove(CLASE_CAMPO_ERROR);
        if (!txtNombre.getStyleClass().contains(CLASE_CAMPO_ERROR)
                && !txtCiudad.getStyleClass().contains(CLASE_CAMPO_ERROR)) {
            limpiarMensaje();
        }
    }

    private void limpiarEstilosError() {
        txtNombre.getStyleClass().remove(CLASE_CAMPO_ERROR);
        txtCiudad.getStyleClass().remove(CLASE_CAMPO_ERROR);
    }

    private void cargarDatos() {
        try {
            datosHoteles.setAll(hotelCtrl.obtenerTodosLosHoteles());
        } catch (Exception e) {
            mostrarError("No se pudieron obtener los hoteles: " + e.getMessage());
            VistaUtil.mostrarError("Error de carga", "No se pudieron obtener los hoteles", e.getMessage());
        }
    }

    private void registrarHotel() {
        if (!validarCamposObligatorios()) {
            return;
        }

        try {
            Hotel nuevoHotel = new Hotel();
            nuevoHotel.setNombre(txtNombre.getText().trim());
            nuevoHotel.setCiudad(txtCiudad.getText().trim());

            hotelCtrl.registrarHotel(nuevoHotel);
            limpiarFormulario();
            cargarDatos();
            if (alCambiarHoteles != null) {
                alCambiarHoteles.run();
            }
            mostrarOk("Hotel registrado correctamente en MySQL.");
        } catch (Exception e) {
            mostrarError("No se pudo guardar el hotel: " + e.getMessage());
            VistaUtil.mostrarError("Error al registrar", "No se pudo guardar el hotel", e.getMessage());
        }
    }

    private void actualizarHotel() {
        if (hotelSeleccionado == null) {
            mostrarError("Selecciona un hotel de la tabla antes de actualizar.");
            VistaUtil.mostrarError("Sin selección", "Selecciona un hotel en la tabla", "Haz clic sobre la fila que quieres modificar.");
            return;
        }
        if (!validarCamposObligatorios()) {
            return;
        }

        try {
            Hotel hotelEditado = new Hotel();
            hotelEditado.setIdHotel(hotelSeleccionado.getIdHotel());
            hotelEditado.setNombre(txtNombre.getText().trim());
            hotelEditado.setCiudad(txtCiudad.getText().trim());

            hotelCtrl.actualizarHotel(hotelEditado);
            limpiarFormulario();
            cargarDatos();
            if (alCambiarHoteles != null) {
                alCambiarHoteles.run();
            }
            mostrarOk("Hotel actualizado correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo actualizar el hotel: " + e.getMessage());
            VistaUtil.mostrarError("Error al actualizar", "No se pudo actualizar el hotel", e.getMessage());
        }
    }

    private void eliminarHotel() {
        if (hotelSeleccionado == null) {
            mostrarError("Selecciona un hotel de la tabla antes de eliminar.");
            VistaUtil.mostrarError("Sin selección", "Selecciona un hotel en la tabla", "Haz clic sobre la fila que quieres eliminar.");
            return;
        }

        boolean confirmado = VistaUtil.confirmar(
                "Confirmar eliminación",
                "¿Seguro que deseas eliminar el hotel '" + hotelSeleccionado.getNombre() + "'?"
        );
        if (!confirmado) return;

        try {
            hotelCtrl.eliminarHotel(hotelSeleccionado.getIdHotel());
            limpiarFormulario();
            cargarDatos();
            if (alCambiarHoteles != null) {
                alCambiarHoteles.run();
            }
            mostrarOk("Hotel eliminado de la base de datos.");
        } catch (Exception e) {
            mostrarError("No se pudo eliminar el hotel: " + e.getMessage());
            VistaUtil.mostrarError("Error al eliminar", "No se pudo eliminar el hotel", e.getMessage());
        }
    }

    private void mostrarError(String texto) {
        lblMensaje.getStyleClass().removeAll("mensaje-ok");
        if (!lblMensaje.getStyleClass().contains("mensaje-error")) {
            lblMensaje.getStyleClass().add("mensaje-error");
        }
        lblMensaje.setText(texto);
    }

    private void mostrarOk(String texto) {
        lblMensaje.getStyleClass().removeAll("mensaje-error");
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
        hotelSeleccionado = null;
        txtNombre.clear();
        txtCiudad.clear();
        limpiarEstilosError();
        limpiarMensaje();
        tablaHoteles.getSelectionModel().clearSelection();
    }
}