package com.fantasy.ligabarrio.service;

import com.fantasy.ligabarrio.model.Jornada;
import com.fantasy.ligabarrio.model.Jugador;
import com.fantasy.ligabarrio.model.MercadoDiario;
import com.fantasy.ligabarrio.model.Oferta;
import com.fantasy.ligabarrio.repository.JornadaRepository;
import com.fantasy.ligabarrio.repository.MercadoDiarioRepository;
import com.fantasy.ligabarrio.repository.OfertaRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

@Service
public class FantasyService {

    private static final Long ID_MERCADO = 1L;
    private static final int TAMANO_MERCADO = 14;

    private final JornadaRepository jornadaRepository;
    private final OfertaRepository ofertaRepository;
    private final MercadoDiarioRepository mercadoDiarioRepository;
    private boolean mantenimientoActivo = false;

    public boolean isMantenimientoActivo() {
        return mantenimientoActivo;
    }

    public void setMantenimientoActivo(boolean mantenimientoActivo) {
        this.mantenimientoActivo = mantenimientoActivo;
    }

    public FantasyService(JornadaRepository jornadaRepository,
                          OfertaRepository ofertaRepository,
                          MercadoDiarioRepository mercadoDiarioRepository) {
        this.jornadaRepository = jornadaRepository;
        this.ofertaRepository = ofertaRepository;
        this.mercadoDiarioRepository = mercadoDiarioRepository;
    }

    public long getDesplazamiento() {
        return obtenerEstadoMercado().getDesplazamiento();
    }

    public synchronized void incrementarDesplazamiento() {
        MercadoDiario estado = obtenerEstadoMercado();
        estado.setDesplazamiento(estado.getDesplazamiento() + 1);
        estado.setFecha(null);
        estado.setIdsJugadores("");
        mercadoDiarioRepository.save(estado);
    }

    @Scheduled(cron = "0 0 10 * * *", zone = "Europe/Madrid")
    public void desbloqueoAutomatico() {
        Jornada actual = getJornadaActiva();
        if (actual.isBloqueada()) {
            actual.setBloqueada(false);
            jornadaRepository.save(actual);
        }
    }

    public Jornada getJornadaActiva() {
        List<Jornada> jornadas = jornadaRepository.findAll();
        Jornada jornadaResultado;

        if (jornadas.isEmpty()) {
            Jornada j1 = new Jornada();
            j1.setNumero(1);
            j1.setBloqueada(false);
            jornadaResultado = jornadaRepository.save(j1);
        } else {
            jornadas.sort(Comparator.comparing(Jornada::getNumero));
            Jornada activa = jornadas.get(jornadas.size() - 1);

            if (activa.getNumero() <= 0) {
                activa.setNumero(1);
                jornadaRepository.save(activa);
            }
            jornadaResultado = activa;
        }

        if (jornadaResultado.isBloqueada()) {
            LocalDateTime ahora = LocalDateTime.now(ZoneId.of("Europe/Madrid"));
            LocalDate hoy = ahora.toLocalDate();
            LocalTime horaActual = ahora.toLocalTime();
            LocalTime horaApertura = LocalTime.of(10, 0);

            if ((jornadaResultado.getDiaBloqueo() != null) && (hoy.isAfter(jornadaResultado.getDiaBloqueo())) && (horaActual.isAfter(horaApertura))) {
                jornadaResultado.setBloqueada(false);
                jornadaResultado.setDiaBloqueo(null);
                jornadaRepository.save(jornadaResultado);
            }
        }
        return jornadaResultado;
    }

    public long getNumeroJornadaReal() {
        return getJornadaActiva().getNumero();
    }

    public String formatearDinero(long cantidad) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.of("es", "ES"));
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(0);
        return nf.format(cantidad);
    }

    public int getPesoPosicion(String pos) {
        if (pos == null) {
            return 5;
        }
        switch (pos.toUpperCase()) {
            case "PORTERO":
                return 1;
            case "DEFENSA":
                return 2;
            case "MEDIO":
                return 3;
            case "DELANTERO":
                return 4;
            default:
                return 5;
        }
    }

    public boolean isMercadoCerrado() {
        boolean estaCerrado = false;
        LocalTime ahora = LocalTime.now(ZoneId.of("Europe/Madrid"));
        boolean cerradoNoche = ahora.isAfter(LocalTime.of(21, 30)) || ahora.equals(LocalTime.of(21, 30));
        boolean cerradoManana = ahora.isBefore(LocalTime.of(10, 0));
        if (cerradoNoche || cerradoManana) {
            estaCerrado = true;
        }
        return estaCerrado;
    }

    public void cancelarOfertasPendientes(Jugador j) {
        List<Oferta> pendientes = ofertaRepository.findByJugador(j);
        for (Oferta o : pendientes) {
            if (o.getEstado().equals("PENDIENTE")) {
                o.setEstado("CANCELADA");
                ofertaRepository.save(o);
            }
        }
    }

    public synchronized List<Jugador> getJugadoresMercadoHoy(List<Jugador> todos) {
        LocalDate hoy = LocalDate.now(ZoneId.of("Europe/Madrid"));
        MercadoDiario estado = obtenerEstadoMercado();

        if (estado.getFecha() == null || !estado.getFecha().isEqual(hoy)) {
            regenerarSnapshotMercado(estado, todos, hoy);
        }

        Map<Long, Jugador> mapaJugadores = new HashMap<>();
        for (Jugador j : todos) {
            mapaJugadores.put(j.getId(), j);
        }

        List<Jugador> resultado = new ArrayList<>();
        String idsGuardados = estado.getIdsJugadores();

        if (idsGuardados != null && !idsGuardados.trim().isEmpty()) {
            String[] partes = idsGuardados.split(",");
            for (String parte : partes) {
                String limpio = parte.trim();
                if (!limpio.isEmpty()) {
                    Long id = Long.valueOf(limpio);
                    Jugador j = mapaJugadores.get(id);
                    if (j != null && j.getPropietario() == null) {
                        resultado.add(j);
                    }
                }
            }
        }

        return resultado;
    }

    private void regenerarSnapshotMercado(MercadoDiario estado, List<Jugador> todos, LocalDate hoy) {
        long seed = hoy.toEpochDay() + estado.getDesplazamiento();
        List<Jugador> candidatosHoy = new ArrayList<>();

        for (Jugador j : todos) {
            if (j.getPropietario() == null && (j.getFechaVenta() == null || !j.getFechaVenta().isEqual(hoy))) {
                candidatosHoy.add(j);
            }
        }

        candidatosHoy.sort(Comparator.comparing(Jugador::getId));
        Collections.shuffle(candidatosHoy, new Random(seed));

        StringBuilder ids = new StringBuilder();
        int limite = Math.min(candidatosHoy.size(), TAMANO_MERCADO);
        for (int i = 0; i < limite; i++) {
            if (i > 0) {
                ids.append(",");
            }
            ids.append(candidatosHoy.get(i).getId());
        }

        estado.setFecha(hoy);
        estado.setIdsJugadores(ids.toString());
        mercadoDiarioRepository.save(estado);
    }

    private MercadoDiario obtenerEstadoMercado() {
        Optional<MercadoDiario> opt = mercadoDiarioRepository.findById(ID_MERCADO);
        if (opt.isPresent()) {
            return opt.get();
        }
        MercadoDiario nuevo = new MercadoDiario(ID_MERCADO, null, 0L, "");
        return mercadoDiarioRepository.save(nuevo);
    }
}