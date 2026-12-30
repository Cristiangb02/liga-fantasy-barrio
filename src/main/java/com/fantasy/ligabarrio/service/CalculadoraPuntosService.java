package com.fantasy.ligabarrio.service;

import com.fantasy.ligabarrio.model.Actuacion;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Random;

@Service
public class CalculadoraPuntosService {

    private final Random random = new Random();

    public int calcularPuntos(Actuacion a) {
        if (!a.isJugado()) {
            return 0;
        }

        int puntos = 1; //+1 por jugar el partido

        if (a.isVictoria()) {
            puntos += 3;
        } else if (a.isDerrota()) {
            puntos -= 1;
        } else {
            puntos += 1; //Empate
        }

        String pos = "";
        if (a.getJugador() != null && a.getJugador().getPosicion() != null) {
            pos = a.getJugador().getPosicion().trim().toUpperCase();
        }

        switch (pos) {
            case "PORTERO":
                puntos += calcularGolesEncajados(a.getGolesEncajados(), 10, 7, 2+ random.nextInt(3), -1+ random.nextInt(2), -2, -3);
                puntos += (a.getGolesMarcados() * 10);
                puntos += (a.getAutogoles() * -4);
                break;

            case "DEFENSA":
                puntos += calcularGolesEncajados(a.getGolesEncajados(), 8, 6, 2+ random.nextInt(3), -1+ random.nextInt(2), -2, -4);
                puntos += (a.getGolesMarcados() * 6);
                puntos += (a.getAutogoles() * -6);
                break;

            case "MEDIO":
                puntos += calcularGolesEncajados(a.getGolesEncajados(), 6, 4, 2+ random.nextInt(3), -1+ random.nextInt(2), -1, -3);
                puntos += (a.getGolesMarcados() * 5);
                puntos += (a.getAutogoles() * -5);
                break;

            case "DELANTERO":
                puntos += calcularGolesEncajados(a.getGolesEncajados(), 5, 3, 2+ random.nextInt(3), 0+random.nextInt(2), -1, -2);
                puntos += (a.getGolesMarcados() * 3);
                puntos += (a.getAutogoles() * -4);
                break;

            default:
                break;
        }

        return puntos;
    }


    private int calcularGolesEncajados(int goles, int pCero, int p1a2, int p3a4, int p5a6, int p7a9, int p10Mas) {
        if (goles <= 0) {
            return pCero;
        } else if (goles <= 2) {
            return p1a2;
        } else if (goles <= 4) {
            return p3a4;
        } else if (goles <= 6) {
            return p5a6;
        } else if (goles <= 9) {
            return p7a9;
        } else {
            return p10Mas;
        }
    }
}