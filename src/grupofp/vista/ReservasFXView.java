package grupofp.vista;

import grupofp.controlador.ReservasController;
import grupofp.modelo.Cliente;
import grupofp.modelo.Habitacion;
import grupofp.modelo.Hotel;
import grupofp.modelo.Reserva;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Persona 4 (Producto 5): módulo gráfico completo de Reservas.
 * - Tabla con las reservas del hotel activo y filtros (cliente, fecha de entrada, fecha de salida).
 * - Formulario con ComboBox de clientes, DatePicker de entrada/salida y ComboBox de
 *   habitaciones disponibles para esas fechas.
 * - Alta, actualización y baja contra ReservasController (que persiste con JPA/Hibernate en MySQL).
 * Regla MVC: esta vista no importa jakarta.persistence ni grupofp.dao.
 */
public class ReservasFXView {

    private static final String CLASE_CAMPO_ERROR = "campo-error";
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale ES = Locale.forLanguageTag("es-ES");

    private final ReservasController reservasCtrl;
    private final Hotel hotelActivo;

    private final ObservableList<Reserva> datosReservas = FXCollections.observableArrayList();
    private TableView<Reserva> tablaReservas;

    // Formulario
    private ComboBox<Cliente> comboCliente;
    private DatePicker dpEntrada;
    private DatePicker dpSalida;
    private ComboBox<Habitacion> comboHabitacion;
    private TextField txtPersonas;
    private Label lblImporte;
    private Label lblModo;

    // Filtros
    private ComboBox<Cliente> filtroCliente;
    private DatePicker filtroEntrada;
    private DatePicker filtroSalida;
    private Label lblContador;

    private Label lblMensaje;
    private Reserva reservaSeleccionada;
    private boolean cargandoFormulario = false;

    public ReservasFXView(ReservasController reservasCtrl, Hotel hotelActivo) {
        this.reservasCtrl = reservasCtrl;
        this.hotelActivo = hotelActivo;
    }

    public VBox getVista() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("panel");

        tablaReservas = crearTabla();
        VBox.setVgrow(tablaReservas, Priority.ALWAYS);

        lblMensaje = new Label();
        lblMensaje.setWrapText(true);

        panel.getChildren().addAll(
                VistaUtil.crearTitulo("Gestión de Reservas - " + hotelActivo.getNombre()),
                crearBarraFiltros(),
                tablaReservas,
                crearFormulario(),
                crearBotonera(),
                lblMensaje
        );

        cargarClientes();
        cargarReservas();
        return panel;
    }

    // ------------------------------------------------------------------ tabla

    private TableView<Reserva> crearTabla() {
        TableView<Reserva> tabla = new TableView<>(datosReservas);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay reservas para mostrar."));

        TableColumn<Reserva, Number> colId = new TableColumn<>("ID");
        colId.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getIdReserva()));
        colId.setMaxWidth(70);

        TableColumn<Reserva, String> colCliente = new TableColumn<>("Cliente");
        colCliente.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getCliente().getNombre() + " " + c.getValue().getCliente().getApellido()));

        TableColumn<Reserva, String> colHabitacion = new TableColumn<>("Habitación");
        colHabitacion.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getHabitaciones().stream()
                        .map(h -> h.getNumero() + " (" + h.getCategoria() + ")")
                        .collect(Collectors.joining(", "))));

        TableColumn<Reserva, String> colEntrada = new TableColumn<>("Entrada");
        colEntrada.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaEntrada().format(FORMATO_FECHA)));
        colEntrada.setMaxWidth(110);

        TableColumn<Reserva, String> colSalida = new TableColumn<>("Salida");
        colSalida.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFechaSalida().format(FORMATO_FECHA)));
        colSalida.setMaxWidth(110);

        TableColumn<Reserva, Number> colNoches = new TableColumn<>("Noches");
        colNoches.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getNoches()));
        colNoches.setMaxWidth(80);

        TableColumn<Reserva, Number> colPersonas = new TableColumn<>("Personas");
        colPersonas.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getCantidadPersonas()));
        colPersonas.setMaxWidth(90);

        // Se muestra el importe_total guardado en MySQL (permite comprobar la persistencia del cálculo)
        TableColumn<Reserva, String> colTotal = new TableColumn<>("Total");
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(
                String.format(ES, "%.2f €", c.getValue().getImporteTotal())));

        tabla.getColumns().addAll(colId, colCliente, colHabitacion, colEntrada, colSalida, colNoches, colPersonas, colTotal);

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            reservaSeleccionada = actual;
            limpiarErrores();
            limpiarMensaje();
            if (actual != null) {
                cargarEnFormulario(actual);
            }
        });
        return tabla;
    }

    // ---------------------------------------------------------------- filtros

    private VBox crearBarraFiltros() {
        filtroCliente = new ComboBox<>();
        filtroCliente.setPromptText("Cliente");
        filtroCliente.setConverter(convertidorCliente());
        filtroCliente.setPrefWidth(230);

        filtroEntrada = new DatePicker();
        filtroEntrada.setPromptText("Fecha de entrada");
        filtroSalida = new DatePicker();
        filtroSalida.setPromptText("Fecha de salida");

        Button btnFiltrar = new Button("Filtrar");
        btnFiltrar.getStyleClass().add("boton-primario");
        btnFiltrar.setOnAction(e -> {
            limpiarFormulario();
            cargarReservas();
        });

        Button btnTodas = new Button("Mostrar todas");
        btnTodas.getStyleClass().add("boton-secundario");
        btnTodas.setOnAction(e -> {
            filtroCliente.getSelectionModel().clearSelection();
            filtroCliente.setValue(null);
            filtroEntrada.setValue(null);
            filtroSalida.setValue(null);
            limpiarFormulario();
            cargarReservas();
        });

        lblContador = new Label();
        lblContador.getStyleClass().add("subtitulo-seccion");

        HBox fila = new HBox(10, etiqueta("Filtrar por:"), filtroCliente, filtroEntrada, filtroSalida, btnFiltrar, btnTodas);
        fila.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return new VBox(6, fila, lblContador);
    }

    // ------------------------------------------------------------- formulario

    private GridPane crearFormulario() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        lblModo = new Label("Nueva reserva");
        lblModo.getStyleClass().add("subtitulo-seccion");

        comboCliente = new ComboBox<>();
        comboCliente.setPromptText("Selecciona un cliente");
        comboCliente.setConverter(convertidorCliente());
        comboCliente.setPrefWidth(260);
        comboCliente.valueProperty().addListener((o, a, n) -> quitarError(comboCliente));

        dpEntrada = new DatePicker();
        dpEntrada.setPromptText("dd/mm/aaaa");
        dpEntrada.setPrefWidth(160);
        dpEntrada.valueProperty().addListener((o, a, n) -> {
            quitarError(dpEntrada);
            actualizarHabitacionesDisponibles();
        });

        dpSalida = new DatePicker();
        dpSalida.setPromptText("dd/mm/aaaa");
        dpSalida.setPrefWidth(160);
        dpSalida.valueProperty().addListener((o, a, n) -> {
            quitarError(dpSalida);
            actualizarHabitacionesDisponibles();
        });

        comboHabitacion = new ComboBox<>();
        comboHabitacion.setPromptText("Elige fechas primero");
        comboHabitacion.setConverter(convertidorHabitacion());
        comboHabitacion.setPrefWidth(320);
        comboHabitacion.valueProperty().addListener((o, a, n) -> {
            quitarError(comboHabitacion);
            actualizarImporte();
        });

        txtPersonas = new TextField();
        txtPersonas.setPromptText("Ej. 2");
        txtPersonas.setPrefWidth(100);
        txtPersonas.textProperty().addListener((o, a, n) -> quitarError(txtPersonas));

        lblImporte = new Label("—");
        lblImporte.getStyleClass().add("kpi-sub");

        grid.add(lblModo, 0, 0, 4, 1);
        grid.add(etiqueta("Cliente *"), 0, 1);
        grid.add(comboCliente, 1, 1);
        grid.add(etiqueta("Entrada *"), 2, 1);
        grid.add(dpEntrada, 3, 1);
        grid.add(etiqueta("Habitación *"), 0, 2);
        grid.add(comboHabitacion, 1, 2);
        grid.add(etiqueta("Salida *"), 2, 2);
        grid.add(dpSalida, 3, 2);
        grid.add(etiqueta("Personas *"), 0, 3);
        grid.add(txtPersonas, 1, 3);
        grid.add(etiqueta("Importe estimado"), 2, 3);
        grid.add(lblImporte, 3, 3);
        return grid;
    }

    private HBox crearBotonera() {
        Button btnLimpiar = new Button("Limpiar selección");
        btnLimpiar.getStyleClass().add("boton-secundario");
        Button btnCrear = new Button("Registrar reserva");
        btnCrear.getStyleClass().add("boton-primario");
        Button btnActualizar = new Button("Actualizar seleccionada");
        btnActualizar.getStyleClass().add("boton-secundario");
        Button btnEliminar = new Button("Eliminar seleccionada");
        btnEliminar.getStyleClass().add("boton-peligro");

        btnLimpiar.setOnAction(e -> limpiarFormulario());
        btnCrear.setOnAction(e -> registrarReserva());
        btnActualizar.setOnAction(e -> actualizarReserva());
        btnEliminar.setOnAction(e -> eliminarReserva());

        return new HBox(10, btnLimpiar, btnCrear, btnActualizar, btnEliminar);
    }

    // ------------------------------------------------------------------ datos

    private void cargarClientes() {
        try {
            List<Cliente> clientes = reservasCtrl.obtenerTodosLosClientes();
            comboCliente.setItems(FXCollections.observableArrayList(clientes));
            filtroCliente.setItems(FXCollections.observableArrayList(clientes));
        } catch (Exception e) {
            mostrarError("No se pudieron cargar los clientes: " + e.getMessage());
        }
    }

    /** Carga la tabla aplicando los filtros activos (siempre limitada al hotel activo). */
    private void cargarReservas() {
        try {
            Cliente cli = filtroCliente.getValue();
            LocalDate entrada = filtroEntrada.getValue();
            LocalDate salida = filtroSalida.getValue();

            List<Reserva> base;
            if (cli != null) {
                base = reservasCtrl.obtenerReservasPorCliente(cli.getIdCliente());
            } else if (entrada != null) {
                base = reservasCtrl.obtenerReservasPorFechaEntrada(entrada);
            } else if (salida != null) {
                base = reservasCtrl.obtenerReservasPorFechaSalida(salida);
            } else {
                base = reservasCtrl.obtenerReservasPorHotel(hotelActivo.getIdHotel());
            }

            List<Reserva> resultado = base.stream()
                    .filter(r -> r.getHotel().getIdHotel() == hotelActivo.getIdHotel())
                    .filter(r -> entrada == null || r.getFechaEntrada().equals(entrada))
                    .filter(r -> salida == null || r.getFechaSalida().equals(salida))
                    .collect(Collectors.toList());

            datosReservas.setAll(resultado);
            boolean hayFiltro = cli != null || entrada != null || salida != null;
            lblContador.setText(resultado.size() + (resultado.size() == 1 ? " reserva" : " reservas")
                    + (hayFiltro ? " (filtradas)" : " en este hotel"));
        } catch (Exception e) {
            mostrarError("No se pudieron obtener las reservas: " + e.getMessage());
            VistaUtil.mostrarError("Error de carga", "No se pudieron obtener las reservas", e.getMessage());
        }
    }

    /** Recalcula el desplegable de habitaciones libres para el rango de fechas elegido. */
    private void actualizarHabitacionesDisponibles() {
        if (cargandoFormulario) return;

        Habitacion previa = comboHabitacion.getValue();
        LocalDate entrada = dpEntrada.getValue();
        LocalDate salida = dpSalida.getValue();

        if (entrada == null || salida == null) {
            comboHabitacion.getItems().clear();
            comboHabitacion.setPromptText("Elige fechas primero");
            actualizarImporte();
            return;
        }
        if (!salida.isAfter(entrada)) {
            comboHabitacion.getItems().clear();
            comboHabitacion.setPromptText("La salida debe ser posterior a la entrada");
            actualizarImporte();
            return;
        }

        try {
            List<Habitacion> libres = new ArrayList<>(reservasCtrl.obtenerHabitacionesDisponibles(entrada, salida));

            // Al editar, la habitación de la propia reserva cuenta como libre para ella misma
            if (reservaSeleccionada != null) {
                for (Habitacion propia : reservaSeleccionada.getHabitaciones()) {
                    if (libres.stream().noneMatch(h -> h.getIdHabitacion() == propia.getIdHabitacion())) {
                        libres.add(propia);
                    }
                }
            }

            comboHabitacion.setItems(FXCollections.observableArrayList(libres));
            comboHabitacion.setPromptText(libres.isEmpty()
                    ? "No hay habitaciones libres en esas fechas" : "Selecciona una habitación");

            if (previa != null) {
                libres.stream().filter(h -> h.getIdHabitacion() == previa.getIdHabitacion())
                        .findFirst().ifPresent(comboHabitacion::setValue);
            }
        } catch (Exception e) {
            comboHabitacion.getItems().clear();
            mostrarError("No se pudo consultar la disponibilidad: " + e.getMessage());
        }
        actualizarImporte();
    }

    private void actualizarImporte() {
        Habitacion h = comboHabitacion.getValue();
        LocalDate entrada = dpEntrada.getValue();
        LocalDate salida = dpSalida.getValue();
        if (h == null || entrada == null || salida == null || !salida.isAfter(entrada)) {
            lblImporte.setText("—");
            return;
        }
        long noches = ChronoUnit.DAYS.between(entrada, salida);
        lblImporte.setText(String.format(ES, "%d noche(s) x %.2f € = %.2f €",
                noches, h.getPrecioNoche(), noches * h.getPrecioNoche()));
    }

    private void cargarEnFormulario(Reserva r) {
        cargandoFormulario = true;
        try {
            comboCliente.getItems().stream()
                    .filter(c -> c.getIdCliente() == r.getCliente().getIdCliente())
                    .findFirst().ifPresent(comboCliente::setValue);
            comboCliente.setDisable(true); // el cliente de una reserva no se cambia al actualizar
            dpEntrada.setValue(r.getFechaEntrada());
            dpSalida.setValue(r.getFechaSalida());
            txtPersonas.setText(String.valueOf(r.getCantidadPersonas()));
            lblModo.setText("Editando reserva #" + r.getIdReserva());
        } finally {
            cargandoFormulario = false;
        }

        actualizarHabitacionesDisponibles();
        if (!r.getHabitaciones().isEmpty()) {
            int idHab = r.getHabitaciones().get(0).getIdHabitacion();
            comboHabitacion.getItems().stream().filter(h -> h.getIdHabitacion() == idHab)
                    .findFirst().ifPresent(comboHabitacion::setValue);
        }
        actualizarImporte();
    }

    // ---------------------------------------------------------------- acciones

    private void registrarReserva() {
        if (!validarFormulario()) return;

        try {
            Habitacion hab = comboHabitacion.getValue();
            List<Habitacion> habitaciones = new ArrayList<>();
            habitaciones.add(hab);

            Reserva nueva = new Reserva(0, dpEntrada.getValue(), dpSalida.getValue(),
                    Integer.parseInt(txtPersonas.getText().trim()), hab.getPrecioNoche(),
                    habitaciones.size(), comboCliente.getValue(), hotelActivo, habitaciones);

            reservasCtrl.registrarReserva(nueva);
            limpiarFormulario();
            cargarReservas();
            mostrarOk("Reserva #" + nueva.getIdReserva() + " registrada y guardada en MySQL.");
        } catch (Exception e) {
            mostrarError("No se pudo registrar la reserva: " + e.getMessage());
            VistaUtil.mostrarError("Error al registrar", "No se pudo guardar la reserva", e.getMessage());
            actualizarHabitacionesDisponibles();
        }
    }

    private void actualizarReserva() {
        if (reservaSeleccionada == null) {
            mostrarError("Selecciona una reserva de la tabla antes de actualizar.");
            VistaUtil.mostrarError("Sin selección", "Selecciona una reserva en la tabla",
                    "Haz clic sobre la fila que quieres modificar.");
            return;
        }
        if (!validarFormulario()) return;

        try {
            Habitacion hab = comboHabitacion.getValue();
            List<Habitacion> habitaciones = new ArrayList<>();
            habitaciones.add(hab);

            Reserva editada = new Reserva(reservaSeleccionada.getIdReserva(), dpEntrada.getValue(),
                    dpSalida.getValue(), Integer.parseInt(txtPersonas.getText().trim()),
                    hab.getPrecioNoche(), habitaciones.size(), reservaSeleccionada.getCliente(),
                    reservaSeleccionada.getHotel(), habitaciones);

            int id = reservaSeleccionada.getIdReserva();
            reservasCtrl.actualizarReserva(editada);
            limpiarFormulario();
            cargarReservas();
            mostrarOk("Reserva #" + id + " actualizada correctamente.");
        } catch (Exception e) {
            mostrarError("No se pudo actualizar la reserva: " + e.getMessage());
            VistaUtil.mostrarError("Error al actualizar", "No se pudo actualizar la reserva", e.getMessage());
        }
    }

    private void eliminarReserva() {
        if (reservaSeleccionada == null) {
            mostrarError("Selecciona una reserva de la tabla antes de eliminar.");
            VistaUtil.mostrarError("Sin selección", "Selecciona una reserva en la tabla",
                    "Haz clic sobre la fila que quieres eliminar.");
            return;
        }
        int id = reservaSeleccionada.getIdReserva();
        if (!VistaUtil.confirmar("Confirmar eliminación",
                "¿Seguro que deseas eliminar la reserva #" + id + " de "
                        + reservaSeleccionada.getCliente().getNombre() + " "
                        + reservaSeleccionada.getCliente().getApellido() + "?")) {
            return;
        }
        try {
            reservasCtrl.eliminarReserva(id);
            limpiarFormulario();
            cargarReservas();
            mostrarOk("Reserva #" + id + " eliminada de la base de datos.");
        } catch (Exception e) {
            mostrarError("No se pudo eliminar la reserva: " + e.getMessage());
            VistaUtil.mostrarError("Error al eliminar", "No se pudo eliminar la reserva", e.getMessage());
        }
    }

    // -------------------------------------------------------------- validación

    private boolean validarFormulario() {
        limpiarErrores();
        List<String> faltan = new ArrayList<>();

        if (comboCliente.getValue() == null) {
            marcarError(comboCliente);
            faltan.add("Cliente");
        }
        if (dpEntrada.getValue() == null) {
            marcarError(dpEntrada);
            faltan.add("Entrada");
        }
        if (dpSalida.getValue() == null) {
            marcarError(dpSalida);
            faltan.add("Salida");
        }
        if (comboHabitacion.getValue() == null) {
            marcarError(comboHabitacion);
            faltan.add("Habitación");
        }

        int personas = 0;
        String txt = txtPersonas.getText() == null ? "" : txtPersonas.getText().trim();
        if (txt.isEmpty()) {
            marcarError(txtPersonas);
            faltan.add("Personas");
        } else {
            try {
                personas = Integer.parseInt(txt);
            } catch (NumberFormatException ex) {
                personas = -1;
            }
            if (personas <= 0) {
                marcarError(txtPersonas);
                mostrarError("El número de personas debe ser un entero mayor que cero.");
                txtPersonas.requestFocus();
                return false;
            }
        }

        if (!faltan.isEmpty()) {
            mostrarError("Completa los campos obligatorios marcados en rojo: " + String.join(", ", faltan) + ".");
            return false;
        }

        if (!dpSalida.getValue().isAfter(dpEntrada.getValue())) {
            marcarError(dpEntrada);
            marcarError(dpSalida);
            mostrarError("La fecha de salida debe ser posterior a la fecha de entrada.");
            return false;
        }

        int capacidad = comboHabitacion.getValue().getCapacidad();
        if (personas > capacidad) {
            marcarError(txtPersonas);
            mostrarError("La habitación seleccionada admite como máximo " + capacidad + " persona(s).");
            txtPersonas.requestFocus();
            return false;
        }
        return true;
    }

    private void marcarError(Control campo) {
        if (!campo.getStyleClass().contains(CLASE_CAMPO_ERROR)) {
            campo.getStyleClass().add(CLASE_CAMPO_ERROR);
        }
    }

    private void quitarError(Control campo) {
        campo.getStyleClass().remove(CLASE_CAMPO_ERROR);
    }

    private void limpiarErrores() {
        for (Control c : new Control[]{comboCliente, dpEntrada, dpSalida, comboHabitacion, txtPersonas}) {
            if (c != null) quitarError(c);
        }
    }

    // ------------------------------------------------------------------ varios

    private void limpiarFormulario() {
        reservaSeleccionada = null;
        cargandoFormulario = true;
        try {
            comboCliente.setDisable(false);
            comboCliente.setValue(null);
            dpEntrada.setValue(null);
            dpSalida.setValue(null);
            comboHabitacion.setValue(null);
            comboHabitacion.getItems().clear();
            comboHabitacion.setPromptText("Elige fechas primero");
            txtPersonas.clear();
            lblImporte.setText("—");
            lblModo.setText("Nueva reserva");
        } finally {
            cargandoFormulario = false;
        }
        limpiarErrores();
        limpiarMensaje();
        tablaReservas.getSelectionModel().clearSelection();
    }

    private Label etiqueta(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("etiqueta");
        return l;
    }

    private StringConverter<Cliente> convertidorCliente() {
        return new StringConverter<>() {
            @Override
            public String toString(Cliente c) {
                return c == null ? "" : c.getNombre() + " " + c.getApellido() + " (" + c.getEmail() + ")";
            }

            @Override
            public Cliente fromString(String s) {
                return null;
            }
        };
    }

    private StringConverter<Habitacion> convertidorHabitacion() {
        return new StringConverter<>() {
            @Override
            public String toString(Habitacion h) {
                return h == null ? "" : String.format(ES, "Hab. %s · %s · %d pers. · %.2f €/noche",
                        h.getNumero(), h.getCategoria(), h.getCapacidad(), h.getPrecioNoche());
            }

            @Override
            public Habitacion fromString(String s) {
                return null;
            }
        };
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
}
