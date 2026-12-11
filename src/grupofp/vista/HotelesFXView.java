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

    private final HotelController hotelCtrl;
    private final Runnable alCambiarHoteles;

    private final ObservableList<Hotel> datosHoteles = FXCollections.observableArrayList();
    private TableView<Hotel> tablaHoteles;
    private TextField txtNombre;
    private TextField txtCiudad;
    private Hotel hotelSeleccionado;

    public HotelesFXView(HotelController hotelCtrl, Runnable alCambiarHoteles) {
        this.hotelCtrl = hotelCtrl;
        this.alCambiarHoteles = alCambiarHoteles;
    }

    public VBox getVista() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));

        tablaHoteles = crearTabla();
        GridPane formulario = crearFormulario();
        HBox botonera = crearBotonera();

        VBox.setVgrow(tablaHoteles, Priority.ALWAYS);
        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Gestión de Hoteles"),
                tablaHoteles,
                formulario,
                botonera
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

        txtNombre = new TextField();
        txtNombre.setPromptText("Ej. Hotel Madrid Centro");
        txtNombre.setPrefWidth(260);

        txtCiudad = new TextField();
        txtCiudad.setPromptText("Ej. Madrid");
        txtCiudad.setPrefWidth(260);

        grid.add(new Label("Nombre:"), 0, 0);
        grid.add(txtNombre, 1, 0);
        grid.add(new Label("Ciudad:"), 2, 0);
        grid.add(txtCiudad, 3, 0);

        return grid;
    }

    private HBox crearBotonera() {
        Button btnLimpiar = new Button("Limpiar selección");
        Button btnCrear = new Button("Registrar hotel");
        Button btnActualizar = new Button("Actualizar seleccionado");
        Button btnEliminar = new Button("Eliminar seleccionado");

        btnLimpiar.setOnAction(e -> limpiarFormulario());
        btnCrear.setOnAction(e -> registrarHotel());
        btnActualizar.setOnAction(e -> actualizarHotel());
        btnEliminar.setOnAction(e -> eliminarHotel());

        return new HBox(10, btnLimpiar, btnCrear, btnActualizar, btnEliminar);
    }

    private void cargarDatos() {
        try {
            datosHoteles.setAll(hotelCtrl.obtenerTodosLosHoteles());
        } catch (Exception e) {
            VistaUtil.mostrarError("Error de carga", "No se pudieron obtener los hoteles", e.getMessage());
        }
    }

    private void registrarHotel() {
        try {
            Hotel nuevoHotel = new Hotel();
            nuevoHotel.setNombre(txtNombre.getText());
            nuevoHotel.setCiudad(txtCiudad.getText());

            hotelCtrl.registrarHotel(nuevoHotel);
            limpiarFormulario();
            cargarDatos();
            alCambiarHoteles.run();
            VistaUtil.mostrarInfo("Hotel registrado", "El hotel se ha guardado correctamente en MySQL.");
        } catch (Exception e) {
            VistaUtil.mostrarError("Error al registrar", "No se pudo guardar el hotel", e.getMessage());
        }
    }

    private void actualizarHotel() {
        if (hotelSeleccionado == null) {
            VistaUtil.mostrarError("Sin selección", "Selecciona un hotel en la tabla", "Haz clic sobre la fila que quieres modificar.");
            return;
        }
        try {
            Hotel hotelEditado = new Hotel();
            hotelEditado.setIdHotel(hotelSeleccionado.getIdHotel());
            hotelEditado.setNombre(txtNombre.getText());
            hotelEditado.setCiudad(txtCiudad.getText());

            hotelCtrl.actualizarHotel(hotelEditado);
            limpiarFormulario();
            cargarDatos();
            alCambiarHoteles.run();
            VistaUtil.mostrarInfo("Hotel actualizado", "Los datos del hotel se han modificado correctamente.");
        } catch (Exception e) {
            VistaUtil.mostrarError("Error al actualizar", "No se pudo actualizar el hotel", e.getMessage());
        }
    }

    private void eliminarHotel() {
        if (hotelSeleccionado == null) {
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
            alCambiarHoteles.run();
            VistaUtil.mostrarInfo("Hotel eliminado", "El hotel se ha eliminado de la base de datos.");
        } catch (Exception e) {
            VistaUtil.mostrarError("Error al eliminar", "No se pudo eliminar el hotel", e.getMessage());
        }
    }

    private void limpiarFormulario() {
        hotelSeleccionado = null;
        txtNombre.clear();
        txtCiudad.clear();
        tablaHoteles.getSelectionModel().clearSelection();
    }
}