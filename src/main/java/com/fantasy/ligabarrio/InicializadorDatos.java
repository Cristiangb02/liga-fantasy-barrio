package com.fantasy.ligabarrio;

import com.fantasy.ligabarrio.model.Jornada;
import com.fantasy.ligabarrio.model.Jugador;
import com.fantasy.ligabarrio.model.Temporada;
import com.fantasy.ligabarrio.model.Usuario;
import com.fantasy.ligabarrio.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

@Component
public class InicializadorDatos implements CommandLineRunner {

    private final JugadorRepository juR;
    private final TemporadaRepository tR;
    private final JornadaRepository joR;
    private final UsuarioRepository uR;
    private final EquipoRepository eR;
    private final ActuacionRepository aR;
    private final NoticiaRepository nR;

    @Value("${admin.usuario}")
    private String adminUser;

    @Value("${admin.password}")
    private String adminPass;

    public InicializadorDatos(JugadorRepository juR, TemporadaRepository tR, JornadaRepository joR, UsuarioRepository uR,
                              EquipoRepository eR, ActuacionRepository aR, NoticiaRepository nR) {
        this.juR = juR;
        this.tR = tR;
        this.joR = joR;
        this.uR = uR;
        this.eR = eR;
        this.aR = aR;
        this.nR = nR;
    }

    @Override
    public void run(String... args) throws Exception {

        Temporada t2026;
        if (tR.count() == 0) {
            t2026 = new Temporada(2026);
            tR.save(t2026);
        } else {
            t2026 = tR.findAll().get(0);
        }

        List<Jugador> lista = new ArrayList<>();

        //PORTEROS
        lista.add(new Jugador("Carlos", "PORTERO", 53, 7.19, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/carlos.png"));
        lista.add(new Jugador("Carmelo", "PORTERO", 55, 5.69, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/carmelo.png"));
        lista.add(new Jugador("Cristian", "PORTERO", 25, 7.58, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791146/cristianportero.png"));
        lista.add(new Jugador("Diego", "PORTERO", 50, 7.29, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/diegop.png"));
        lista.add(new Jugador("Fran", "PORTERO", 54, 5.73, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791146/franportero.png"));
        lista.add(new Jugador("Jhona", "PORTERO", 49, 8.87, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791138/jhonap.jpg"));
        lista.add(new Jugador("Juanlu", "PORTERO", 57, 5.58, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juanlup.png"));
        lista.add(new Jugador("Sebas", "PORTERO", 31, 6.27, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791143/sebasp.png"));
        lista.add(new Jugador("Sergio", "PORTERO", 35, 6.17, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/sergiop.png"));

        //DEFENSAS
        lista.add(new Jugador("Alejandro", "DEFENSA", 33, 6.63, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandro.png"));
        lista.add(new Jugador("Alejandro G.", "DEFENSA", 31, 6.72, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandrogarrocho.png"));
        lista.add(new Jugador("Álvaro", "DEFENSA", 33, 6.0, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/alvaro.png"));
        lista.add(new Jugador("Álvaro O.", "DEFENSA", 26, 6.46, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/alvaroO.png"));
        lista.add(new Jugador("Andrés", "DEFENSA", 53, 4.5, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/andres.png"));
        lista.add(new Jugador("Cardenas", "DEFENSA", 46, 6.51, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791133/cardenas.png"));
        lista.add(new Jugador("Chico", "DEFENSA", 47, 6.08, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/chico.png"));
        lista.add(new Jugador("Conce", "DEFENSA", 30, 5.93, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791146/conce.png"));
        lista.add(new Jugador("Cristian", "DEFENSA", 25, 7.33, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/cristian.png"));
        lista.add(new Jugador("David", "DEFENSA", 37, 5.69, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/david.png"));
        lista.add(new Jugador("Diego", "DEFENSA", 50, 8.81, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/diego.png"));
        lista.add(new Jugador("Javier", "DEFENSA", 59, 6.02, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/javier.png"));
        lista.add(new Jugador("Javier M.", "DEFENSA", 55, 6.81, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/javierm.png"));
        lista.add(new Jugador("Jesús Jr", "DEFENSA", 26, 7.45, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791136/jesusjr.png"));
        lista.add(new Jugador("Jhona", "DEFENSA", 49, 6.64, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791138/jhona.jpg"));
        lista.add(new Jugador("Jose", "DEFENSA", 46, 8.15, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791138/jose.png"));
        lista.add(new Jugador("Juan", "DEFENSA", 46, 6.11, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juan.jpg"));
        lista.add(new Jugador("Juanlu", "DEFENSA", 57, 6.82, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juanlu.png"));
        lista.add(new Jugador("Lucas", "DEFENSA", 56, 6.38, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791140/lucas.png"));
        lista.add(new Jugador("Luis", "DEFENSA", 58, 4.95, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791140/luis.png"));
        lista.add(new Jugador("Mario", "DEFENSA", 60, 7.37, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791141/mario.png"));
        lista.add(new Jugador("Pablo", "DEFENSA", 27, 6.6, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1798454217/pablo.png"));
        lista.add(new Jugador("Pablo M.", "DEFENSA", 22, 6.64, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791142/pabloM.png"));
        lista.add(new Jugador("Paco", "DEFENSA", 63, 6.95, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791143/paco.png"));

        //MEDIOS
        lista.add(new Jugador("Alberto", "MEDIO", 40, 8.2, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791133/alberto.png"));
        lista.add(new Jugador("Alejandro", "MEDIO", 33, 8.02, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandro.png"));
        lista.add(new Jugador("Alejandro G.", "MEDIO", 31, 7.63, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandrogarrocho.png"));
        lista.add(new Jugador("Álvaro O.", "MEDIO", 26, 7.09, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/alvaroO.png"));
        lista.add(new Jugador("Álvaro", "MEDIO", 33, 5.87, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/alvaro.png"));
        lista.add(new Jugador("Andrés", "MEDIO", 26, 8.13, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791819/user.png"));
        lista.add(new Jugador("Cardenas", "MEDIO", 46, 7.18, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791133/cardenas.png"));
        lista.add(new Jugador("Chico", "MEDIO", 47, 4.95, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/chico.png"));
        lista.add(new Jugador("Conce", "MEDIO", 30, 6.99, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791146/conce.png"));
        lista.add(new Jugador("Cristian", "MEDIO", 25, 6.96, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/cristian.png"));
        lista.add(new Jugador("David", "MEDIO", 37, 6.29, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/david.png"));
        lista.add(new Jugador("Felipe", "MEDIO", 32, 8.21, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/felipe.png"));
        lista.add(new Jugador("Javier", "MEDIO", 59, 5.52, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/javier.png"));
        lista.add(new Jugador("Javier G.", "MEDIO", 59, 6.84, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791819/user.png"));
        lista.add(new Jugador("Javier M.", "MEDIO", 55, 4.15, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/javierm.png"));
        lista.add(new Jugador("Jesús Jr", "MEDIO", 26, 8.38, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791136/jesusjr.png"));
        lista.add(new Jugador("Juan", "MEDIO", 46, 5.57, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juan.jpg"));
        lista.add(new Jugador("Lucas", "MEDIO", 56, 6.05, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791140/lucas.png"));
        lista.add(new Jugador("Luis", "MEDIO", 58, 6.14, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791140/luis.png"));
        lista.add(new Jugador("Mario", "MEDIO", 60, 5.22, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791141/mario.png"));
        lista.add(new Jugador("Oswaldo", "MEDIO", 46, 7.5, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791142/oswi.jpg"));
        lista.add(new Jugador("Pablo", "MEDIO", 27, 7.0, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1798454217/pablo.png"));
        lista.add(new Jugador("Pablo M.", "MEDIO", 22, 7.22, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791142/pabloM.png"));
        lista.add(new Jugador("Pepe", "MEDIO", 68, 6.47, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791143/pepe.jpg"));
        lista.add(new Jugador("Sebas", "MEDIO", 34, 8.58, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791144/sebastian.png"));
        lista.add(new Jugador("Sebas D.", "MEDIO", 32, 7.54, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791819/user.png"));
        lista.add(new Jugador("Sergio", "MEDIO", 35, 8.62, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/sergio.png"));

        //DELANTEROS
        lista.add(new Jugador("Álvaro O.", "DELANTERO", 26, 6.47, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/alvaroO.png"));
        lista.add(new Jugador("Alejandro", "DELANTERO", 33, 7.41, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandro.png"));
        lista.add(new Jugador("Alejandro G.", "DELANTERO", 31, 5.78, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/alejandrogarrocho.png"));
        lista.add(new Jugador("Cristian", "DELANTERO", 25, 7.13, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/cristian.png"));
        lista.add(new Jugador("David", "DELANTERO", 37, 4.33, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791134/david.png"));
        lista.add(new Jugador("Felipe", "DELANTERO", 32, 8.4, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/felipe.png"));
        lista.add(new Jugador("Jesus", "DELANTERO", 43, 7.15, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791135/jesus.png"));
        lista.add(new Jugador("Jesús Jr", "DELANTERO", 26, 8.45, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791136/jesusjr.png"));
        lista.add(new Jugador("Jhona", "DELANTERO", 49, 5.67, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791138/jhona.jpg"));
        lista.add(new Jugador("Juan", "DELANTERO", 46, 4.33, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juan.jpg"));
        lista.add(new Jugador("Juanlu", "DELANTERO", 57, 5.96, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791139/juanlu.png"));
        lista.add(new Jugador("Pablo M.", "DELANTERO", 22, 6.68, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791142/pabloM.png"));
        lista.add(new Jugador("Pepe", "DELANTERO", 68, 6.58, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791143/pepe.jpg"));
        lista.add(new Jugador("Sebas", "DELANTERO", 34, 7.84, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791144/sebastian.png"));
        lista.add(new Jugador("Sergio", "DELANTERO", 35, 8.0, "https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791145/sergio.png"));

        for (Jugador j : lista) {
            List<Jugador> existentes = juR.findByNombreAndPosicion(j.getNombre(), j.getPosicion());

            if (existentes.isEmpty()) {
                juR.save(j);
            }
        }

        if (joR.count() == 0) {
            Jornada jornada1 = new Jornada(1, LocalDate.now(), t2026);
            joR.save(jornada1);
        }

        if (uR.findByNombre(adminUser) == null) {
            Usuario admin = new Usuario(adminUser, adminPass, 100_000_000, true);
            admin.setActivo(true);
            uR.save(admin);
        }
    }
}