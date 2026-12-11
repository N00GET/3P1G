package grupofp.vista;

import grupofp.controlador.ClienteController;
import grupofp.controlador.HabitacionController;
import grupofp.controlador.HotelController;
import grupofp.controlador.ReservasController;
import grupofp.dao.ClienteDAO;
import grupofp.dao.DAOFactory;
import grupofp.dao.HabitacionDAO;
import grupofp.dao.HotelDAO;
import grupofp.dao.ReservaDAO;
import grupofp.modelo.Hotel;
import grupofp.dao.JPAUtil;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.util.List;

public class AppFX extends Application {

    private HotelDAO hotelDAO;
    private ClienteDAO clienteDAO;
    private HabitacionDAO habitacionDAO;
    private ReservaDAO reservaDAO;

    private HotelController hotelCtrl;
    private ClienteController clienteCtrl;
    private HabitacionController habitacionCtrl;
    private ReservasController reservasCtrl;

    private Hotel hotelActivo;
    private BorderPane root;
    private Label lblEstado;
    private ComboBox<Hotel> comboHoteles;
    private String seccionActual = "INICIO";

    private Button btnHoteles;
    private Button btnClientes;
    private Button btnHabitaciones;
    private Button btnReservas;

    @Override
    public void start(Stage primaryStage) {
        try {
            JPAUtil.getEntityManager().close();
            DAOFactory factory = DAOFactory.getDAOFactory(DAOFactory.JPA);

            this.hotelDAO = factory.getHotelDAO();
            this.clienteDAO = factory.getClienteDAO();
            this.habitacionDAO = factory.getHabitacionDAO();
            this.reservaDAO = factory.getReservaDAO();

            this.hotelCtrl = new HotelController(hotelDAO);
            this.clienteCtrl = new ClienteController(clienteDAO);

            this.root = new BorderPane();
            this.lblEstado = new Label("Selecciona un hotel para operar");

            root.setTop(crearBarraSuperior());
            root.setCenter(crearPanelBienvenida());
            root.setBottom(crearBarraEstado());

            Scene scene = new Scene(root, 1050, 680);
            primaryStage.setTitle("Gestión Cadena Hotelera - JavaFX");
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (Exception e) {
            VistaUtil.mostrarError("Error de inicialización", "No se pudo arrancar la aplicación", e.getMessage());
        }
    }

    private HBox crearBarraSuperior() throws Exception {
        Label lblLogo = new Label("CADENA HOTELERA");
        lblLogo.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        btnHoteles = new Button("Hoteles");
        btnClientes = new Button("Clientes");
        btnHabitaciones = new Button("Habitaciones");
        btnReservas = new Button("Reservas");

        btnHoteles.setOnAction(e -> abrirHoteles());
        btnClientes.setOnAction(e -> abrirClientes());
        btnHabitaciones.setOnAction(e -> abrirHabitaciones());
        btnReservas.setOnAction(e -> abrirReservas());

        Region espaciador = new Region();
        HBox.setHgrow(espaciador, Priority.ALWAYS);

        Label lblSelector = new Label("Hotel activo:");
        comboHoteles = new ComboBox<>();
        comboHoteles.setConverter(new StringConverter<>() {
            @Override
            public String toString(Hotel h) {
                return (h == null) ? "" : h.getIdHotel() + " - " + h.getNombre() + " (" + h.getCiudad() + ")";
            }

            @Override
            public Hotel fromString(String s) {
                return null;
            }
        });

        comboHoteles.setOnAction(e -> seleccionarHotel(comboHoteles.getValue()));
        recargarComboHoteles();

        HBox barra = new HBox(10, lblLogo, btnHoteles, btnClientes, btnHabitaciones, btnReservas, espaciador, lblSelector, comboHoteles);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setPadding(new Insets(12));
        barra.setStyle("-fx-background-color: #e9ecef; -fx-border-color: #ced4da; -fx-border-width: 0 0 1 0;");
        return barra;
    }

    public void recargarComboHoteles() {
        try {
            Hotel previo = hotelActivo;
            List<Hotel> hoteles = hotelCtrl.obtenerTodosLosHoteles();
            comboHoteles.setItems(FXCollections.observableArrayList(hoteles));

            if (hoteles.isEmpty()) {
                hotelActivo = null;
                lblEstado.setText("No hay hoteles registrados. Crea uno en la sección Hoteles.");
                return;
            }

            if (previo != null) {
                for (Hotel h : hoteles) {
                    if (h.getIdHotel() == previo.getIdHotel()) {
                        comboHoteles.getSelectionModel().select(h);
                        seleccionarHotel(h);
                        return;
                    }
                }
            }
            comboHoteles.getSelectionModel().selectFirst();
            seleccionarHotel(comboHoteles.getValue());
        } catch (Exception e) {
            VistaUtil.mostrarError("Error al cargar hoteles", "No se pudo consultar la lista de hoteles", e.getMessage());
        }
    }

    private void seleccionarHotel(Hotel hotel) {
        if (hotel == null) return;
        this.hotelActivo = hotel;
        this.habitacionCtrl = new HabitacionController(habitacionDAO, hotel.getIdHotel());
        this.reservasCtrl = new ReservasController(reservaDAO, clienteDAO, habitacionDAO, hotel.getIdHotel());
        this.lblEstado.setText("Hotel activo: " + hotel.getNombre() + " [ID: " + hotel.getIdHotel() + "]");

        if ("HABITACIONES".equals(seccionActual)) {
            abrirHabitaciones();
        } else if ("RESERVAS".equals(seccionActual)) {
            abrirReservas();
        }
    }

    private void abrirHoteles() {
        seccionActual = "HOTELES";
        marcarBotonActivo(btnHoteles);
        root.setCenter(new HotelesFXView(hotelCtrl, this::recargarComboHoteles).getVista());
        lblEstado.setText("Módulo activo: Hoteles");
    }

    private void abrirClientes() {
        seccionActual = "CLIENTES";
        marcarBotonActivo(btnClientes);
        root.setCenter(new ClientesFXView(clienteCtrl).getVista());
        lblEstado.setText("Módulo activo: Clientes");
    }

    private void abrirHabitaciones() {
        if (!validarHotelSeleccionado()) return;
        seccionActual = "HABITACIONES";
        marcarBotonActivo(btnHabitaciones);
        root.setCenter(new HabitacionesFXView(habitacionCtrl, hotelActivo).getVista());
        lblEstado.setText("Módulo activo: Habitaciones (" + hotelActivo.getNombre() + ")");
    }

    private void abrirReservas() {
        if (!validarHotelSeleccionado()) return;
        seccionActual = "RESERVAS";
        marcarBotonActivo(btnReservas);
        root.setCenter(new ReservasFXView(reservasCtrl, hotelActivo).getVista());
        lblEstado.setText("Módulo activo: Reservas (" + hotelActivo.getNombre() + ")");
    }

    private void marcarBotonActivo(Button activo) {
        String normal = "";
        String resaltado = "-fx-background-color: #0d6efd; -fx-text-fill: white; -fx-font-weight: bold;";
        btnHoteles.setStyle(normal);
        btnClientes.setStyle(normal);
        btnHabitaciones.setStyle(normal);
        btnReservas.setStyle(normal);
        activo.setStyle(resaltado);
    }

    private boolean validarHotelSeleccionado() {
        if (hotelActivo == null) {
            VistaUtil.mostrarError("Hotel no seleccionado", "Debes seleccionar o crear un hotel primero", "Elige un hotel en el desplegable superior.");
            return false;
        }
        return true;
    }

    private VBox crearPanelBienvenida() {
        Label titulo = new Label("Panel Principal - Arquitectura MVC con JavaFX");
        titulo.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label subtitulo = new Label("Controladores conectados a JPA / Hibernate. Selecciona una sección en la barra superior.");
        VBox centro = new VBox(10, titulo, subtitulo);
        centro.setAlignment(Pos.CENTER);
        return centro;
    }

    private HBox crearBarraEstado() {
        HBox pie = new HBox(lblEstado);
        pie.setPadding(new Insets(8, 12, 8, 12));
        pie.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-width: 1 0 0 0;");
        return pie;
    }

    @Override
    public void stop() {
        JPAUtil.cerrar();
    }
}