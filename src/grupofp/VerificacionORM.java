package grupofp;

import grupofp.controlador.ClienteController;
import grupofp.controlador.HabitacionController;
import grupofp.controlador.HotelController;
import grupofp.controlador.ReservasController;
import grupofp.dao.DAOFactory;
import grupofp.dao.JPAUtil;
import grupofp.modelo.Cliente;
import grupofp.modelo.DatosInvalidosException;
import grupofp.modelo.Habitacion;
import grupofp.modelo.HabitacionEstandar;
import grupofp.modelo.Hotel;
import grupofp.modelo.Reserva;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Persona 4 (Producto 5): verificación integral de que las operaciones de Reservas persisten
 * en MySQL a través de JPA/Hibernate.
 *
 * Ejecutar main() con MySQL arrancado. Crea sus propios datos de prueba (hotel, cliente y
 * habitaciones "ZZ-VERIF"), comprueba cada operación releyendo de la base de datos y al
 * final borra todo lo que creó. Cada DAO abre un EntityManager nuevo por operación, así que
 * cada lectura demuestra que el dato está realmente en MySQL y no en una caché.
 * Copiar el resultado impreso en la memoria como evidencia.
 */
public class VerificacionORM {

    private static int ok = 0;
    private static int fallos = 0;

    public static void main(String[] args) {
        DAOFactory f = DAOFactory.getDAOFactory(DAOFactory.JPA);
        HotelController hotelCtrl = new HotelController(f.getHotelDAO());
        ClienteController clienteCtrl = new ClienteController(f.getClienteDAO());

        Hotel hotel = new Hotel(0, "ZZ-VERIF Hotel", "Ciudad Test");
        Cliente cliente = new Cliente(0, "Verif", "Orm", "verif.orm." + System.currentTimeMillis() + "@test.com");
        HabitacionController habCtrl = null;
        ReservasController resCtrl = null;
        List<Integer> reservasCreadas = new ArrayList<>();

        try {
            System.out.println("=== VERIFICACIÓN ORM · RESERVAS (JPA/Hibernate + MySQL) ===");

            // ---------- Datos de prueba
            hotelCtrl.registrarHotel(hotel);
            clienteCtrl.registrarCliente(cliente);
            habCtrl = new HabitacionController(f.getHabitacionDAO(), hotel.getIdHotel());
            habCtrl.registrarHabitacion(new HabitacionEstandar("V101", 2, 100.0, "Doble"));
            habCtrl.registrarHabitacion(new HabitacionEstandar("V102", 4, 80.0, "Familiar"));
            resCtrl = new ReservasController(f.getReservaDAO(), f.getClienteDAO(), f.getHabitacionDAO(), hotel.getIdHotel());

            final ReservasController rc = resCtrl;
            Habitacion v101 = resCtrl.buscarHabitacion("V101");
            Habitacion v102 = resCtrl.buscarHabitacion("V102");
            Cliente cli = resCtrl.buscarCliente(cliente.getEmail());
            comprobar("Datos de prueba creados y releídos de MySQL",
                    v101.getIdHabitacion() > 0 && v102.getIdHabitacion() > 0 && cli.getIdCliente() > 0);

            LocalDate entrada = LocalDate.now().plusDays(300);
            LocalDate salida = entrada.plusDays(3);

            // ---------- 1. ALTA
            Reserva r = nueva(entrada, salida, 2, cli, hotel, v101);
            resCtrl.registrarReserva(r);
            reservasCreadas.add(r.getIdReserva());
            comprobar("ALTA: la reserva recibe ID autogenerado (IDENTITY)", r.getIdReserva() > 0);

            Reserva leida = resCtrl.obtenerReservaPorId(r.getIdReserva());
            comprobar("LECTURA por ID: fechas y personas coinciden",
                    leida.getFechaEntrada().equals(entrada) && leida.getFechaSalida().equals(salida)
                            && leida.getCantidadPersonas() == 2);
            comprobar("@ManyToOne cliente y hotel: se cargan correctamente",
                    leida.getCliente().getIdCliente() == cli.getIdCliente()
                            && leida.getHotel().getIdHotel() == hotel.getIdHotel());
            comprobar("@ManyToMany habitaciones (tabla reserva_habitacion): 1 habitación V101",
                    leida.getHabitaciones().size() == 1 && "V101".equals(leida.getHabitaciones().get(0).getNumero()));
            comprobar("@PrePersist: noches = 3 e importe_total = 300,00 guardados en MySQL",
                    leida.getNoches() == 3 && leida.getImporteTotal().compareTo(new BigDecimal("300.00")) == 0);

            // ---------- 2. CONSULTAS
            comprobar("CONSULTA por hotel contiene la reserva", contiene(resCtrl.obtenerReservasPorHotel(hotel.getIdHotel()), r));
            comprobar("CONSULTA por cliente contiene la reserva", contiene(resCtrl.obtenerReservasPorCliente(cli.getIdCliente()), r));
            comprobar("CONSULTA por fecha de entrada contiene la reserva", contiene(resCtrl.obtenerReservasPorFechaEntrada(entrada), r));
            comprobar("CONSULTA por fecha de salida contiene la reserva", contiene(resCtrl.obtenerReservasPorFechaSalida(salida), r));
            comprobar("CONSULTA listado completo contiene la reserva", contiene(resCtrl.obtenerTodasLasReservas(), r));

            // ---------- 3. DISPONIBILIDAD
            List<Habitacion> libres = resCtrl.obtenerHabitacionesDisponibles(entrada, salida);
            comprobar("DISPONIBILIDAD: V101 ya no aparece libre y V102 sí",
                    !tieneNumero(libres, "V101") && tieneNumero(libres, "V102"));

            // ---------- 4. TRANSACCIÓN: solape rechazado con rollback
            int antes = resCtrl.obtenerReservasPorHotel(hotel.getIdHotel()).size();
            boolean rechazada = false;
            try {
                resCtrl.registrarReserva(nueva(entrada.plusDays(1), salida.plusDays(1), 2, cli, hotel, v101));
            } catch (DatosInvalidosException e) {
                rechazada = true;
            }
            int despues = resCtrl.obtenerReservasPorHotel(hotel.getIdHotel()).size();
            comprobar("TRANSACCIÓN: reserva solapada rechazada y rollback (no se inserta nada)",
                    rechazada && antes == despues);

            // ---------- 5. VALIDACIONES de negocio
            comprobar("VALIDACIÓN: personas > capacidad rechazada",
                    lanza(() -> rc.registrarReserva(nueva(entrada.plusDays(40), entrada.plusDays(42), 5, cli, hotel, v101))));
            comprobar("VALIDACIÓN: salida <= entrada rechazada",
                    lanza(() -> rc.registrarReserva(nueva(entrada.plusDays(50), entrada.plusDays(50), 2, cli, hotel, v101))));

            // ---------- 6. ACTUALIZACIÓN
            LocalDate nuevaSalida = entrada.plusDays(5);
            Reserva edit = new Reserva(r.getIdReserva(), entrada, nuevaSalida, 4, v102.getPrecioNoche(), 1,
                    leida.getCliente(), leida.getHotel(), new ArrayList<>(List.of(v102)));
            resCtrl.actualizarReserva(edit);
            Reserva tras = resCtrl.obtenerReservaPorId(r.getIdReserva());
            comprobar("ACTUALIZACIÓN: fechas, personas y habitación cambian en MySQL",
                    tras.getFechaSalida().equals(nuevaSalida) && tras.getCantidadPersonas() == 4
                            && "V102".equals(tras.getHabitaciones().get(0).getNumero()));
            comprobar("@PreUpdate: noches = 5 e importe_total = 400,00 recalculados",
                    tras.getNoches() == 5 && tras.getImporteTotal().compareTo(new BigDecimal("400.00")) == 0);
            comprobar("ACTUALIZACIÓN: la habitación anterior (V101) vuelve a estar libre",
                    tieneNumero(resCtrl.obtenerHabitacionesDisponibles(entrada, nuevaSalida), "V101"));

            // ---------- 7. BAJA
            resCtrl.eliminarReserva(r.getIdReserva());
            reservasCreadas.remove((Integer) r.getIdReserva());
            comprobar("BAJA: la reserva ya no existe en MySQL",
                    lanza(() -> rc.obtenerReservaPorId(r.getIdReserva())));
            comprobar("BAJA: se borran las filas de reserva_habitacion (V102 vuelve a estar libre)",
                    tieneNumero(resCtrl.obtenerHabitacionesDisponibles(entrada, nuevaSalida), "V102"));

        } catch (Exception e) {
            fallos++;
            System.out.println("[FALLO] Excepción inesperada: " + e);
            e.printStackTrace(System.out);
        } finally {
            limpiar(f, hotelCtrl, clienteCtrl, habCtrl, resCtrl, hotel, cliente, reservasCreadas);
            System.out.println("\nRESULTADO: " + ok + " comprobaciones OK, " + fallos + " fallos.");
            JPAUtil.cerrar();
        }
    }

    private static Reserva nueva(LocalDate entrada, LocalDate salida, int personas,
                                 Cliente cliente, Hotel hotel, Habitacion hab) {
        List<Habitacion> habs = new ArrayList<>();
        habs.add(hab);
        return new Reserva(0, entrada, salida, personas, hab.getPrecioNoche(), 1, cliente, hotel, habs);
    }

    private static boolean contiene(List<Reserva> lista, Reserva r) {
        return lista.stream().anyMatch(x -> x.getIdReserva() == r.getIdReserva());
    }

    private static boolean tieneNumero(List<Habitacion> lista, String numero) {
        return lista.stream().anyMatch(h -> numero.equals(h.getNumero()));
    }

    private interface Accion {
        void ejecutar() throws Exception;
    }

    /** true si la acción lanza una excepción (se esperaba un rechazo). */
    private static boolean lanza(Accion a) {
        try {
            a.ejecutar();
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private static void comprobar(String descripcion, boolean condicion) {
        if (condicion) {
            ok++;
            System.out.println("[OK]    " + descripcion);
        } else {
            fallos++;
            System.out.println("[FALLO] " + descripcion);
        }
    }

    private static void limpiar(DAOFactory f, HotelController hotelCtrl, ClienteController clienteCtrl,
                                HabitacionController habCtrl, ReservasController resCtrl,
                                Hotel hotel, Cliente cliente, List<Integer> reservasPendientes) {
        System.out.println("\n--- Limpieza de datos de prueba ---");
        try {
            if (resCtrl != null) {
                for (int id : reservasPendientes) {
                    resCtrl.eliminarReserva(id);
                }
            }
            if (habCtrl != null) {
                habCtrl.eliminarHabitacion("V101");
                habCtrl.eliminarHabitacion("V102");
            }
            if (cliente.getIdCliente() > 0) {
                clienteCtrl.eliminarCliente(cliente.getIdCliente());
            }
            if (hotel.getIdHotel() > 0) {
                hotelCtrl.eliminarHotel(hotel.getIdHotel());
            }
            System.out.println("Datos de prueba eliminados.");
        } catch (Exception e) {
            System.out.println("Limpieza incompleta (borra a mano el hotel 'ZZ-VERIF Hotel' y el cliente "
                    + cliente.getEmail() + "): " + e.getMessage());
        }
    }
}
