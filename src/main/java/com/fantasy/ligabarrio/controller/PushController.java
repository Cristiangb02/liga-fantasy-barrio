package com.fantasy.ligabarrio.controller;

import com.fantasy.ligabarrio.service.NotificacionPushService;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/push")
public class PushController {

    private final NotificacionPushService pushService;

    public PushController(NotificacionPushService pushService) {
        this.pushService = pushService;
    }

    @GetMapping("/public-key")
    public Map<String, Object> getPublicKey() {
        Map<String, Object> respuesta = new HashMap<>();
        respuesta.put("habilitado", pushService.isHabilitado());
        respuesta.put("publicKey", pushService.getPublicKey());
        return respuesta;
    }

    @PostMapping("/suscribir")
    public String suscribir(@RequestBody SuscripcionRequest datos) {
        String resultado;

        if (datos.usuarioId == null || estaVacio(datos.endpoint) || estaVacio(datos.p256dh) || estaVacio(datos.auth)) {
            resultado = "❌ Error: Datos de suscripción incompletos.";
        } else {
            pushService.guardarSuscripcion(
                    datos.usuarioId,
                    datos.endpoint.trim(),
                    datos.p256dh.trim(),
                    datos.auth.trim()
            );
            resultado = "✅ Notificaciones activadas en este dispositivo.";
        }

        return resultado;
    }

    @PostMapping("/desuscribir")
    public String desuscribir(@RequestBody Map<String, String> datos) {
        String resultado;
        String endpoint = datos.get("endpoint");

        if (estaVacio(endpoint)) {
            resultado = "❌ Error: Falta el endpoint.";
        } else {
            pushService.eliminarSuscripcion(endpoint.trim());
            resultado = "✅ Notificaciones desactivadas en este dispositivo.";
        }

        return resultado;
    }

    @PostMapping("/probar/{usuarioId}")
    public String probar(@PathVariable Long usuarioId) {
        String resultado;

        if (!pushService.isHabilitado()) {
            resultado = "❌ Las notificaciones push no están configuradas en el servidor (faltan claves VAPID).";
        } else if (!pushService.tieneSuscripciones(usuarioId)) {
            resultado = "❌ No hay ningún dispositivo suscrito para este mánager.";
        } else {
            pushService.enviarAUsuario(
                    usuarioId,
                    "⚽ Liga Fantasy Veteranos",
                    "¡Las notificaciones push funcionan de lujo!"
            );
            resultado = "✅ Notificación de prueba enviada.";
        }

        return resultado;
    }

    private boolean estaVacio(String texto) {
        return texto == null || texto.trim().isEmpty();
    }

    public static class SuscripcionRequest {
        public Long usuarioId;
        public String endpoint;
        public String p256dh;
        public String auth;
    }
}