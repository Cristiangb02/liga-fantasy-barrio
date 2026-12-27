package com.fantasy.ligabarrio.service;

import com.fantasy.ligabarrio.model.Actuacion;
import com.fantasy.ligabarrio.model.Equipo;
import org.springframework.stereotype.Service;
import java.util.Random;

@Service
public class CalculadoraPuntosService {

    private final Random random = new Random();

    public int calcularPuntos(Actuacion a) {
        int puntos = 1; // Por jugar el partido, +1. Si no ha jugado, no suma

        if (!a.isJugado()) {
            puntos = 0;
        } else {
            String pos = a.getJugador().getPosicion().toUpperCase();

            if (a.isVictoria()) { // VICTORIA --> +2 ASEGURADOS
                puntos += 2;
                puntos += random.nextInt(4); // Extras 0, 1, 2 o 3
            } else if (a.isDerrota()) {
                puntos -= 1;
                puntos += random.nextInt(2); // 0 o +1
            } else {
                puntos += random.nextInt(2); // 0 o +1
            }

            switch (pos) {
                case "PORTERO":
                    puntos += calcularGolesEncajados(a.getGolesEncajados(), 7, 4, 0, -2);
                    puntos += (a.getGolesMarcados() * 10);
                    puntos += (a.getAutogoles() * -3);
                    break;

                case "DEFENSA":
                    puntos += calcularGolesEncajados(a.getGolesEncajados(), 5, 3, -1, -3);
                    puntos += (a.getGolesMarcados() * 6);
                    puntos += (a.getAutogoles() * -4);
                    break;

                case "MEDIO":
                    puntos += calcularGolesEncajados(a.getGolesEncajados(), 4, 3, 0, -2);
                    puntos += (a.getGolesMarcados() * 5);
                    puntos += (a.getAutogoles() * -3);
                    break;

                case "DELANTERO":
                    puntos += calcularGolesEncajados(a.getGolesEncajados(), 3, 2, 0, -1);
                    puntos += (a.getGolesMarcados() * 4);
                    puntos += (a.getAutogoles() * -3);
                    break;
            }
        }

        return puntos;
    }

    private int calcularGolesEncajados(int goles, int pCero, int pMenos3, int p3a6, int pMas6) {
        if (goles == 0) {
            return pCero;
        } else if (goles < 3) {
            return pMenos3;
        } else if (goles <= 6) {
            return p3a6;
        } else {
            return pMas6;
        }
    }
}