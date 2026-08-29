package ec.edu.maestria.canchas.reservas.service;

import ec.edu.maestria.canchas.reservas.client.CanchaDto;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Genera los bloques horarios reservables de una cancha (RN-01).
 *
 * <p>Los bloques se calculan a partir del horario de atencion y de la duracion
 * configurada: se emiten mientras quepa un bloque completo antes del cierre, de
 * modo que nunca se ofrece una franja que exceda el horario de atencion.</p>
 *
 * <p>El calculo se hace en minutos desde medianoche para evitar el desborde de
 * {@link LocalTime#plusMinutes(long)}, que da la vuelta al reloj.</p>
 */
public final class GrillaHoraria {

    private GrillaHoraria() {
    }

    /** Un bloque horario [inicio, fin) de la grilla. */
    public record Bloque(LocalTime inicio, LocalTime fin) {
    }

    public static List<Bloque> bloquesDe(CanchaDto cancha) {
        return bloquesDe(cancha.horaApertura(), cancha.horaCierre(), cancha.duracionBloqueMinutos());
    }

    public static List<Bloque> bloquesDe(LocalTime apertura, LocalTime cierre, int duracionMinutos) {
        List<Bloque> bloques = new ArrayList<>();
        if (duracionMinutos <= 0) {
            return bloques;
        }
        int minutoCierre = minutosDe(cierre);
        for (int inicio = minutosDe(apertura); inicio + duracionMinutos <= minutoCierre;
                inicio += duracionMinutos) {
            bloques.add(new Bloque(aHora(inicio), aHora(inicio + duracionMinutos)));
        }
        return bloques;
    }

    /**
     * Comprueba que la hora solicitada sea exactamente el inicio de un bloque
     * de la grilla. Rechaza tanto horas fuera del horario de atencion como
     * horas desalineadas (por ejemplo 19:30 en una grilla de 60 minutos).
     */
    public static boolean esInicioDeBloque(CanchaDto cancha, LocalTime horaInicio) {
        return bloquesDe(cancha).stream().anyMatch(b -> b.inicio().equals(horaInicio));
    }

    /** Hora de fin del bloque que empieza a la hora indicada. */
    public static LocalTime finDelBloque(CanchaDto cancha, LocalTime horaInicio) {
        return aHora(minutosDe(horaInicio) + cancha.duracionBloqueMinutos());
    }

    private static int minutosDe(LocalTime hora) {
        return hora.getHour() * 60 + hora.getMinute();
    }

    private static LocalTime aHora(int minutos) {
        return LocalTime.of(minutos / 60, minutos % 60);
    }
}
