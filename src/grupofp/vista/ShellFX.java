package grupofp.vista;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class ShellFX {
    private final BorderPane root = new BorderPane();
    private final VBox navegacion = new VBox(8);
    private final ToggleGroup grupo = new ToggleGroup();
    private final Label estado = new Label("Hotel activo: ninguno");

    private final ObservableList<HotelResumen> hotelesDisponibles = FXCollections.observableArrayList();
    private final ComboBox<HotelResumen> selectorHotel = new ComboBox<>(hotelesDisponibles);
    private Consumer<HotelResumen> onHotelCambiado;

    public ShellFX(String titulo) {
        Label lblTitulo = new Label(titulo);
        lblTitulo.getStyleClass().add("titulo-app");

        Region linea = new Region();
        linea.getStyleClass().add("linea-dorada");
        linea.setMinHeight(3);
        linea.setMaxWidth(60);

        VBox cabecera = new VBox(6, lblTitulo, linea);
        cabecera.getStyleClass().add("cabecera");
        root.setTop(cabecera);

        Label lblSelector = new Label("HOTEL ACTIVO");
        lblSelector.getStyleClass().add("etiqueta");
        selectorHotel.setPromptText("Selecciona un hotel");
        selectorHotel.setMaxWidth(Double.MAX_VALUE);
        selectorHotel.setOnAction(e -> {
            HotelResumen seleccionado = selectorHotel.getValue();
            if (seleccionado != null) {
                setEstado("Hotel activo: " + seleccionado.nombre());
            } else {
                setEstado("Hotel activo: ninguno");
            }
            if (onHotelCambiado != null) {
                onHotelCambiado.accept(seleccionado);
            }
        });

        VBox bloqueHotel = new VBox(4, lblSelector, selectorHotel);
        navegacion.getChildren().add(bloqueHotel);
        navegacion.getStyleClass().add("barra-navegacion");
        navegacion.setPadding(new Insets(12));
        root.setLeft(navegacion);

        HBox pie = new HBox(estado);
        pie.getStyleClass().add("pie");
        root.setBottom(pie);
    }

    public void agregarSeccion(String nombre, Supplier<Node> vista) {
        Node[] cache = new Node[1];
        ToggleButton boton = new ToggleButton(nombre);
        boton.setToggleGroup(grupo);
        boton.setMaxWidth(Double.MAX_VALUE);
        boton.getStyleClass().add("boton-nav");
        boton.setOnAction(e -> {
            if (!boton.isSelected()) {
                boton.setSelected(true);
                return;
            }
            if (cache[0] == null) {
                cache[0] = vista.get();
            }
            root.setCenter(cache[0]);
        });
        navegacion.getChildren().add(boton);

        long numSecciones = navegacion.getChildren().stream()
                .filter(n -> n instanceof ToggleButton)
                .count();
        if (numSecciones == 1) {
            boton.setSelected(true);
            cache[0] = vista.get();
            root.setCenter(cache[0]);
        }
    }

    public void setHotelesDisponibles(List<HotelResumen> hoteles, Long idHotelActivo) {
        HotelResumen previo = selectorHotel.getValue();
        hotelesDisponibles.setAll(hoteles);

        HotelResumen objetivo = null;
        if (idHotelActivo != null) {
            objetivo = hoteles.stream()
                    .filter(h -> idHotelActivo.equals(h.id()))
                    .findFirst()
                    .orElse(null);
        }
        if (objetivo == null && previo != null) {
            objetivo = hoteles.stream()
                    .filter(h -> previo.id().equals(h.id()))
                    .findFirst()
                    .orElse(null);
        }
        if (objetivo == null && !hoteles.isEmpty()) {
            objetivo = hoteles.get(0);
        }

        selectorHotel.setValue(objetivo);
        setEstado(objetivo != null ? "Hotel activo: " + objetivo.nombre() : "Hotel activo: ninguno");
    }

    public HotelResumen getHotelActivo() {
        return selectorHotel.getValue();
    }

    public void setOnHotelCambiado(Consumer<HotelResumen> listener) {
        this.onHotelCambiado = listener;
    }

    public void setEstado(String texto) {
        estado.setText(texto);
    }

    public BorderPane getRoot() {
        return root;
    }

    public record HotelResumen(Long id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }
}