package ec.edu.maestria.canchas.reservas.service;

import ec.edu.maestria.canchas.reservas.client.CanchaDto;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class GrillaHoraria {

    private GrillaHoraria() {
    }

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

    public static boolean esInicioDeBloque(CanchaDto cancha, LocalTime horaInicio) {
        return bloquesDe(cancha).stream().anyMatch(b -> b.inicio().equals(horaInicio));
    }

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
