let pushUsuarioId = null;

function urlBase64ToUint8Array(base64String) {
    const padding = "=".repeat((4 - (base64String.length % 4)) % 4);
    const base64 = (base64String + padding).replace(/-/g, "+").replace(/_/g, "/");
    const rawData = window.atob(base64);
    const outputArray = new Uint8Array(rawData.length);
    for (let i = 0; i < rawData.length; i++) {
        outputArray[i] = rawData.charCodeAt(i);
    }
    return outputArray;
}

function esDispositivoIOS() {
    return /iphone|ipad|ipod/i.test(window.navigator.userAgent);
}

function estaInstaladaComoApp() {
    return window.matchMedia("(display-mode: standalone)").matches || window.navigator.standalone === true;
}

function actualizarBotonesPush(suscrito) {
    const btnToggle = document.getElementById("btn-toggle-push");
    const btnProbar = document.getElementById("btn-probar-push");

    if (btnToggle) {
        btnToggle.textContent = suscrito ? "🔕 Desactivar notificaciones" : "🔔 Activar notificaciones";
    }
    if (btnProbar) {
        btnProbar.style.display = suscrito ? "inline-block" : "none";
    }
}

async function inicializarPushUI(usuarioId) {
    pushUsuarioId = usuarioId;

    if (!("serviceWorker" in navigator) || !("PushManager" in window)) {
        actualizarBotonesPush(false);
        return;
    }

    try {
        const reg = await navigator.serviceWorker.register("/sw.js");
        const sub = await reg.pushManager.getSubscription();
        actualizarBotonesPush(Boolean(sub));
    } catch (e) {
        console.error("Error registrando Service Worker:", e);
    }
}

async function toggleNotificacionesPush() {
    if (!pushUsuarioId) {
        alert("❌ No se ha detectado el mánager logueado.");
        return;
    }

    if (esDispositivoIOS() && !estaInstaladaComoApp()) {
        alert("En iPhone/iPad tienes que añadir primero la web a la pantalla de inicio: pulsa Compartir → «Añadir a pantalla de inicio», ábrela desde ese icono y entonces activa los avisos.");
        return;
    }

    if (!("serviceWorker" in navigator) || !("PushManager" in window) || !("Notification" in window)) {
        alert("❌ Este navegador no soporta notificaciones push.");
        return;
    }

    try {
        await navigator.serviceWorker.register("/sw.js");
        const reg = await navigator.serviceWorker.ready;
        const existente = await reg.pushManager.getSubscription();

        if (existente) {
            await fetch("/push/desuscribir", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ endpoint: existente.endpoint })
            });
            await existente.unsubscribe();
            actualizarBotonesPush(false);
            alert("✅ Notificaciones desactivadas en este dispositivo.");
            return;
        }

        const respConfig = await fetch("/push/public-key");
        const config = await respConfig.json();

        if (!config.habilitado || !config.publicKey) {
            alert("❌ El servidor aún no tiene configuradas las claves VAPID.");
            return;
        }

        if (Notification.permission === "denied") {
            alert("❌ Las notificaciones están bloqueadas en los ajustes del navegador/móvil. Permítelas para esta web e inténtalo de nuevo.");
            return;
        }

        const permiso = await Notification.requestPermission();
        if (permiso !== "granted") {
            alert("No has concedido permiso para las notificaciones.");
            return;
        }

        const nuevaSub = await reg.pushManager.subscribe({
            userVisibleOnly: true,
            applicationServerKey: urlBase64ToUint8Array(config.publicKey)
        });

        const datosSub = nuevaSub.toJSON();
        const resp = await fetch("/push/suscribir", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                usuarioId: pushUsuarioId,
                endpoint: datosSub.endpoint,
                p256dh: datosSub.keys.p256dh,
                auth: datosSub.keys.auth
            })
        });

        const mensaje = await resp.text();
        if (resp.ok && mensaje.startsWith("✅")) {
            actualizarBotonesPush(true);
        }
        alert(mensaje);
    } catch (e) {
        console.error("Error configurando push:", e);
        alert("❌ No se pudieron activar las notificaciones: " + e.message);
    }
}

async function probarNotificacionPush() {
    if (!pushUsuarioId) {
        return;
    }
    try {
        const resp = await fetch("/push/probar/" + pushUsuarioId, { method: "POST" });
        const mensaje = await resp.text();
        alert(mensaje);
    } catch (e) {
        alert("❌ Error enviando la prueba: " + e.message);
    }
}