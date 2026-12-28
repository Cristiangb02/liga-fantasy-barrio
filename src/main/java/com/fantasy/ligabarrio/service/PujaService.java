package com.fantasy.ligabarrio.service;

import com.fantasy.ligabarrio.model.Jugador;
import com.fantasy.ligabarrio.model.Noticia;
import com.fantasy.ligabarrio.model.Puja;
import com.fantasy.ligabarrio.model.Usuario;
import com.fantasy.ligabarrio.repository.JugadorRepository;
import com.fantasy.ligabarrio.repository.NoticiaRepository;
import com.fantasy.ligabarrio.repository.PujaRepository;
import com.fantasy.ligabarrio.repository.UsuarioRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PujaService {

    private final PujaRepository pujaRepository;
    private final JugadorRepository jugadorRepository;
    private final UsuarioRepository usuarioRepository;
    private final NoticiaRepository noticiaRepository;
    private final FantasyService fantasyService;
    private final TransactionTemplate transactionTemplate;
    private final NotificacionPushService pushService;

    public PujaService(PujaRepository pujaRepository, JugadorRepository jugadorRepository,
                       UsuarioRepository usuarioRepository, NoticiaRepository noticiaRepository,
                       FantasyService fantasyService, TransactionTemplate transactionTemplate,
                       NotificacionPushService pushService) {
        this.pujaRepository = pujaRepository;
        this.jugadorRepository = jugadorRepository;
        this.usuarioRepository = usuarioRepository;
        this.noticiaRepository = noticiaRepository;
        this.fantasyService = fantasyService;
        this.transactionTemplate = transactionTemplate;
        this.pushService = pushService;
    }

    @Scheduled(cron = "0 0 0 * * *", zone = "Europe/Madrid")
    public synchronized void resolverPujasMedianoche() {
        List<Runnable> notificaciones = new ArrayList<>();
        transactionTemplate.executeWithoutResult(status -> procesarPujas(false, notificaciones));
        notificaciones.forEach(Runnable::run);
    }

    public synchronized void resolverPujasAtrasadas() {
        List<Runnable> notificaciones = new ArrayList<>();
        transactionTemplate.executeWithoutResult(status -> procesarPujas(true, notificaciones));
        notificaciones.forEach(Runnable::run);
    }

    private void procesarPujas(boolean soloDiasAnteriores, List<Runnable> notificaciones) {
        List<Puja> todas = pujaRepository.findAll();

        if (!todas.isEmpty()) {
            LocalDateTime ahora = LocalDateTime.now(ZoneId.of("Europe/Madrid"));
            LocalDate hoy = ahora.toLocalDate();
            LocalDate ayer = hoy.minusDays(1);
            Long idJornadaActiva = fantasyService.getJornadaActiva().getId();

            Map<Long, List<Puja>> pujasPorJugador = new HashMap<>();

            for (Puja p : todas) {
                boolean debeProcesarse = true;

                if (soloDiasAnteriores && !p.getFecha().toLocalDate().isBefore(hoy)) {
                    debeProcesarse = false;
                }

                if (debeProcesarse) {
                    Long idJugador = p.getJugador().getId();
                    if (!pujasPorJugador.containsKey(idJugador)) {
                        pujasPorJugador.put(idJugador, new ArrayList<>());
                    }
                    pujasPorJugador.get(idJugador).add(p);
                }
            }

            List<Puja> pujasABorrar = new ArrayList<>();

            for (Map.Entry<Long, List<Puja>> entrada : pujasPorJugador.entrySet()) {
                List<Puja> lista = entrada.getValue();
                Jugador jugador = lista.get(0).getJugador();

                if (jugador.getPropietario() == null) {
                    // Orden: puja más alta primero; si empatan en importe, gana quien pujó antes
                    lista.sort(
                            Comparator.comparingInt(Puja::getCantidad).reversed()
                                    .thenComparing(Puja::getFecha)
                    );

                    Puja ganadora = lista.get(0);
                    Usuario ganador = ganadora.getUsuario();

                    // Se cobra solo al ganador a las 0:00h (puede quedar en saldo negativo)
                    ganador.setPresupuesto(ganador.getPresupuesto() - ganadora.getCantidad());
                    usuarioRepository.save(ganador);

                    jugador.setPropietario(ganador);
                    jugador.setClausula(Math.max(ganadora.getCantidad(), jugador.getValor()));
                    jugador.setJornadaFichaje(idJornadaActiva);
                    jugador.setFechaFichaje(ayer);
                    jugador.setFechaFinBlindaje(ahora.plusDays(7));
                    jugadorRepository.save(jugador);

                    fantasyService.cancelarOfertasPendientes(jugador);

                    String dineroFmt = fantasyService.formatearDinero(ganadora.getCantidad());
                    String msjNoticia = "MERCADO: " + ganador.getNombre() + " ha ganado la puja por "
                            + jugador.getNombre() + " (" + dineroFmt + ")";
                    noticiaRepository.save(new Noticia(msjNoticia));

                    // Preparamos avisos (solo IDs y textos) para lanzarlos al salir de la transacción
                    Long ganadorId = ganador.getId();
                    String nombreJugador = jugador.getNombre();
                    String nombreGanador = ganador.getNombre();
                    String avisoSaldo = "";
                    if (ganador.getPresupuesto() < 0) {
                        avisoSaldo = " ⚠️ Quedas en negativo (" + fantasyService.formatearDinero(ganador.getPresupuesto()) + ").";
                    }

                    String cuerpoGanador = "Has ganado la puja por " + nombreJugador + " (" + dineroFmt + ")." + avisoSaldo;
                    notificaciones.add(() -> pushService.enviarAUsuario(ganadorId, "¡Fichaje conseguido!", cuerpoGanador));

                    for (int i = 1; i < lista.size(); i++) {
                        Usuario perdedor = lista.get(i).getUsuario();
                        if (!perdedor.getId().equals(ganadorId)) {
                            Long perdedorId = perdedor.getId();
                            String cuerpoPerdedor = nombreGanador + " se ha llevado a " + nombreJugador + " (" + dineroFmt + ").";
                            notificaciones.add(() -> pushService.enviarAUsuario(perdedorId, "Puja perdida", cuerpoPerdedor));
                        }
                    }
                }

                // Tanto si hubo ganador como si el jugador ya tenía dueño, se eliminan las pujas sin reembolso
                pujasABorrar.addAll(lista);
            }

            if (!pujasABorrar.isEmpty()) {
                pujaRepository.deleteAll(pujasABorrar);
            }
        }
    }
}