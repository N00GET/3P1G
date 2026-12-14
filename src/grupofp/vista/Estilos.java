package grupofp.vista;

import javafx.scene.Scene;

public final class Estilos {
    private Estilos() { }

    public static void aplicar(Scene scene) {
        scene.getStylesheets().add(
                Estilos.class.getResource("/grupofp/vista/estilos.css").toExternalForm());
    }
}