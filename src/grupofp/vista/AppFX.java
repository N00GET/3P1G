package grupofp.vista;

import grupofp.controlador.ClienteController;
import grupofp.controlador.HabitacionController;
import grupofp.controlador.HotelController;
import grupofp.controlador.ReservasController;
import grupofp.dao.ClienteDAO;
import grupofp.dao.DAOFactory;
import grupofp.dao.HabitacionDAO;
import grupofp.dao.HotelDAO;
import grupofp.dao.JPAUtil;
import grupofp.dao.ReservaDAO;
import grupofp.modelo.Hotel;
import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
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

            Scene scene = new Scene(root, 1120, 720);
            Estilos.aplicar(scene);

            primaryStage.setTitle("Gestión Cadena Hotelera - JavaFX");
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (Exception e) {
            VistaUtil.mostrarError("Error de inicialización", "No se pudo arrancar la aplicación", e.getMessage());
        }
    }

    private HBox crearBarraSuperior() {
        Label lblLogo = new Label("CADENA HOTELERA");
        lblLogo.getStyleClass().add("titulo-app");

        btnHoteles = new Button("Hoteles");
        btnClientes = new Button("Clientes");
        btnHabitaciones = new Button("Habitaciones");
        btnReservas = new Button("Reservas");

        btnHoteles.getStyleClass().add("boton-nav");
        btnClientes.getStyleClass().add("boton-nav");
        btnHabitaciones.getStyleClass().add("boton-nav");
        btnReservas.getStyleClass().add("boton-nav");

        btnHoteles.setOnAction(e -> abrirHoteles());
        btnClientes.setOnAction(e -> abrirClientes());
        btnHabitaciones.setOnAction(e -> abrirHabitaciones());
        btnReservas.setOnAction(e -> abrirReservas());

        Region espaciador = new Region();
        HBox.setHgrow(espaciador, Priority.ALWAYS);

        Label lblSelector = new Label("Hotel activo:");
        lblSelector.getStyleClass().add("etiqueta-cabecera");

        comboHoteles = new ComboBox<>();
        comboHoteles.setPrefWidth(230);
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
        barra.getStyleClass().add("cabecera");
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

        if ("INICIO".equals(seccionActual)) {
            root.setCenter(crearPanelBienvenida());
        } else if ("HABITACIONES".equals(seccionActual)) {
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
        btnHoteles.getStyleClass().remove("boton-activo");
        btnClientes.getStyleClass().remove("boton-activo");
        btnHabitaciones.getStyleClass().remove("boton-activo");
        btnReservas.getStyleClass().remove("boton-activo");
        if (activo != null && !activo.getStyleClass().contains("boton-activo")) {
            activo.getStyleClass().add("boton-activo");
        }
    }

    private boolean validarHotelSeleccionado() {
        if (hotelActivo == null) {
            VistaUtil.mostrarError("Hotel no seleccionado", "Debes seleccionar o crear un hotel primero", "Elige un hotel en el desplegable superior.");
            return false;
        }
        return true;
    }

    private VBox crearPanelBienvenida() {
        VBox cabeceraSeccion = new VBox(4);

        Label titulo = new Label("Panel Principal");
        titulo.getStyleClass().add("titulo-seccion");

        Label subtitulo = new Label("Gestión de cadena hotelera conectada a JPA / Hibernate.");
        subtitulo.getStyleClass().add("subtitulo-seccion");

        cabeceraSeccion.getChildren().addAll(titulo, subtitulo);

        Region separador = new Region();
        HBox.setHgrow(separador, Priority.ALWAYS);

        Label badgeHotel = new Label(hotelActivo != null
                ? "Hotel activo: " + hotelActivo.getNombre() + " · " + hotelActivo.getCiudad()
                : "Sin hotel activo");
        badgeHotel.getStyleClass().add("badge-hotel");

        HBox filaSuperior = new HBox(12, cabeceraSeccion, separador, badgeHotel);
        filaSuperior.setAlignment(Pos.CENTER_LEFT);

        FlowPane tarjetas = new FlowPane(18, 18);
        tarjetas.getChildren().addAll(
                crearTarjeta("HOTELES REGISTRADOS", contarHoteles(), "Total en la cadena"),
                crearTarjeta("CLIENTES", "—", "Directorio de huéspedes"),
                crearTarjeta("HABITACIONES", "—", "Hotel seleccionado"),
                crearTarjeta("RESERVAS", "—", "Hotel seleccionado")
        );

        VBox centro = new VBox(22, filaSuperior, tarjetas);
        centro.setPadding(new Insets(26));
        return centro;
    }

    private VBox crearTarjeta(String titulo, String valor, String subtexto) {
        VBox card = new VBox(6);
        card.setPrefWidth(220);
        card.getStyleClass().add("tarjeta-kpi");

        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("kpi-titulo");

        Label lblValor = new Label(valor);
        lblValor.getStyleClass().add("kpi-valor");

        Label lblSub = new Label(subtexto);
        lblSub.getStyleClass().add("kpi-sub");

        card.getChildren().addAll(lblTitulo, lblValor, lblSub);
        return card;
    }

    private String contarHoteles() {
        try {
            return String.valueOf(hotelCtrl.obtenerTodosLosHoteles().size());
        } catch (Exception e) {
            return "—";
        }
    }

    private HBox crearBarraEstado() {
        HBox pie = new HBox(lblEstado);
        pie.getStyleClass().add("pie");
        return pie;
    }

    @Override
    public void stop() {
        JPAUtil.cerrar();
    }
}