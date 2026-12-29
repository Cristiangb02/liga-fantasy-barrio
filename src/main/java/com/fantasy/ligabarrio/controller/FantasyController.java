package com.fantasy.ligabarrio.controller;

import com.fantasy.ligabarrio.model.*;
import com.fantasy.ligabarrio.repository.*;
import com.fantasy.ligabarrio.service.FantasyService;
import com.fantasy.ligabarrio.service.PujaService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "*")
public class FantasyController {

    private final EquipoRepository equipoRepository;
    private final JugadorRepository jugadorRepository;
    private final UsuarioRepository usuarioRepository;
    private final JornadaRepository jornadaRepository;
    private final ActuacionRepository actuacionRepository;
    private final NoticiaRepository noticiaRepository;
    private final FantasyService fantasyService;
    private final Map<Long, LocalDateTime> usuariosOnline = new ConcurrentHashMap<>();
    private final PujaRepository pujaRepository;
    private final PujaService pujaService;

    public FantasyController(EquipoRepository equipoRepository, JugadorRepository jugadorRepository,
                             UsuarioRepository usuarioRepository, JornadaRepository jornadaRepository,
                             ActuacionRepository actuacionRepository, NoticiaRepository noticiaRepository,
                             FantasyService fantasyService, PujaRepository pujaRepository,
                             PujaService pujaService) {
        this.equipoRepository = equipoRepository;
        this.jugadorRepository = jugadorRepository;
        this.usuarioRepository = usuarioRepository;
        this.jornadaRepository = jornadaRepository;
        this.actuacionRepository = actuacionRepository;
        this.noticiaRepository = noticiaRepository;
        this.fantasyService = fantasyService;
        this.pujaRepository = pujaRepository;
        this.pujaService = pujaService;
    }

    @GetMapping("/jornada/actual")
    public long getNumeroJornadaActualEndpoint() {
        return fantasyService.getNumeroJornadaReal();
    }

    @GetMapping("/estado-mantenimiento")
    public boolean getEstadoMantenimiento() {
        boolean resultado = fantasyService.isMantenimientoActivo();
        return resultado;
    }

    @GetMapping("/usuarios")
    public List<Usuario> verRivales() {
        return usuarioRepository.findAll().stream().filter(Usuario::isActivo).collect(Collectors.toList());
    }

    @GetMapping("/jugadores")
    public List<Map<String, Object>> verTodosLosJugadores() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now(ZoneId.of("Europe/Madrid"));
        List<Jugador> todosLosJugadores = jugadorRepository.findAll();

        for (Jugador j : todosLosJugadores) {
            long segundosRestantes = 0;
            boolean blindado = false;

            // Calculamos el blindaje
            if (j.getFechaFinBlindaje() != null && j.getFechaFinBlindaje().isAfter(ahora)) {
                blindado = true;
                segundosRestantes = ChronoUnit.SECONDS.between(ahora, j.getFechaFinBlindaje());
            }

            // Cortamos enviando solo el ID y Nombre del dueño
            Object propietarioObj = null;
            if (j.getPropietario() != null) {
                Map<String, Object> propMap = new HashMap<>();
                propMap.put("id", j.getPropietario().getId());
                propMap.put("nombre", j.getPropietario().getNombre());
                propietarioObj = propMap;
            }

            Map<String, Object> mapJugador = new HashMap<>();
            mapJugador.put("id", j.getId());
            mapJugador.put("nombre", j.getNombre());
            mapJugador.put("posicion", j.getPosicion());
            mapJugador.put("valor", j.getValor());
            mapJugador.put("clausula", j.getClausula());
            mapJugador.put("puntosAcumulados", j.getPuntosAcumulados());
            mapJugador.put("urlImagen", j.getUrlImagen() != null ? j.getUrlImagen() : "");
            mapJugador.put("propietario", propietarioObj);
            mapJugador.put("blindado", blindado);
            mapJugador.put("segundosBlindaje", segundosRestantes);
            mapJugador.put("estado", j.getEstado() != null ? j.getEstado() : "DISPONIBLE");

            resultado.add(mapJugador);
        }
        return resultado;
    }


    @GetMapping("/mercado-diario")
    public List<Map<String, Object>> getMercadoDiario(@RequestParam(required = false) Long usuarioId) {
        pujaService.resolverPujasAtrasadas();
        List<Map<String, Object>> resultado = new ArrayList<>();
        List<Jugador> jugadoresMercado = fantasyService.getJugadoresMercadoHoy(jugadorRepository.findAll());

        for (Jugador j : jugadoresMercado) {
            List<Puja> pujasJugador = pujaRepository.findByJugador(j);
            int numPujas = pujasJugador.size();
            int miPuja = 0;

            if (usuarioId != null) {
                for (int i = 0; i < pujasJugador.size() && miPuja == 0; i++) {
                    Puja p = pujasJugador.get(i);
                    if (p.getUsuario().getId().equals(usuarioId)) {
                        miPuja = p.getCantidad();
                    }
                }
            }

            String urlImagen = (j.getUrlImagen() != null) ? j.getUrlImagen() : "";
            String estado = (j.getEstado() != null) ? j.getEstado() : "DISPONIBLE";

            Map<String, Object> mapJugador = new HashMap<>();
            mapJugador.put("id", j.getId());
            mapJugador.put("nombre", j.getNombre());
            mapJugador.put("posicion", j.getPosicion());
            mapJugador.put("valor", j.getValor());
            mapJugador.put("clausula", j.getClausula());
            mapJugador.put("puntosAcumulados", j.getPuntosAcumulados());
            mapJugador.put("urlImagen", urlImagen);
            mapJugador.put("estado", estado);
            mapJugador.put("numPujas", numPujas);
            mapJugador.put("miPuja", miPuja);

            resultado.add(mapJugador);
        }

        return resultado;
    }

    @GetMapping("/jornada/resumen")
    public List<Map<String, Object>> verResumenJornadaAnterior() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        Jornada actual = fantasyService.getJornadaActiva();
        int numAnterior = actual.getNumero() - 1;

        if (numAnterior >= 1) {
            Jornada anterior = null;
            List<Jornada> todas = jornadaRepository.findAll();

            for (int i = 0; i < todas.size() && anterior == null; i++) {
                if (todas.get(i).getNumero() == numAnterior) {
                    anterior = todas.get(i);
                }
            }

            if (anterior != null) {
                List<Equipo> equipos = equipoRepository.findByJornada(anterior);

                for (Equipo e : equipos) {
                    List<Map<String, Object>> jugadores = new ArrayList<>();
                    Long capitanId = (e.getCapitan() != null) ? e.getCapitan().getId() : null;
                    String capitanNombre = (e.getCapitan() != null && e.getCapitan().getNombre() != null)
                            ? e.getCapitan().getNombre() : "";

                    for (Jugador j : e.getJugadoresAlineados()) {
                        int ptsBase = 0;
                        Optional<Actuacion> actuacionOpt = actuacionRepository.findByJugadorAndJornada(j, anterior);
                        if (actuacionOpt.isPresent()) {
                            ptsBase = actuacionOpt.get().getPuntosTotales();
                        }

                        boolean esCapitan = (capitanId != null && capitanId.equals(j.getId()));
                        int ptsFinal = esCapitan ? ptsBase * 2 : ptsBase;

                        String urlImagen = (j.getUrlImagen() != null) ? j.getUrlImagen() : "";

                        Map<String, Object> mapJugador = new HashMap<>();
                        mapJugador.put("nombre", j.getNombre());
                        mapJugador.put("posicion", j.getPosicion());
                        mapJugador.put("puntos", ptsFinal);
                        mapJugador.put("puntosBase", ptsBase);
                        mapJugador.put("esCapitan", esCapitan);
                        mapJugador.put("urlImagen", urlImagen);
                        jugadores.add(mapJugador);
                    }

                    jugadores.sort((a, b) -> Integer.compare(
                            fantasyService.getPesoPosicion((String) a.get("posicion")),
                            fantasyService.getPesoPosicion((String) b.get("posicion"))
                    ));

                    Map<String, Object> mapEquipo = new HashMap<>();
                    mapEquipo.put("manager", e.getUsuario().getNombre());
                    mapEquipo.put("puntosTotal", e.getPuntosTotalesJornada());
                    mapEquipo.put("capitanNombre", capitanNombre);
                    mapEquipo.put("jugadores", jugadores);
                    resultado.add(mapEquipo);
                }

                resultado.sort((a, b) -> Integer.compare(
                        (int) b.get("puntosTotal"),
                        (int) a.get("puntosTotal")
                ));
            }
        }
        return resultado;
    }

    @GetMapping("/jornada/{numero}/resumen-partido")
    public Map<String, Object> getResumenPartido(@PathVariable int numero) {
        Map<String, Object> resultado = new HashMap<>();

        Jornada jornada = null;
        List<Jornada> todasLasJornadas = jornadaRepository.findAll();

        for (int i = 0; i < todasLasJornadas.size() && jornada == null; i++) {
            if (todasLasJornadas.get(i).getNumero() == numero) {
                jornada = todasLasJornadas.get(i);
            }
        }

        if (jornada == null) {
            resultado.put("Error", "Jornada no encontrada");
        } else {
            List<Actuacion> actuaciones = new ArrayList<>();
            List<Actuacion> todasLasActuaciones = actuacionRepository.findAll();

            for (Actuacion a : todasLasActuaciones) {
                if (a.getJornada().getId().equals(jornada.getId())) {
                    actuaciones.add(a);
                }
            }

            if (actuaciones.isEmpty()) {
                resultado.put("error", "Sin datos en esta jornada");
            } else {
                // Calculamos el MVP
                int maxPuntos = 0;
                for (Actuacion a : actuaciones) {
                    if (a.getPuntosTotales() > maxPuntos) {
                        maxPuntos = a.getPuntosTotales();
                    }
                }

                // Agrupamos por colores
                Map<String, List<Actuacion>> grupos = new HashMap<>();

                for (Actuacion a : actuaciones) {
                    String color = (a.getColorEquipo() != null) ? a.getColorEquipo() : "SIN COLOR";
                    if (!grupos.containsKey(color)) {
                        grupos.put(color, new ArrayList<>());
                    }
                    grupos.get(color).add(a);
                }

                List<String> colores = new ArrayList<>(grupos.keySet());
                List<Actuacion> listaA = new ArrayList<>();
                List<Actuacion> listaB = new ArrayList<>();
                String colorA = "EQUIPO 1";
                String colorB = "EQUIPO 2";

                if (colores.size() >= 2) {
                    colorA = colores.get(0);
                    colorB = colores.get(1);
                    listaA = grupos.get(colorA);
                    listaB = grupos.get(colorB);
                } else if (colores.size() == 1) {
                    colorA = colores.get(0) + " 1";
                    colorB = colores.get(0) + " 2";

                    List<Actuacion> todas = grupos.get(colores.get(0));
                    int mitad = todas.size() / 2;

                    listaA = todas.subList(0, mitad);
                    listaB = todas.subList(mitad, todas.size());
                }

                resultado.put("colorA", colorA);
                resultado.put("colorB", colorB);
                resultado.put("equipoA", mapJugadoresCampo(listaA, maxPuntos));
                resultado.put("equipoB", mapJugadoresCampo(listaB, maxPuntos));
            }
        }
        return resultado;
    }

    @GetMapping("/jornada/{numero}/resumen-managers")
    public List<Map<String, Object>> verResumenManagers(@PathVariable int numero) {
        List<Map<String, Object>> resultado = new ArrayList<>();

        Jornada jornadaAVer = null;
        List<Jornada> todasLasJornadas = jornadaRepository.findAll();

        for (int i = 0; i < todasLasJornadas.size() && jornadaAVer == null; i++) {
            if (todasLasJornadas.get(i).getNumero() == numero) {
                jornadaAVer = todasLasJornadas.get(i);
            }
        }

        if (jornadaAVer != null) {
            List<Equipo> equipos = equipoRepository.findByJornada(jornadaAVer);

            for (Equipo e : equipos) {
                List<Map<String, Object>> jugadoresMapeados = new ArrayList<>();
                Long capitanId = (e.getCapitan() != null) ? e.getCapitan().getId() : null;
                String capitanNombre = (e.getCapitan() != null && e.getCapitan().getNombre() != null)
                        ? e.getCapitan().getNombre() : "";

                for (Jugador j : e.getJugadoresAlineados()) {
                    int ptsBase = 0;
                    Optional<Actuacion> actuacionOpt = actuacionRepository.findByJugadorAndJornada(j, jornadaAVer);
                    if (actuacionOpt.isPresent()) {
                        ptsBase = actuacionOpt.get().getPuntosTotales();
                    }

                    boolean esCapitan = (capitanId != null && capitanId.equals(j.getId()));
                    int ptsFinal = esCapitan ? ptsBase * 2 : ptsBase;

                    Map<String, Object> mapJugador = new HashMap<>();
                    mapJugador.put("nombre", j.getNombre());
                    mapJugador.put("posicion", j.getPosicion());
                    mapJugador.put("puntos", ptsFinal);
                    mapJugador.put("puntosBase", ptsBase);
                    mapJugador.put("esCapitan", esCapitan);
                    jugadoresMapeados.add(mapJugador);
                }

                jugadoresMapeados.sort((a, b) -> Integer.compare(
                        fantasyService.getPesoPosicion((String) a.get("posicion")),
                        fantasyService.getPesoPosicion((String) b.get("posicion"))
                ));

                Map<String, Object> mapEquipo = new HashMap<>();
                mapEquipo.put("manager", e.getUsuario().getNombre());
                mapEquipo.put("puntosTotal", e.getPuntosTotalesJornada());
                mapEquipo.put("capitanNombre", capitanNombre);
                mapEquipo.put("jugadores", jugadoresMapeados);
                resultado.add(mapEquipo);
            }

            resultado.sort((a, b) -> Integer.compare(
                    (int) b.get("puntosTotal"),
                    (int) a.get("puntosTotal")
            ));
        }
        return resultado;
    }

    @GetMapping("/alineacion/{usuarioId}")
    public List<Jugador> getAlineacion(@PathVariable Long usuarioId) {
        List<Jugador> resultado = new ArrayList<>();
        Usuario usuario = usuarioRepository.findById(usuarioId).orElseThrow();
        Jornada jornadaActual = fantasyService.getJornadaActiva();

        List<Equipo> todosLosEquipos = equipoRepository.findByUsuario(usuario);
        boolean equipoEncontrado = false;

        for (int i = 0; i < todosLosEquipos.size() && !equipoEncontrado; i++) {
            Equipo equipoIteracion = todosLosEquipos.get(i);
            if (equipoIteracion.getJornada().getId().equals(jornadaActual.getId())) {
                resultado = equipoIteracion.getJugadoresAlineados();
                equipoEncontrado = true;
            }
        }
        return resultado;
    }

    @GetMapping("/noticias")
    public List<Noticia> verNoticias() {
        List<Noticia> resultado;

        LocalDateTime limite = LocalDateTime.now(ZoneId.of("Europe/Madrid")).minusDays(7);
        List<Noticia> todas = noticiaRepository.findAll();
        List<Noticia> borrar = new ArrayList<>();

        for (Noticia n : todas) {
            if (n.getFecha().isBefore(limite)) {
                borrar.add(n);
            }
        }

        if (!borrar.isEmpty()) {
            noticiaRepository.deleteAll(borrar);
        }
        resultado = noticiaRepository.findAllByOrderByFechaDesc();
        return resultado;
    }

    @GetMapping("/historial/{usuarioId}")
    public List<Map<String, Object>> getHistorialUsuario(@PathVariable Long usuarioId) {
        List<Map<String, Object>> resultado = new ArrayList<>();
        Usuario usuario = usuarioRepository.findById(usuarioId).orElseThrow();

        List<Equipo> historialEquipos = equipoRepository.findByUsuario(usuario);
        historialEquipos.sort((e1, e2) -> Integer.compare(
                e2.getJornada().getNumero(),
                e1.getJornada().getNumero()
        ));

        for (Equipo e : historialEquipos) {
            List<Map<String, Object>> detallesJugadores = new ArrayList<>();
            Long capitanId = (e.getCapitan() != null) ? e.getCapitan().getId() : null;

            if (e.getJugadoresAlineados() != null) {
                for (Jugador j : e.getJugadoresAlineados()) {
                    if (j != null) {
                        int puntosBase = 0;
                        Optional<Actuacion> actuacionOpt = actuacionRepository.findByJugadorAndJornada(j, e.getJornada());
                        if (actuacionOpt.isPresent()) {
                            puntosBase = actuacionOpt.get().getPuntosTotales();
                        }

                        boolean esCapitan = (capitanId != null && capitanId.equals(j.getId()));
                        int puntosAplicados = esCapitan ? puntosBase * 2 : puntosBase;

                        String nombre = (j.getNombre() != null) ? j.getNombre() : "Jugador eliminado";
                        String posicion = (j.getPosicion() != null) ? j.getPosicion() : "MED";

                        Map<String, Object> mapJugador = new HashMap<>();
                        mapJugador.put("nombre", nombre);
                        mapJugador.put("posicion", posicion);
                        mapJugador.put("puntos", puntosAplicados);
                        mapJugador.put("puntosBase", puntosBase);
                        mapJugador.put("esCapitan", esCapitan);
                        detallesJugadores.add(mapJugador);
                    }
                }
            }

            int jornadaNumero = (e.getJornada() != null) ? e.getJornada().getNumero() : 0;

            Map<String, Object> mapEquipo = new HashMap<>();
            mapEquipo.put("jornadaNumero", jornadaNumero);
            mapEquipo.put("puntosTotal", e.getPuntosTotalesJornada());
            mapEquipo.put("jugadores", detallesJugadores);
            resultado.add(mapEquipo);
        }
        return resultado;
    }

    @GetMapping("/jugador/{id}/historial-puntos")
    public List<Map<String, Object>> getHistorialPuntosJugador(@PathVariable Long id) {
        List<Map<String, Object>> resultado = new ArrayList<>();
        Jugador jugador = jugadorRepository.findById(id).orElseThrow();
        List<Actuacion> historialActuaciones = actuacionRepository.findByJugador(jugador);

        for (Actuacion a : historialActuaciones) {
            Map<String, Object> datos = new HashMap<>();
            datos.put("jornada", a.getJornada().getNumero());
            datos.put("puntos", a.getPuntosTotales());
            resultado.add(datos);
        }

        resultado.sort((m1, m2) -> Integer.compare(
                (Integer) m1.get("jornada"),
                (Integer) m2.get("jornada")
        ));
        return resultado;
    }

    @GetMapping("/premios-pendientes/{idUsuario}")
    public List<Map<String, Object>> verPremiosPendientes(@PathVariable Long idUsuario) {
        List<Map<String, Object>> resultado = new ArrayList<>();
        Usuario usuario = usuarioRepository.findById(idUsuario).orElseThrow();
        Jornada jornadaActual = fantasyService.getJornadaActiva();
        List<Equipo> equiposUsuario = equipoRepository.findByUsuario(usuario);

        for (Equipo e : equiposUsuario) {
            if (!e.getJornada().getId().equals(jornadaActual.getId()) && !e.isReclamado()) {
                int p = e.getPuntosTotalesJornada();
                int dinero = (p > 0) ? p * 250_000 : 0;

                int maxPuntos = 0;
                List<Actuacion> todasLasActuaciones = actuacionRepository.findAll();
                for (Actuacion a : todasLasActuaciones) {
                    if (a.getJornada().getId().equals(e.getJornada().getId())) {
                        if (a.getPuntosTotales() > maxPuntos) {
                            maxPuntos = a.getPuntosTotales();
                        }
                    }
                }

                boolean mvp = false;
                String nombreMvp = "";

                if (maxPuntos > 0) {
                    List<Jugador> alineacion = e.getJugadoresAlineados();
                    for (int i = 0; i < alineacion.size() && !mvp; i++) {
                        Jugador j = alineacion.get(i);
                        Optional<Actuacion> actOpt = actuacionRepository.findByJugadorAndJornada(j, e.getJornada());
                        if (actOpt.isPresent() && actOpt.get().getPuntosTotales() == maxPuntos) {
                            mvp = true;
                            nombreMvp = j.getNombre();
                        }
                    }
                }

                int bonus = mvp ? 3_000_000 : 0;

                Map<String, Object> mapPremio = new HashMap<>();
                mapPremio.put("idEquipo", e.getId());
                mapPremio.put("jornada", e.getJornada().getNumero());
                mapPremio.put("puntos", p);
                mapPremio.put("dineroFmt", fantasyService.formatearDinero(dinero + bonus));
                mapPremio.put("tieneMvp", mvp);
                mapPremio.put("nombreMvp", nombreMvp);
                mapPremio.put("bonusFmt", fantasyService.formatearDinero(bonus));
                resultado.add(mapPremio);
            }
        }
        return resultado;
    }

    @GetMapping("/clasificacion")
    public List<Map<String, Object>> verClasificacion() {
        List<Map<String, Object>> resultado = new ArrayList<>();
        List<Usuario> todosLosUsuarios = usuarioRepository.findAll();
        List<Equipo> todosEquipos = equipoRepository.findAll();
        List<Jugador> todosJugadores = jugadorRepository.findAll();

        for (Usuario u : todosLosUsuarios) {
            if (u.isActivo()) {
                int puntos = u.getPuntosExtra();
                for (Equipo e : todosEquipos) {
                    if (e.getUsuario().getId().equals(u.getId())) {
                        puntos = puntos + e.getPuntosTotalesJornada();
                    }
                }

                int valorPlantilla = 0;
                for (Jugador j : todosJugadores) {
                    if (j.getPropietario() != null && j.getPropietario().getId().equals(u.getId())) {
                        valorPlantilla = valorPlantilla + j.getValor();
                    }
                }

                String urlImagen = (u.getUrlImagen() != null) ? u.getUrlImagen() : "";

                Map<String, Object> mapUsuario = new HashMap<>();
                mapUsuario.put("nombre", u.getNombre());
                mapUsuario.put("puntos", puntos);
                mapUsuario.put("valorPlantilla", valorPlantilla);
                mapUsuario.put("urlImagen", urlImagen);
                resultado.add(mapUsuario);
            }
        }

        resultado.sort((m1, m2) -> {
            int cmp = Integer.compare((int) m2.get("puntos"), (int) m1.get("puntos"));
            if (cmp != 0) {
                return cmp;
            } else {
                return Integer.compare((int) m2.get("valorPlantilla"), (int) m1.get("valorPlantilla"));
            }
        });
        return resultado;
    }

    @GetMapping("/alineacion/capitanes")
    public Map<Long, Map<String, Object>> getCapitanesJornadaActual() {
        Map<Long, Map<String, Object>> resultado = new HashMap<>();
        Jornada jornadaActual = fantasyService.getJornadaActiva();
        List<Equipo> equipos = equipoRepository.findByJornada(jornadaActual);

        for (Equipo e : equipos) {
            Jugador cap = e.getCapitan();
            if (cap != null && e.getJugadoresAlineados() != null) {
                boolean estaAlineado = false;
                for (Jugador j : e.getJugadoresAlineados()) {
                    if (j != null && j.getId().equals(cap.getId())) {
                        estaAlineado = true;
                    }
                }
                if (estaAlineado) {
                    Map<String, Object> info = new HashMap<>();
                    info.put("capitanId", cap.getId());
                    info.put("capitanNombre", cap.getNombre());
                    resultado.put(e.getUsuario().getId(), info);
                }
            }
        }
        return resultado;
    }

    @PostMapping("/usuarios/ping/{idUsuario}")
    public List<String> pingUsuario(@PathVariable Long idUsuario) {
        List<String> resultado = new ArrayList<>();
        usuariosOnline.put(idUsuario, LocalDateTime.now());
        LocalDateTime limite = LocalDateTime.now().minusMinutes(5);

        for (Map.Entry<Long, LocalDateTime> entrada : usuariosOnline.entrySet()) {
            Long id = entrada.getKey();
            LocalDateTime fechaUltimaConexion = entrada.getValue();

            if (fechaUltimaConexion.isAfter(limite)) {
                Optional<Usuario> usuarioOpt = usuarioRepository.findById(id);
                if (usuarioOpt.isPresent()) {
                    resultado.add(usuarioOpt.get().getNombre());
                }
            }
        }
        return resultado;
    }

    @PostMapping("/alinear/{usuarioId}")
    public synchronized String guardarAlineacion(@RequestBody JsonNode body, @PathVariable Long usuarioId) {
        String resultado;
        Jornada jornada = fantasyService.getJornadaActiva();

        if (jornada.isBloqueada()) {
            return "⛔ La jornada está bloqueada. No puedes cambiar la alineación ni el capitán.";
        }

        if (body == null || body.isNull()) {
            return "❌ Error: Lista vacía.";
        }

        boolean formatoObjeto = body.isObject();
        JsonNode idsNode = body.isArray() ? body : body.get("idsJugadores");

        if (idsNode == null || !idsNode.isArray()) {
            return "❌ Error: Formato de alineación inválido.";
        }

        List<Long> idsJugadores = new ArrayList<>();
        for (JsonNode n : idsNode) {
            idsJugadores.add(n.asLong());
        }

        Long capitanId = null;
        if (formatoObjeto && body.has("capitanId") && !body.get("capitanId").isNull()) {
            capitanId = body.get("capitanId").asLong();
        }

        if (idsJugadores.size() > 7) {
            resultado = "❌ Máximo 7 jugadores.";
        } else {
            Usuario usuario = usuarioRepository.findById(usuarioId).orElseThrow();
            List<Jugador> seleccionados = jugadorRepository.findAllById(idsJugadores);
            boolean propiedadValida = true;
            String nombreInvalido = "";

            for (int i = 0; i < seleccionados.size() && propiedadValida; i++) {
                Jugador j = seleccionados.get(i);
                if (j.getPropietario() == null || !j.getPropietario().getId().equals(usuarioId)) {
                    propiedadValida = false;
                    nombreInvalido = j.getNombre();
                }
            }

            if (!propiedadValida) {
                resultado = "❌ " + nombreInvalido + " no te pertenece.";
            } else {
                Optional<Equipo> equipoOpt = equipoRepository.findByUsuarioAndJornada(usuario, jornada);
                Equipo equipoActual = equipoOpt.orElseGet(() -> new Equipo(usuario, jornada));

                Jugador capitanElegido = null;
                if (formatoObjeto) {
                    if (capitanId != null) {
                        for (Jugador j : seleccionados) {
                            if (j.getId().equals(capitanId)) {
                                capitanElegido = j;
                            }
                        }
                        if (capitanElegido == null) {
                            return "❌ El capitán debe ser uno de los jugadores alineados.";
                        }
                    }
                } else if (equipoActual.getCapitan() != null) {
                    Long idPrevio = equipoActual.getCapitan().getId();
                    for (Jugador j : seleccionados) {
                        if (j.getId().equals(idPrevio)) {
                            capitanElegido = j;
                        }
                    }
                }

                equipoActual.setJugadoresAlineados(seleccionados);
                equipoActual.setCapitan(capitanElegido);
                equipoRepository.save(equipoActual);

                String extraCap = (capitanElegido != null)
                        ? " (👑 Capitán: " + capitanElegido.getNombre() + " ×2)"
                        : " (sin capitán)";
                resultado = "✅ Alineación guardada para la jornada " + fantasyService.getNumeroJornadaReal() + extraCap;
            }
        }

        return resultado;
    }

    @PostMapping("/reclamar-premio/{idEquipo}")
    public String reclamarPremio(@PathVariable Long idEquipo) {
        String resultado;
        Equipo equipo = equipoRepository.findById(idEquipo).orElseThrow();

        if (equipo.isReclamado()) {
            resultado = "❌ Ya cobrado.";
        } else {
            int p = equipo.getPuntosTotalesJornada();
            int base = (p > 0) ? p * 250_000 : 0;

            int maxPuntos = 0;
            List<Actuacion> todasLasActuaciones = actuacionRepository.findAll();

            for (Actuacion a : todasLasActuaciones) {
                if (a.getJornada().getId().equals(equipo.getJornada().getId())) {
                    if (a.getPuntosTotales() > maxPuntos) {
                        maxPuntos = a.getPuntosTotales();
                    }
                }
            }

            boolean mvp = false;
            if (maxPuntos > 0) {
                List<Jugador> alineacion = equipo.getJugadoresAlineados();
                for (int i = 0; i < alineacion.size() && !mvp; i++) {
                    Jugador j = alineacion.get(i);
                    Optional<Actuacion> actOpt = actuacionRepository.findByJugadorAndJornada(j, equipo.getJornada());
                    if (actOpt.isPresent() && actOpt.get().getPuntosTotales() == maxPuntos) {
                        mvp = true;
                    }
                }
            }

            int bonus = mvp ? 3_000_000 : 0;

            Usuario u = equipo.getUsuario();
            u.setPresupuesto(u.getPresupuesto() + base + bonus);
            equipo.setReclamado(true);
            usuarioRepository.save(u);
            equipoRepository.save(equipo);

            String mensajeExito = "💰 Reclamado: " + fantasyService.formatearDinero(base);
            if (mvp) {
                mensajeExito = mensajeExito + " + 🏆 " + fantasyService.formatearDinero(bonus);
            }
            resultado = mensajeExito;
        }
        return resultado;
    }

    @PostMapping("/usuarios/{idUsuario}/avatar")
    public String actualizarMiAvatar(@PathVariable Long idUsuario, @RequestBody Map<String, String> datos) {
        String resultado;
        String nuevaUrl = datos.get("urlImagen");

        if (nuevaUrl == null || nuevaUrl.trim().isEmpty()) {
            resultado = "❌ Error: No se ha recibido la URL de la imagen.";
        } else {
            String urlLimpia = nuevaUrl.trim();

            if (!urlLimpia.startsWith("https://res.cloudinary.com/w1zhmtmj/")) {
                resultado = "❌ Error: La imagen debe proceder de Cloudinary.";
            } else {
                Optional<Usuario> usuarioOpt = usuarioRepository.findById(idUsuario);

                if (usuarioOpt.isEmpty()) {
                    resultado = "❌ Error: Usuario no encontrado.";
                } else {
                    Usuario u = usuarioOpt.get();
                    u.setUrlImagen(urlLimpia);
                    usuarioRepository.save(u);
                    resultado = "✅ Foto de perfil actualizada correctamente.";
                }
            }
        }

        return resultado;
    }

    // MÉTODO AUXILIAR
    private List<Map<String, Object>> mapJugadoresCampo(List<Actuacion> acts, int maxPuntos) {
        List<Map<String, Object>> resultado = new ArrayList<>();

        for (Actuacion a : acts) {
            Jugador j = a.getJugador();
            String nombre = (j.getNombre() != null) ? j.getNombre() : "Sin Nombre";
            String posicion = (j.getPosicion() != null) ? j.getPosicion() : "MED";
            String imagen = (j.getUrlImagen() != null) ? j.getUrlImagen() : "";
            boolean esMvp = (a.getPuntosTotales() == maxPuntos && maxPuntos > 0);

            Map<String, Object> mapJugador = new HashMap<>();
            mapJugador.put("nombre", nombre);
            mapJugador.put("posicion", posicion);
            mapJugador.put("puntos", a.getPuntosTotales());
            mapJugador.put("imagen", imagen);
            mapJugador.put("mvp", esMvp);
            resultado.add(mapJugador);
        }
        return resultado;
    }

    @GetMapping("/pujas/resumen/{usuarioId}")
    public Map<String, Object> getResumenPujas(@PathVariable Long usuarioId) {
        pujaService.resolverPujasAtrasadas();
        List<Puja> pujasUsuario = pujaRepository.findByUsuarioId(usuarioId);
        long totalPujas = 0L;

        for (Puja p : pujasUsuario) {
            totalPujas = totalPujas + p.getCantidad();
        }

        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("totalPujas", totalPujas);
        respuesta.put("numPujas", pujasUsuario.size());

        return respuesta;
    }
}