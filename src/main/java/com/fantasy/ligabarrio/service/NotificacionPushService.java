package com.fantasy.ligabarrio.service;

import com.fantasy.ligabarrio.model.SuscripcionPush;
import com.fantasy.ligabarrio.repository.SuscripcionPushRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.apache.http.HttpResponse;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.Security;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Service
public class NotificacionPushService {

    private final SuscripcionPushRepository suscripcionRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${vapid.public.key:}")
    private String vapidPublicKey;

    @Value("${vapid.private.key:}")
    private String vapidPrivateKey;

    @Value("${vapid.subject:}")
    private String vapidSubject;

    private PushService webPush;

    public NotificacionPushService(SuscripcionPushRepository suscripcionRepository) {
        this.suscripcionRepository = suscripcionRepository;
    }

    @PostConstruct
    public void inicializar() {
        String pub = limpiar(vapidPublicKey);
        String priv = limpiar(vapidPrivateKey);
        String sub = limpiar(vapidSubject);

        if (pub.isEmpty() || priv.isEmpty() || sub.isEmpty()) {
            System.out.println("ℹ️ Web Push desactivado: faltan VAPID_PUBLIC_KEY, VAPID_PRIVATE_KEY o VAPID_SUBJECT.");
            return;
        }

        try {
            if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
                Security.addProvider(new BouncyCastleProvider());
            }
            this.webPush = new PushService(pub, priv, sub);
            System.out.println("✅ Web Push inicializado correctamente.");
        } catch (Exception e) {
            this.webPush = null;
            System.err.println("❌ Error inicializando Web Push: " + e.getMessage());
        }
    }

    public boolean isHabilitado() {
        return webPush != null;
    }

    public String getPublicKey() {
        return limpiar(vapidPublicKey);
    }

    public void guardarSuscripcion(Long usuarioId, String endpoint, String p256dh, String auth) {
        Optional<SuscripcionPush> existenteOpt = suscripcionRepository.findByEndpoint(endpoint);

        if (existenteOpt.isPresent()) {
            SuscripcionPush existente = existenteOpt.get();
            existente.setUsuarioId(usuarioId);
            existente.setP256dh(p256dh);
            existente.setAuth(auth);
            existente.setFechaCreacion(LocalDateTime.now());
            suscripcionRepository.save(existente);
        } else {
            SuscripcionPush nueva = new SuscripcionPush(usuarioId, endpoint, p256dh, auth);
            suscripcionRepository.save(nueva);
        }
    }

    public void eliminarSuscripcion(String endpoint) {
        suscripcionRepository.deleteByEndpoint(endpoint);
    }

    public boolean tieneSuscripciones(Long usuarioId) {
        return !suscripcionRepository.findByUsuarioId(usuarioId).isEmpty();
    }

    public void enviarAUsuario(Long usuarioId, String titulo, String cuerpo) {
        enviarAUsuario(usuarioId, titulo, cuerpo, "/fantasy.html");
    }

    public void enviarAUsuario(Long usuarioId, String titulo, String cuerpo, String url) {
        if (webPush == null || usuarioId == null) {
            return;
        }
        List<SuscripcionPush> suscripciones = suscripcionRepository.findByUsuarioId(usuarioId);
        despacharEnSegundoPlano(suscripciones, titulo, cuerpo, url);
    }

    public void enviarATodos(String titulo, String cuerpo) {
        enviarATodos(titulo, cuerpo, "/fantasy.html");
    }

    public void enviarATodos(String titulo, String cuerpo, String url) {
        if (webPush == null) {
            return;
        }
        List<SuscripcionPush> suscripciones = suscripcionRepository.findAll();
        despacharEnSegundoPlano(suscripciones, titulo, cuerpo, url);
    }

    private void despacharEnSegundoPlano(List<SuscripcionPush> suscripciones, String titulo, String cuerpo, String url) {
        if (suscripciones.isEmpty()) {
            return;
        }
        String payload = construirPayload(titulo, cuerpo, url);
        if (payload == null) {
            return;
        }

        CompletableFuture.runAsync(() -> {
            for (SuscripcionPush s : suscripciones) {
                enviarASuscripcion(s, payload);
            }
        });
    }

    private void enviarASuscripcion(SuscripcionPush s, String payloadJson) {
        try {
            Notification notificacion = new Notification(
                    s.getEndpoint(),
                    s.getP256dh(),
                    s.getAuth(),
                    payloadJson.getBytes(StandardCharsets.UTF_8)
            );
            HttpResponse respuesta = webPush.send(notificacion);
            int status = respuesta.getStatusLine().getStatusCode();

            if (status == 404 || status == 410) {
                suscripcionRepository.deleteByEndpoint(s.getEndpoint());
                System.out.println("🗑️ Suscripción push caducada eliminada (HTTP " + status + ").");
            } else if (status < 200 || status >= 300) {
                System.err.println("⚠️ Push rechazado con código HTTP " + status);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Error enviando notificación push: " + e.getMessage());
        }
    }

    private String construirPayload(String titulo, String cuerpo, String url) {
        String resultado = null;
        try {
            Map<String, String> datos = new HashMap<>();
            datos.put("title", titulo);
            datos.put("body", cuerpo);
            datos.put("url", url);
            resultado = objectMapper.writeValueAsString(datos);
        } catch (Exception e) {
            System.err.println("⚠️ Error serializando payload push: " + e.getMessage());
        }
        return resultado;
    }

    private String limpiar(String valor) {
        String resultado = "";
        if (valor != null) {
            resultado = valor.trim();
        }
        return resultado;
    }
}