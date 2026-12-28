package com.fantasy.ligabarrio.controller;

import com.fantasy.ligabarrio.model.*;
import com.fantasy.ligabarrio.repository.*;
import com.fantasy.ligabarrio.service.CalculadoraPuntosService;
import com.fantasy.ligabarrio.service.FantasyService;
import com.fantasy.ligabarrio.service.NotificacionPushService;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/admin")
public class AdminController {

    private final EquipoRepository er;
    private final JugadorRepository jR;
    private final UsuarioRepository uR;
    private final JornadaRepository joR;
    private final ActuacionRepository aR;
    private final NoticiaRepository nR;
    private final OfertaRepository oR;
    private final TemporadaRepository tR;
    private final CalculadoraPuntosService calculadora;
    private final FantasyService fS;
    private final PujaRepository puR;
    private final NotificacionPushService pushService;

    public AdminController(EquipoRepository er, JugadorRepository jR, UsuarioRepository uR, JornadaRepository joR,
                           ActuacionRepository aR, NoticiaRepository nR, OfertaRepository oR,
                           TemporadaRepository tR, CalculadoraPuntosService calculadora, FantasyService fS,
                           PujaRepository puR, NotificacionPushService pushService) {
        this.er = er;
        this.jR = jR;
        this.uR = uR;
        this.joR = joR;
        this.aR = aR;
        this.nR = nR;
        this.oR = oR;
        this.tR = tR;
        this.calculadora = calculadora;
        this.fS = fS;
        this.puR = puR;
        this.pushService = pushService;
    }

    // GET-MAPPING
    @GetMapping("/estado-bloqueo")
    public boolean getEstadoBloqueo() {
        boolean resultado = fS.getJornadaActiva().isBloqueada();
        return resultado;
    }

    @GetMapping("/usuarios-gestion")
    public List<Usuario> getUsuariosGestion() {
        List<Usuario> resultado = uR.findAll();
        return resultado;
    }

    @GetMapping("/pendientes")
    public List<Usuario> verUsuariosPendientes() {
        List<Usuario> resultado = new ArrayList<>();
        List<Usuario> todos = uR.findAll();

        for (Usuario u : todos) {
            if (!u.isActivo()) {
                resultado.add(u);
            }
        }

        return resultado;
    }

    @GetMapping("/jugadores-puntuados")
    public List<Jugador> getJugadoresPuntuados() {
        List<Jugador> resultado = new ArrayList<>();
        Jornada actual = fS.getJornadaActiva();
        List<Actuacion> actuacionesJornada = aR.findByJornada(actual);

        for (Actuacion a : actuacionesJornada) {
            resultado.add(a.getJugador());
        }

        //Ordenamos
        resultado.sort((j1, j2) -> {
            int p1 = fS.getPesoPosicion(j1.getPosicion());
            int p2 = fS.getPesoPosicion(j2.getPosicion());
            if (p1 != p2) return Integer.compare(p1, p2);
            else return j1.getNombre().compareToIgnoreCase(j2.getNombre());
        });
        return resultado;
    }

    @GetMapping("/jugadores-pendientes")
    public List<Jugador> getJugadoresPendientes() {
        List<Jugador> resultado = new ArrayList<>();
        Jornada actual = fS.getJornadaActiva();

        List<Jugador> todosJugadores = jR.findAll();
        List<Actuacion> actuacionesJornada = aR.findByJornada(actual);

        List<Long> idsPuntuados = new ArrayList<>();
        for (Actuacion a : actuacionesJornada) {
            idsPuntuados.add(a.getJugador().getId());
        }

        for (Jugador j : todosJugadores) {
            if (!idsPuntuados.contains(j.getId())) {
                resultado.add(j);
            }
        }

        resultado.sort((j1, j2) -> {
            int p1 = fS.getPesoPosicion(j1.getPosicion());
            int p2 = fS.getPesoPosicion(j2.getPosicion());
            if (p1 != p2)  {
                return Integer.compare(p1, p2);
            } else  {
                return j1.getNombre().compareToIgnoreCase(j2.getNombre());
            }
        });
        return resultado;
    }

    @GetMapping("/limpiar-clones/{numJornada}")
    public String limpiarClonesJornada(@PathVariable int numJornada) {
        String resultado;

        Jornada jornada = null;
        List<Jornada> todasLasJornadas = joR.findAll();
        for (int i = 0; i < todasLasJornadas.size() && jornada == null; i++) {
            if (todasLasJornadas.get(i).getNumero() == numJornada) {
                jornada = todasLasJornadas.get(i);
            }
        }

        if (jornada == null) {
            resultado = "❌ Error: Jornada no encontrada.";
        } else {
            List<Actuacion> todas = new ArrayList<>();
            List<Actuacion> actuacionesBD = aR.findAll();

            for (Actuacion a : actuacionesBD) {
                if (a.getJornada().getId().equals(jornada.getId())) {
                    todas.add(a);
                }
            }

            //Agrupamos por ID de jugador
            Map<Long, List<Actuacion>> porJugador = new HashMap<>();
            for (Actuacion a : todas) {
                Long idJugador = a.getJugador().getId();

                if (!porJugador.containsKey(idJugador)) {
                    porJugador.put(idJugador, new ArrayList<>());
                }
                porJugador.get(idJugador).add(a);
            }

            int borrados = 0;

            for (Map.Entry<Long, List<Actuacion>> entrada : porJugador.entrySet()) {
                List<Actuacion> lista = entrada.getValue();

                if (lista.size() > 1) {

                    lista.sort((a, b) -> {
                        if (a.getColorEquipo() != null && b.getColorEquipo() == null) {
                            return -1;
                        } else if (b.getColorEquipo() != null && a.getColorEquipo() == null) {
                            return 1;
                        } else {
                            return b.getId().compareTo(a.getId());
                        }
                    });

                    for (int i = 1; i < lista.size(); i++) {
                        Actuacion clon = lista.get(i);
                        Jugador j = clon.getJugador();

                        int puntosSobrantes = clon.getPuntosTotales();
                        int valorSobrante = puntosSobrantes * 100_000;
                        j.setPuntosAcumulados(j.getPuntosAcumulados() - puntosSobrantes);
                        j.setValor(j.getValor() - valorSobrante);
                        j.setClausula(j.getClausula() - valorSobrante);

                        jR.save(j);
                        aR.delete(clon);
                        borrados++;
                    }
                }
            }
            resultado = "Se han eliminado " + borrados + " clones.";
        }
        return resultado;
    }

    //POST-MAPPING
    @PostMapping("/registrar")
    public String registrarActa(@RequestBody Map<String, Object> datos) {
        String resultado;

        Long idJugador = Long.valueOf(datos.get("idJugador").toString());
        boolean jugado = (Boolean) datos.get("jugado");
        boolean victoria = (Boolean) datos.get("victoria");
        boolean derrota = (Boolean) datos.get("derrota");
        int goles = Integer.parseInt(datos.get("goles").toString());
        int golesEncajados = Integer.parseInt(datos.get("golesEncajados").toString());
        int autogoles = Integer.parseInt(datos.get("autogoles").toString());
        String colorEquipo = (String) datos.get("colorEquipo");

        Jugador jugador = jR.findById(idJugador).orElseThrow();
        Jornada jornada = fS.getJornadaActiva();

        Optional<Actuacion> actaExistente = aR.findByJugadorAndJornada(jugador, jornada);

        if (actaExistente.isPresent()) {
            resultado = "❌ Error: Este jugador ya tiene puntos en esta jornada.";
        } else {
            Actuacion acta = new Actuacion(jugador, jornada);
            acta.setJugado(jugado);
            acta.setVictoria(victoria);
            acta.setDerrota(derrota);
            acta.setGolesMarcados(goles);
            acta.setGolesEncajados(golesEncajados);
            acta.setAutogoles(autogoles);
            acta.setColorEquipo(colorEquipo);

            int puntos = calculadora.calcularPuntos(acta);
            acta.setPuntosTotales(puntos);
            aR.save(acta);

            int valorSumar = puntos * 100_000;
            jugador.setPuntosAcumulados(jugador.getPuntosAcumulados() + puntos);
            jugador.setValor(jugador.getValor() + valorSumar);

            if (jugador.getClausula() < jugador.getValor()) {
                jugador.setClausula(jugador.getValor());
            }

            jR.save(jugador);
            resultado = "✅ Puntos registrados: " + jugador.getNombre() + " (" + puntos + " pts)";
        }

        return resultado;
    }

    @PostMapping("/toggle-bloqueo")
    public String toggleBloqueo() {
        String resultado;
        Jornada actual = fS.getJornadaActiva();

        if (actual.isBloqueada()) {
            actual.setBloqueada(false);
            actual.setDiaBloqueo(null);
            resultado = "Bloqueo DESACTIVADO 🔓";
        } else {
            actual.setBloqueada(true);
            actual.setDiaBloqueo(java.time.LocalDate.now(java.time.ZoneId.of("Europe/Madrid")));
            resultado = "Bloqueo ACTIVADO 🔒";
        }
        joR.save(actual);

        if (actual.isBloqueada()) {
            pushService.enviarATodos("⚽ ¡Hoy es día de partido!", "El mercado ya está bloqueado. Recuerda guardar la alineación ¡o no puntuarás esta jornada!.");
        } else {
            pushService.enviarATodos("🔓 ¡Fin de la jornada!", "El bloqueo ha terminado. Ya puedes fichar y alinear.");
        }

        return resultado;
    }

    @PostMapping("/cerrar-jornada")
    public String cerrarJornada() {
        String resultado;
        Jornada actual = fS.getJornadaActiva();
        List<Equipo> equipos = er.findByJornada(actual);
        StringBuilder res = new StringBuilder();

        for (Equipo e : equipos) {
            Usuario u = e.getUsuario();

            if (u.getPresupuesto() < 0) {
                e.setPuntosTotalesJornada(0);
                er.save(e);
                res.append("🚫 ").append(u.getNombre()).append(" (Saldo Negativo)\n");

            } else {
                int total = 0;
                Long capitanId = (e.getCapitan() != null) ? e.getCapitan().getId() : null;

                for (Jugador j : e.getJugadoresAlineados()) {
                    Optional<Actuacion> actuacionOpt = aR.findByJugadorAndJornada(j, actual);
                    if (actuacionOpt.isPresent()) {
                        int pts = actuacionOpt.get().getPuntosTotales();
                        if (capitanId != null && capitanId.equals(j.getId())) {
                            pts = pts * 2;
                        }
                        total = total + pts;
                    }
                }

                e.setPuntosTotalesJornada(total);
                er.save(e);
                res.append("✅ ").append(u.getNombre()).append(": ").append(total).append("p\n");
            }
            }

        Jornada nueva = new Jornada();
        nueva.setNumero(actual.getNumero() + 1);
        nueva.setBloqueada(actual.isBloqueada());
        nueva.setDiaBloqueo(actual.getDiaBloqueo());
        joR.save(nueva);

        nR.save(new Noticia("🏁 JORNADA " + actual.getNumero() + " FINALIZADA con éxito."));

        pushService.enviarATodos(
                "🏁 La jornada " + actual.getNumero() + " ha terminado",
                "¡Ya están los resultados! Entra para recoger tu dinero y ver los puntos y la clasificación."
        );

        resultado = "✅ Jornada terminada.";
        return resultado;
    }

    @PostMapping("/aprobar/{idUsuario}")
    public String aprobarUsuario(@PathVariable Long idUsuario) {

        String resultado;
        Usuario u = uR.findById(idUsuario).orElseThrow();

        u.setActivo(true);
        uR.save(u);
        nR.save(new Noticia("👋 BIENVENIDA: " + u.getNombre() + " ha entrado a la liga."));

        pushService.enviarATodos(
                "¡Nuevo mánager en la liga!",
                u.getNombre() + " ha entrado a la liga."
        );

        resultado = "✅ Usuario aprobado.";

        return resultado;
    }

    @PostMapping("/editar-usuario/{idUsuario}")
    public String editarUsuario(@PathVariable Long idUsuario, @RequestBody Map<String, String> datos) {
        String nuevoNombre = datos.get("nombre");
        String resultado;
        Usuario existente = uR.findByNombre(nuevoNombre);

        if (nuevoNombre == null || nuevoNombre.trim().isEmpty()) {
            resultado = "❌ El nombre no puede estar vacío.";
        } else if (existente != null && !existente.getId().equals(idUsuario)) {
            resultado = "❌ Ese nombre ya está en uso por otro jugador.";
        } else {
            Usuario u = uR.findById(idUsuario).orElseThrow();
            String antiguo = u.getNombre();
            u.setNombre(nuevoNombre);
            uR.save(u);
            resultado = "✅ Se ha cambiado el nombre '" + antiguo + "' a '" + nuevoNombre + "'.";
        }
        return resultado;
    }

    @PostMapping("/modificar-saldo/{idUsuario}/{cantidad}")
    public String modificarSaldo(@PathVariable Long idUsuario, @PathVariable int cantidad) {
        String resultado;

        if (cantidad == 0) {
            resultado = "❌ La cantidad no puede ser cero.";
        } else {
            String accion;
            if (cantidad > 0) {
                accion = "ingresado";
            } else {
                accion = "retirado";
            }

            if (idUsuario == 0L) {
                List<Usuario> todosLosUsuarios = uR.findAll();
                List<Usuario> usuariosModificados = new ArrayList<>();

                for (Usuario u : todosLosUsuarios) {
                    if (u.isActivo()) {
                        u.setPresupuesto(u.getPresupuesto() + cantidad);
                        usuariosModificados.add(u);
                    }
                }
                uR.saveAll(usuariosModificados);

                String tituloSaldo = cantidad > 0 ? "💰 Prima recibida" : "💸 Retirada de saldo";
                pushService.enviarATodos(
                        tituloSaldo,
                        "El administrador ha " + accion + " " + fS.formatearDinero(Math.abs(cantidad)) + " a todos los mánagers."
                );

                resultado = "✅ Se han " + accion + " " + fS.formatearDinero(Math.abs(cantidad)) + " a todos los mánagers.";

            } else {
                Usuario u = uR.findById(idUsuario).orElseThrow();
                u.setPresupuesto(u.getPresupuesto() + cantidad);
                uR.save(u);

                String tituloSaldo = cantidad > 0 ? "💰 Ingreso recibido" : "💸 Retirada de saldo";
                pushService.enviarAUsuario(
                        u.getId(),
                        tituloSaldo,
                        "El administrador te ha " + accion + " " + fS.formatearDinero(Math.abs(cantidad)) + "."
                );

                resultado = "✅ Se han " + accion + " " + fS.formatearDinero(Math.abs(cantidad)) + " a " + u.getNombre() + ".";
            }
        }
        return resultado;
    }

    @PostMapping("/modificar-puntos-extra/{idUsuario}/{puntos}")
    public String modificarPuntosExtra(@PathVariable Long idUsuario, @PathVariable int puntos) {
        String resultado;
        Usuario u = uR.findById(idUsuario).orElseThrow();
        u.setPuntosExtra(u.getPuntosExtra() + puntos);
        uR.save(u);

        String accion;
        if (puntos >= 0) {
            accion = "añadido";
        } else {
            accion = "restado";
        }

        String tituloPuntos = puntos >= 0 ? "⭐ Puntos extra" : "⚠️ Puntos restados";
        pushService.enviarAUsuario(
                u.getId(),
                tituloPuntos,
                "El administrador te ha " + accion + " " + Math.abs(puntos) + " puntos en la clasificación general."
        );

        resultado = "✅ Se han " + accion + " " + Math.abs(puntos) + " puntos a " + u.getNombre() + " en la clasificación general.";

        return resultado;
    }

    @PostMapping("/actualizar-avatar/{idUsuario}")
    public String actualizarAvatarUsuario(@PathVariable Long idUsuario, @RequestBody Map<String, String> datos) {
        String resultado;
        String nuevaUrl = datos.get("urlImagen");
        if (nuevaUrl == null || nuevaUrl.trim().isEmpty()) {
            resultado = "❌ Error. La ruta de la imagen no puede estar vacía.";
        } else {
            Usuario u = uR.findById(idUsuario).orElseThrow();
            u.setUrlImagen(nuevaUrl.trim());
            uR.save(u);
            resultado = "✅ La foto de perfil de " + u.getNombre() + " ha sido actualizada.";
        }

        return resultado;
    }

    @PostMapping("/reset-liga")
    public String resetearLiga() {
        String resultado;
        List<Jugador> jugadores = jR.findAll();

        for (Jugador j : jugadores) {
            int valorBase = j.calcularPrecioFinal(j.getEdad(), j.getMedia());
            j.setPropietario(null);
            j.setPuntosAcumulados(0);
            j.setValor(valorBase);
            j.setClausula(valorBase);
            j.setEstado("DISPONIBLE");
            j.setJornadaFichaje(0L);
            j.setFechaFichaje(null);
            j.setFechaFinBlindaje(null);
            j.setFechaVenta(null);
        }
        jR.saveAll(jugadores);

        List<Usuario> usuarios = uR.findAll();
        for (Usuario u : usuarios) {
            u.setPresupuesto(100_000_000);
            u.setPuntosExtra(0);
        }
        uR.saveAll(usuarios);

        er.deleteAll();
        puR.deleteAll();
        aR.deleteAll();
        nR.deleteAll();
        oR.deleteAll();
        joR.deleteAll();

        List<Temporada> temporadas = tR.findAll();
        int maxAnio = 2026;
        for (Temporada t : temporadas) {
            t.setActiva(false);
            if (t.getAnio() > maxAnio) {
                maxAnio = t.getAnio();
            }
        }
        if (!temporadas.isEmpty()) {
            tR.saveAll(temporadas);
        }

        Temporada nuevaTemporada = new Temporada(maxAnio + 1);
        tR.save(nuevaTemporada);

        Jornada j1 = new Jornada(1, java.time.LocalDate.now(java.time.ZoneId.of("Europe/Madrid")), nuevaTemporada);
        joR.save(j1);

        nR.save(new Noticia("LIGA RESETEADA. ¡Arranca la " + nuevaTemporada.getNombre() + "!"));

        pushService.enviarATodos(
                "🔄 ¡Nueva temporada!",
                "La liga ha sido reseteada. Arranca la " + nuevaTemporada.getNombre() + "."
        );

        resultado = "✅ Liga reseteada. Nueva temporada: " + nuevaTemporada.getNombre();

        return resultado;
    }

    @PostMapping("/reset-puntos/{idJugador}")
    public String resetearPuntosJugador(@PathVariable Long idJugador) {
        String resultado;
        Jugador jugador = jR.findById(idJugador).orElseThrow();
        Jornada jornada = fS.getJornadaActiva();
        Optional<Actuacion> actaOpt = aR.findByJugadorAndJornada(jugador, jornada);

        if (actaOpt.isEmpty()) {
            resultado = "❌ Este jugador no tiene puntos registrados en esta jornada.";
        } else {
            Actuacion acta = actaOpt.get();
            int puntosRestar = acta.getPuntosTotales();
            int valorRestar = puntosRestar * 100_000;

            jugador.setPuntosAcumulados(jugador.getPuntosAcumulados() - puntosRestar);
            jugador.setValor(jugador.getValor() - valorRestar);
            jugador.setClausula(jugador.getClausula() - valorRestar);

            aR.delete(acta);
            jR.save(jugador);
            resultado = "✅ CORREGIDO: Puntos de " + jugador.getNombre() + "(" + jugador.getPosicion() + ") "
                    + puntosRestar + " pts y " + fS.formatearDinero(valorRestar) + " valor)";
        }
        return resultado;
    }

    @PostMapping("/eliminar-jugador/{id}")
    public String eliminarJugador(@PathVariable Long id) {
        String resultado;
        Optional<Jugador> jOpt = jR.findById(id);
        if (jOpt.isEmpty()) {
            resultado = "❌ Error: El jugador no existe.";
        } else {
            Jugador j = jOpt.get();
            if (j.getPropietario() != null) {
                j.setPropietario(null);
                jR.save(j);
            }

            aR.deleteAll(aR.findByJugador(j));
            oR.deleteAll(oR.findByJugador(j));

            List<Equipo> todosEquipos = er.findAll();
            for (Equipo equipo : todosEquipos) {
                boolean modificado = false;
                if (equipo.getJugadoresAlineados().removeIf(jug -> jug.getId().equals(j.getId()))) {
                    modificado = true;
                }
                if (equipo.getCapitan() != null && equipo.getCapitan().getId().equals(j.getId())) {
                    equipo.setCapitan(null);
                    modificado = true;
                }
                if (modificado) {
                    er.save(equipo);
                }
            }

            List<Puja> pujasJugador = puR.findByJugador(j);
            puR.deleteAll(pujasJugador);

            jR.delete(j);
            resultado = "✅ El jugador " + j.getNombre() + "(" + j.getPosicion() + ") ha sido eliminado.";
        }
        return resultado;
    }

    @PostMapping("/reset-puntos-jornada/{idJugador}/{numJornada}")
    public String resetPuntosJornada(@PathVariable Long idJugador, @PathVariable int numJornada) {
        String resultado;
        Jugador jug = jR.findById(idJugador).orElseThrow();
        Jornada jornada = joR.findAll().stream().filter(j -> j.getNumero() == numJornada).findFirst().orElseThrow();

        List<Actuacion> actas = aR.findAll().stream()
                .filter(a -> a.getJugador().getId().equals(idJugador) && a.getJornada().getId().equals(jornada.getId()))
                .collect(Collectors.toList());

        if (actas.isEmpty()) {
            resultado = "❌ Este jugador no tiene puntos registrados en la jornada " + numJornada + ".";
        } else {
            int clonesBorrados = 0;
            for (Actuacion acta : actas) {
                int puntosRestar = acta.getPuntosTotales();
                int valorRestar = puntosRestar * 100_000;

                jug.setPuntosAcumulados(jug.getPuntosAcumulados() - puntosRestar);
                jug.setValor(jug.getValor() - valorRestar);
                jug.setClausula(jug.getClausula() - valorRestar);

                aR.delete(acta);
                clonesBorrados++;
            }
            jR.save(jug);
            resultado = "✅ Se eliminaron " + clonesBorrados + " registros de " + jug.getNombre() + "(" + jug.getPosicion() + ") en la jornada " + numJornada + ".";
        }

        return resultado;
    }

    @PostMapping("/add-puntos-jornada/{idJugador}/{numJornada}/{puntos}/{color}")
    public String addPuntosJornada(@PathVariable Long idJugador, @PathVariable int numJornada, @PathVariable int puntos, @PathVariable String color) {
        String resultado;
        Jugador jugador = jR.findById(idJugador).orElseThrow();
        Jornada jornada = joR.findAll().stream().filter(j -> j.getNumero() == numJornada).findFirst().orElseThrow();

        List<Actuacion> actas = aR.findAll().stream().filter(a -> a.getJugador().getId().
                equals(idJugador) && a.getJornada().getId().equals(jornada.getId())).collect(Collectors.toList());

        Actuacion acta;
        if (!actas.isEmpty()) {
            acta = actas.get(0); //Si ya existe, la actualizamos
        } else {
            acta = new Actuacion(jugador, jornada); //Si no existe, la creamos
        }

        acta.setPuntosTotales(puntos);
        acta.setJugado(true);
        acta.setColorEquipo(color);
        aR.save(acta);

        int valorSumar = puntos * 100_000;
        jugador.setPuntosAcumulados(jugador.getPuntosAcumulados() + puntos);
        jugador.setValor(jugador.getValor() + valorSumar);

        if (jugador.getClausula() < jugador.getValor()) {
            jugador.setClausula(jugador.getValor());
        }
        jR.save(jugador);

        resultado = "✅ El jugador " + jugador.getNombre() + "(" + jugador.getPosicion() + ") ha hecho " + puntos
                + " puntos en la jornada " + numJornada + ".";
        return resultado;
    }

    @PostMapping("/cambiar-estado/{idJugador}/{nuevoEstado}")
    public String cambiarEstadoJugador(@PathVariable Long idJugador, @PathVariable String nuevoEstado) {
        String resultado;
        Jugador j = jR.findById(idJugador).orElseThrow();

        String estadoLimpio = nuevoEstado.replace("-", " ");
        j.setEstado(estadoLimpio);
        jR.save(j);

        resultado = "✅ Estado de " + j.getNombre() + " cambiado a " + estadoLimpio;

        return resultado;
    }

    @PostMapping("/actualizar-imagen/{idJugador}")
    public String actualizarImagen(@PathVariable Long idJugador, @RequestBody Map<String, String> datos) {
        String resultado;
        String nuevaUrl = datos.get("urlImagen");
        if (nuevaUrl == null || nuevaUrl.trim().isEmpty()) {
            resultado = "❌ Error: La ruta de la imagen no puede estar vacía.";
        } else {
            Jugador j = jR.findById(idJugador).orElseThrow();
            j.setUrlImagen(nuevaUrl.trim());
            jR.save(j);
            resultado = "✅ La foto de " + j.getNombre() + " (" + j.getPosicion() + ") " + " ha sido actualizada.";
        }
        return resultado;
    }

    @PostMapping("/reset-mercado")
    public String resetearMercado() {
        String resultado;

        fS.incrementarDesplazamiento();
        puR.deleteAll();
        nR.save(new Noticia(" 🛒 MERCADO: El administrador ha regenerado el mercado. Las pujas anteriores se han cancelado."));

        pushService.enviarATodos(
                " 🛒 Mercado renovado",
                " El administrador ha regenerado el mercado. Las pujas anteriores se han cancelado."
        );

        resultado = "✅ Nuevo mercado generado. Se han eliminado las pujas activas sin modificar los saldos.";
        return resultado;
    }

    // DELETE-MAPPING
    @DeleteMapping("/rechazar/{idUsuario}")
    public String rechazarUsuario(@PathVariable Long idUsuario) {
        String resultado;
        uR.deleteById(idUsuario);
        resultado = "Solicitud rechazada.";

        return resultado;
    }

    @DeleteMapping("/eliminar-usuario/{idUsuario}")
    public String eliminarUsuario(@PathVariable Long idUsuario) {
        String resultado = "";
        Usuario u = uR.findById(idUsuario).orElseThrow();
        if (u.isEsAdmin() && !u.getNombre().equals("Cristian")) {
            resultado = "❌ No se puede borrar al admin.";
        } else {
            jR.findAll().stream().filter(j -> j.getPropietario() != null && j.getPropietario().getId().equals(idUsuario)).forEach(j -> {
                j.setPropietario(null);
                j.setClausula(j.getValor());
                jR.save(j);
            });

            er.deleteAll(er.findByUsuario(u));

            List<Oferta> ofertasRelacionadas = oR.findAll().stream().filter(o -> o.getVendedor().getId().equals(idUsuario) || o.getComprador().getId().equals(idUsuario)).collect(Collectors.toList());
            oR.deleteAll(ofertasRelacionadas);
            puR.deleteAll(puR.findByUsuario(u));

            uR.delete(u);

            resultado = "✅ Usuario eliminado correctamente.";
        }
        return resultado;
    }
}