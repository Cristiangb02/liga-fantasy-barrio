let presupuesto = parseInt(localStorage.getItem('presupuesto') || 0);
let totalPujasActivas = 0;
let listaUsuariosOnline = [];
let modalCallback = null;
let miPuestoActual = "--º";
let capitanSeleccionadoId = null;
let capitanesJornada = {};

document.getElementById('btn-modal-ok').onclick = () => { if(modalCallback) modalCallback(); };
document.getElementById('btn-modal-cancel').onclick = cerrarModal;

if (!usuarioId) window.location.href = 'login.html';

function mostrarModal(titulo, mensaje, tipo, callback) {
    document.getElementById('modal-content-wrapper').classList.remove('oculto');
    document.getElementById('modal-jugador-detalle').classList.add('oculto');
    document.getElementById('modal-titulo').innerText = titulo;
    document.getElementById('modal-mensaje').innerText = mensaje;
    document.getElementById('modal-overlay').classList.remove('oculto');

    const btnOk = document.getElementById('btn-modal-ok');
    const inputContainer = document.getElementById('modal-input-container');
    const input = document.getElementById('modal-input');
    const infoExtra = document.getElementById('modal-info-extra');

    input.value = '';
    input.oninput = null;
    input.onkeyup = null;
    inputContainer.classList.add('oculto');
    infoExtra.classList.add('oculto');
    btnOk.className = 'btn-modal btn-modal-ok';
    btnOk.classList.remove('oculto');
    btnOk.innerText = "Confirmar";

    if (tipo === 'input' || tipo === 'blindar' || tipo === 'oferta' || tipo === 'puja') {
        inputContainer.classList.remove('oculto');

        if (tipo === 'oferta' || tipo === 'puja') {
            if (tipo === 'puja') {
                input.placeholder = "Importe de tu puja";
            } else {
                input.placeholder = "Cantidad a ofrecer";
            }
            input.type = "text";
            input.onkeyup = function() {
                let val = this.value.replace(/\./g, '').replace(/\D/g, '');
                if (val === "") {
                    this.value = "";
                } else {
                    let num = parseInt(val);
                    this.value = num.toLocaleString('es-ES');
                }
            };
        } else if (tipo === 'blindar') {
            input.placeholder = "Cantidad a invertir (sin puntos)";
            input.type = "number";
            input.onkeyup = function() {
                let val = parseInt(this.value);
                if (!isNaN(val) && val > 0) {
                    infoExtra.classList.remove('oculto');
                    infoExtra.innerHTML = `<strong>Coste:</strong> ${formatoDinero.format(val)}<br><strong>Subida Cláusula:</strong> ${formatoDinero.format(val*2)}`;
                } else {
                    infoExtra.classList.add('oculto');
                }
            };
        } else {
            input.placeholder = "Escribe...";
            input.type = "text";
            input.onkeyup = null;
        }

    } else if (tipo === 'danger') {
        inputContainer.classList.remove('oculto');
        input.placeholder = "Escribe RESET para confirmar";
        btnOk.className = 'btn-modal btn-modal-danger';
    } else if (tipo === 'info') {
        btnOk.classList.add('oculto');

    } else if (tipo === 'vender') {
        btnOk.className = 'btn-modal btn-modal-danger';
        btnOk.innerText = "Vender";
    }

    modalCallback = () => {
        const valorInput = input.value;
        cerrarModal();

        if (tipo === 'confirm' || tipo === 'vender') {
            callback();
        } else if (tipo === 'input' || tipo === 'blindar' || tipo === 'danger') {
            callback(valorInput);
        } else if (tipo === 'oferta' || tipo === 'puja') {
            let valLimpio = valorInput.replace(/\./g, '');
            callback(valLimpio);
        }
    };
}

function verDetalleJugador(id, nombre, img, posicion) {
    document.getElementById('modal-overlay').classList.remove('oculto');
    document.getElementById('modal-content-wrapper').classList.add('oculto');
    const detalleDiv = document.getElementById('modal-jugador-detalle');
    detalleDiv.classList.remove('oculto');
    document.getElementById('btn-modal-ok').classList.add('oculto');
    document.getElementById('btn-modal-cancel').innerText = "Cerrar";
    let posClass = 'pos-' + posicion.toLowerCase();

    detalleDiv.innerHTML = `
        <img src="${img}" class="modal-jugador-img">
        <h3 style="margin:0; color:#1a237e;">${nombre}</h3>
        <div class="card-pos-badge ${posClass}" style="margin-top:5px;">${posicion}</div>
        <div id="media-puntos" style="font-weight:bold; margin-top:10px; color:#546e7a; font-size:1.1em;">MEDIA: Calculando...</div>

        <div id="stats-loading" style="margin-top: 15px;">Cargando historial...</div>
        <div id="stats-content" class="detalle-stats"></div>
    `;

    fetch(`/jugador/${id}/historial-puntos`).then(r=>r.json()).then(stats => {
        document.getElementById('stats-loading').style.display = 'none';
        const content = document.getElementById('stats-content');
        const divMedia = document.getElementById('media-puntos');

        if(stats.length === 0) {
            content.innerHTML = '<p>Sin puntos registrados.</p>';
            divMedia.innerText = 'MEDIA: 0.00';
        } else {
            let suma = 0;
            stats.forEach(s => suma += s.puntos);
            let media = (suma / stats.length).toFixed(2); //Dos decimales

            divMedia.innerText = `MEDIA: ${media}`;
            content.innerHTML = stats.map(s => {
                let colorClass;
                if (s.puntos > 0) {
                    colorClass = 'bg-green';
                } else if (s.puntos < 0) {
                    colorClass = 'bg-red';
                } else {
                    colorClass = 'bg-orange';
                }

                return `
                    <div class="stat-row">
                        <span>Jornada ${s.jornada}</span>
                        <span class="badge-puntos ${colorClass}">${s.puntos}</span>
                    </div>
                `;
            }).join('');
        }
    }).catch(error => {
        console.error("Error cargando el detalle del jugador: ", error);
        document.getElementById('media-puntos').innerText = 'Error al calcular';
    });
}

function cerrarModal() {
    document.getElementById('modal-overlay').classList.add('oculto');
    const input = document.getElementById('modal-input');
    if (input) {
        input.oninput = null;
    }
    modalCallback = null;
    document.getElementById('btn-modal-cancel').innerText = "Cancelar";
    document.getElementById('btn-modal-ok').classList.remove('oculto');
}

window.onload = function() {
    document.getElementById('titulo-web').innerText = localStorage.getItem('usuarioNombre');
    actualizarPresupuestoUI();

    if (esAdmin) {
        document.getElementById('tab-admin').classList.remove('oculto');
        cargarUsuariosAdmin();
        pintarSelectAdmin();
        actualizarBotonBloqueo();
        pintarSelectsAdminJugadores();
    }

    cargarTodo();
    cargarOfertas();
    cargarNoticias();
    iniciarContadorMercado();
    iniciarRelojesBlindaje();
    pingOnline();

    if (usuarioId && typeof inicializarPushUI === "function") {
        inicializarPushUI(parseInt(usuarioId, 10));
    }
};

function iniciarContadorMercado() {
    function actualizar() {
        const now = new Date();
        const minutosDia = now.getHours() * 60 + now.getMinutes(); //Para comparaciones
        const cerradoNoche = 1290; //21h*60 + 30 = 1290
        const cerradoMadrugada = 600; //10h*60 = 600
        const msgCerrado = document.getElementById('msg-mercado-cerrado');

        if (minutosDia >= cerradoNoche || minutosDia < cerradoMadrugada) {
            msgCerrado.classList.remove('oculto'); //Visible
        } else {
            msgCerrado.classList.add('oculto');
        }

        const fechaMadridStr = now.toLocaleString("en-US", {timeZone: "Europe/Madrid"});
        const nowMadrid = new Date(fechaMadridStr);
        const midnightMadrid = new Date(nowMadrid);
        midnightMadrid.setHours(24, 0, 0, 0); //Para la actualización del mercado
        const diferencia = midnightMadrid - nowMadrid; //Medido en milisegundos

        if (diferencia > 0) {
            //Fórmulas para dividir y convertir los ms en horas, min y segundos.
            const h = Math.floor((diferencia % (1000 * 60 * 60 * 24)) / (1000 * 60 * 60));
            const m = Math.floor((diferencia % (1000 * 60 * 60)) / (1000 * 60));
            const s = Math.floor((diferencia % (1000 * 60)) / 1000);

            //Convertimos los números a texto (con siempre 2 cifras mínimo)
            document.getElementById('market-countdown').innerText =
                `${h.toString().padStart(2,'0')}:${m.toString().padStart(2,'0')}:${s.toString().padStart(2,'0')}`;
        }
    }
    actualizar();
    setInterval(actualizar, 1000); //La ejecutamos cada segundo
}

function iniciarRelojesBlindaje() {
    setInterval(() => { //Para que se ejecute siempre
        document.querySelectorAll('.timer-blindaje').forEach(el => { //Todos los elementos con "timer-blindaje"
            let segs = parseInt(el.getAttribute('data-segundos'));

            if (!isNaN(segs) && segs > 0) { //Comprobamos que haya sido un número y que sea > 0
                segs--;
                el.setAttribute('data-segundos', segs);
                let d = Math.floor(segs / (3600 * 24));
                let h = Math.floor((segs % (3600 * 24)) / 3600);
                let m = Math.floor((segs % 3600) / 60);
                let s = segs % 60;
                el.innerText = `${d}d ${h}h ${m}m ${s}s`; //Escribe en la carta el tiempo calculado que queda
            } else {
                el.innerText = "Sin blindaje";
                el.style.color = "#d32f2f";
            }
        });
    }, 1000); //Cada segundo
}

function cargarTodo() {
    fetch('/jornada/actual').then(r=>r.json()).then(n => { //Petición para ver en qué jornada estamos
        document.getElementById('badge-jornada').innerText = "J-" + n;
        document.getElementById('num-jornada-alineacion').innerText = n;
    });

    fetch('/jugadores').then(r => r.json()).then(jugadores => {
        window.todosLosJugadores = jugadores;
        pintarPlantilla(jugadores);
        pintarRanking(jugadores);

        Promise.all([
            fetch(`/alineacion/${usuarioId}?t=` + new Date().getTime()).then(r => r.json()),
            fetch('/alineacion/capitanes?t=' + new Date().getTime()).then(r => r.json()).catch(() => ({}))
        ]).then(([alineados, caps]) => {
            capitanesJornada = caps || {};
            const idsAlineados = new Set(alineados.map(a => a.id));
            const miCap = capitanesJornada[String(usuarioId)];
            capitanSeleccionadoId = (miCap && miCap.capitanId && idsAlineados.has(miCap.capitanId))
                ? miCap.capitanId
                : null;
            pintarAlineacion(jugadores, idsAlineados);
            if (window.ultimosUsuarios) {
                pintarRivales(window.ultimosUsuarios);
            }
        });
    });

    //Para la lista de los jugadores libres de mercado (?t añade la hora exacta al final de la URL para que el navegador descargue los datos nuevos.)
    fetch('/mercado-diario?usuarioId=' + usuarioId + '&t=' + new Date().getTime()).then(r=>r.json()).then(mercado => {
        pintarMercado(mercado);
    });

    fetch('/usuarios').then(r=>r.json()).then(usuarios => { //Pide la lista de todos los usuarios
        window.ultimosUsuarios = usuarios;
        pintarRivales(usuarios);

        const yo = usuarios.find(u => u.id == usuarioId);

        if (!yo) {
            alert("⛔ Tu usuario ha sido eliminado o no existe.");
            logout();
            return;
        }

        if (yo) {
            presupuesto = yo.presupuesto;
            localStorage.setItem('presupuesto', presupuesto);
            actualizarPresupuestoUI();
            actualizarResumenPujas();

            let miAvatar;
            if (yo.urlImagen && yo.urlImagen !== "null") {
                miAvatar = yo.urlImagen;
            } else {
                miAvatar = '/images/avatars/user.png';
            }

            document.getElementById('dashboard-avatar').src = miAvatar;
            sessionStorage.setItem("urlImagen", miAvatar);
        }
    });

    fetch('/clasificacion').then(r=>r.json()).then(data => { //Petición de los datos de la tabla de clasificación ordenados por puntos y valor de plantilla
        const miNombre = localStorage.getItem('usuarioNombre');
        const miIndex = data.findIndex(userMap => userMap.nombre === miNombre);

        if (miIndex !== -1) {
            miPuestoActual = (miIndex + 1) + "º";
        } else {
            miPuestoActual = "--º";
        }

        let html = data.map((fila, i) => { //Transforma cada mánager en un bloque HTML
            let img;
            if (fila.urlImagen && fila.urlImagen !== "null") {
                img = fila.urlImagen;
            } else {
                img = '/images/avatars/user.png';
            }

            let puesto = i + 1;

            //Creamos el bloque HTML de la fila del mánager con puesto, imagen, nombre, puntos y valor de equipo y añade el evento para que al clicar se abra su ficha modal.
            return `
            <div class="fila-clasif" style="cursor:pointer; transition: 0.2s;" onclick="verFichaManager('${fila.nombre}', '${img}', ${puesto})" onmouseover="this.style.background='#f5f5f5'" onmouseout="this.style.background='transparent'">
                <div class="clasif-user" style="display:flex; align-items:center;">
                    <span class="pos-num" style="width:30px;">${puesto}º</span>
                    <img src="${img}" style="width:35px; height:35px; object-fit:cover; border-radius:50%; border:2px solid #ccc; margin:0 10px;">
                    <strong>${fila.nombre}</strong>
                </div>
                <div style="text-align:right;">
                    <div style="font-weight:bold; color:#1a237e;">${fila.puntos} pts</div>
                    <div style="font-size:0.85em; color:#666;">💰 ${formatoDinero.format(fila.valorPlantilla)}</div>
                </div>
            </div>`;
        }).join('');
        document.getElementById('lista-clasificacion').innerHTML = html;
    });

    cargarHistorial();
    cargarNoticias();
}

function pintarRanking(jugadores) {
    let lista = [...jugadores]; //Crea una copia exacta de la lista original con "..."
    lista.sort((a, b) => {
        if (b.puntosAcumulados !== a.puntosAcumulados) {
            return b.puntosAcumulados - a.puntosAcumulados; //Se ordena de mayor a menor.
        }
        return a.nombre.localeCompare(b.nombre); //Si hay empate, el nombre decide el desempate
    });

    let html = lista.map((j, i) => {
        let extraClass = '';
        let icon = `#${i+1}`;
        if (i === 0) {
            extraClass = 'top-1';
            icon = '🥇';
        } else if (i === 1) {
            extraClass = 'top-2';
            icon = '🥈';
        } else if (i === 2) {
            extraClass = 'top-3';
            icon = '🥉';
        }

        let img = 'https://via.placeholder.com/150';
        if (j.urlImagen && j.urlImagen.startsWith('/')) {
            img = j.urlImagen;
        } else if (j.urlImagen) {
            img = j.urlImagen;
        }

        return `
        <div class="fila-ranking ${extraClass}">
            <div class="ranking-details">
                <span class="ranking-medal">${icon}</span>
                <div class="avatar-small">
                    <img src="${img}" style="width:100%; height:100%; object-fit:cover;">
                </div>
                <div style="display:flex; flex-direction:column;">
                    <strong style="color:#1a237e;">${j.nombre}</strong>
                    <small style="opacity:0.7">${j.posicion}</small>
                </div>
            </div>
            <div class="ranking-points">${j.puntosAcumulados} pts</div>
        </div>`;
    }).join('');

    document.getElementById('lista-ranking').innerHTML = html;
}

function cargarHistorial() {
    fetch('/historial/' + usuarioId).then(r => r.json()).then(historial => {
        const div = document.getElementById('lista-historial');

        if (historial.length === 0) {
            div.innerHTML = '<p>No hay jornadas registradas.</p>';
            return;
        }

        div.innerHTML = historial.map(h => {
            let jugadoresHtml = h.jugadores.map(j => {
                let colorClass = 'text-orange';
                if (j.puntos > 0) {
                    colorClass = 'text-green';
                } else if (j.puntos < 0) {
                    colorClass = 'text-red';
                }

                const esCap = Boolean(j.esCapitan);
                const claseCap = esCap ? 'player-mini-capitan' : '';
                const badgeCap = esCap ? '<span class="mini-cap-badge" title="Capitán ×2">C</span>' : '';
                const textoMult = (esCap && typeof j.puntosBase === 'number')
                    ? `<small class="mini-cap-mult">(${j.puntosBase}×2)</small>`
                    : '';

                return `
                <div class="player-mini ${claseCap}">
                    <div style="display:flex; justify-content:space-between; align-items:center; gap:4px;">
                        <strong>${j.nombre}${badgeCap}</strong>
                        <span class="mini-puntos ${colorClass}">${j.puntos}${textoMult}</span>
                    </div>
                    <span class="mini-pos">${j.posicion}</span>
                </div>`;
            }).join('');

            return `
            <div class="historial-card">
                <div class="historial-header">
                    <span>Jornada ${h.jornadaNumero}</span>
                    <span class="historial-badge">${h.puntosTotal} pts</span>
                </div>
                <div class="historial-body">
                    ${jugadoresHtml || '<small>Sin jugadores alineados</small>'}
                </div>
            </div>`;
        }).join('');
    });
}

function cargarNoticias() {
    fetch('/noticias').then(r=>r.json()).then(noticias => {
        let html = noticias.map(n => {
            let extraClass = '';

            if (n.mensaje.includes("CLAUSULAZO") || n.mensaje.includes("ADMIN")) {
                extraClass = 'noticia-robo';
            }

            return `<div class="noticia-item ${extraClass}"><span class="noticia-fecha">${n.fechaBonita}</span><span class="noticia-texto">${n.mensaje}</span></div>`;
        }).join('');

        const container = document.getElementById('lista-noticias');

        if (container.innerHTML !== html) {
            container.innerHTML = html || '<p>No hay noticias.</p>';
        }
    });

    fetch('/premios-pendientes/' + usuarioId).then(r=>r.json()).then(premios => {
        const zonaPremios = document.getElementById('zona-premios');

        if (premios.length > 0) {
            let htmlPremios = premios.map(p => {
                let htmlMvp = '';
                let claseExtra = '';

                if (p.tieneMvp) {
                    claseExtra = 'border: 2px solid #ffd700; background: #fffde7;';
                    htmlMvp = `<div style="background:#ffd700; color:#333; padding:5px; border-radius:4px; margin-top:5px; font-size:0.9em; text-align:center;">
                                  <strong>🏆 ¡BONUS MVP!</strong><br>
                                  Tenías a ${p.nombreMvp}<br>
                                  <span style="font-weight:900;">+${p.bonusFmt}</span>
                               </div>`;
                }

                return `
                <div class="bloque-premios" style="${claseExtra}">
                    <div>
                        <strong>🏁 JORNADA ${p.jornada}</strong><br>
                        Has ganado: ${p.puntos} pts
                        ${htmlMvp}
                    </div>
                    <button class="btn-reclamar" onclick="reclamar(${p.idEquipo})">Reclamar ${p.dineroFmt}</button>
                </div>
            `;
            }).join('');
            zonaPremios.innerHTML = htmlPremios;
        } else {
            zonaPremios.innerHTML = '';
        }
    });
}

function reclamar(idEquipo) {
    post(`/reclamar-premio/${idEquipo}`, {});
}

function cargarUsuariosAdmin() {
    fetch('/admin/usuarios-gestion').then(r => r.json()).then(usuarios => {
        document.getElementById('admin-lista-usuarios').innerHTML = usuarios.map(u => {
            let adminTexto = "";

            if (u.esAdmin) {
                adminTexto = "(ADMIN)";
            }

            let btnEliminar = "";

            if (!u.esAdmin || u.nombre === 'Cristian') {
                btnEliminar = `<button class="btn-delete-user" onclick="expulsarUsuario(${u.id}, '${u.nombre}')">Expulsar</button>`;
            }

            return `
            <div class="user-row">
                <div style="overflow:hidden; text-overflow:ellipsis;">
                    <strong>${u.nombre}</strong> ${adminTexto}<br>
                    <small style="color:#666;">Pass: ${u.password}</small>
                </div>
                <div style="flex-shrink:0;">
                    <button class="btn-edit-user" onclick="editarUsuario(${u.id}, '${u.nombre}')">✏️</button>
                    ${btnEliminar}
                </div>
            </div>
            `;
        }).join('');

        const selectPuntos = document.getElementById('admin-usuario-puntos');
        if (selectPuntos) {
            selectPuntos.innerHTML = usuarios.map(u => `<option value="${u.id}">${u.nombre}</option>`).join('');
        }

        const selectSaldo = document.getElementById('admin-usuario-saldo');
        if (selectSaldo) {
            selectSaldo.innerHTML = `<option value="0">🌍 TODOS LOS MÁNAGERS</option>` + usuarios.map(u => `<option value="${u.id}">${u.nombre}</option>`).join('');
        }

        const selectAvatar = document.getElementById('admin-usuario-avatar');
        if (selectAvatar) {
            selectAvatar.innerHTML = usuarios.map(u => `<option value="${u.id}">${u.nombre}</option>`).join('');
        }
    });

    fetch('/admin/pendientes').then(r => r.json()).then(pendientes => {
        const div = document.getElementById('admin-lista-pendientes');

        if(pendientes.length === 0) {
            div.innerHTML = '<small>No hay solicitudes.</small>';
        } else {
            div.innerHTML = pendientes.map(u => `
                <div class="solicitud-row">
                    <strong>${u.nombre}</strong>
                    <div>
                        <button class="btn-aprobar" onclick="gestionarUsuario(${u.id}, 'aprobar')">✅</button>
                        <button class="btn-rechazar" onclick="gestionarUsuario(${u.id}, 'rechazar')">❌</button>
                    </div>
                </div>
            `).join('');
        }
    });
}

function gestionarUsuario(id, accion) {
    let metodo = 'DELETE';

    if (accion === 'aprobar') {
        metodo = 'POST';
    }

    fetch(`/admin/${accion}/${id}`, { method: metodo })
    .then(r => r.text())
    .then(msg => {
        mostrarModal("Gestión", msg, 'confirm', () => cargarUsuariosAdmin());
    });
}

function crearCarta(j, tipo, alineado = false, esCapitan = false) {
    let img = 'https://via.placeholder.com/150';
    let precio = formatoDinero.format(j.valor);
    let clausula = formatoDinero.format(j.clausula);
    let contenido = '';
    let extraClass = '';
    let checked = '';
    let overlay = '';
    let badgePujas = '';
    let colorTriangulo = 'triangle-pos';
    let posClass = 'pos-' + j.posicion.toLowerCase();

    //Variables para el estado
    let iconoEstado = '✅';
    let colorEstado = '#2e7d32';
    let textoEstado = 'DISPONIBLE';
    let badgeEstado;
    let accionDetalle;
    let contenidoSuperior = "";
    let contenidoInferior = "";

    if (j.urlImagen && j.urlImagen.startsWith('/')) {
        img = j.urlImagen;
    } else if (j.urlImagen) {
        img = j.urlImagen;
    }

    accionDetalle = `onclick="verDetalleJugador(${j.id}, '${j.nombre}', '${img}', '${j.posicion}')"`;

    if (alineado) {
        extraClass = 'alineado';
        checked = 'checked';
    }

    if (esCapitan && (tipo === 'alinear' || tipo === 'robar')) {
        extraClass = (extraClass ? extraClass + ' ' : '') + 'es-capitan';
    }

    if (j.blindado) {
        if (tipo === 'robar') {
            overlay = `<div class="blindado-overlay">
                            <div class="candado-icon">🔒</div>
                            <div class="timer-blindaje" data-segundos="${j.segundosBlindaje}">Calculando...</div>
                       </div>`;
        }
    }

    if (j.puntosAcumulados < 0) {
        colorTriangulo = 'triangle-neg';
    } else if (j.puntosAcumulados === 0) {
        colorTriangulo = 'triangle-neu';
    }

    //Insignia de número de pujas en el mercado
    if (tipo === 'fichar' && j.numPujas && j.numPujas > 0) {
        let claseCalor = 'pujas-1';
        let iconoPuja = '🔨';
        let textoPuja = 'puja';

        if (j.numPujas === 2) {
            claseCalor = 'pujas-2';
            iconoPuja = '🔥';
            textoPuja = 'pujas';
        } else if (j.numPujas >= 3) {
            claseCalor = 'pujas-caliente';
            iconoPuja = '🔥';
            textoPuja = 'pujas';
        }

        badgePujas = `<div class="pujas-badge ${claseCalor}">
                        <span>${iconoPuja}</span>
                        <span class="pujas-count">${j.numPujas}</span>
                        <span>${textoPuja}</span>
                      </div>`;
    }

    //Botones según la pestaña
    if (tipo === 'alinear') {
        const claseCapBtn = esCapitan ? 'btn-capitan activo' : (alineado ? 'btn-capitan' : 'btn-capitan deshabilitado');
        const tituloCap = esCapitan ? 'Quitar capitanía' : 'Hacer capitán (×2)';
        contenido = `<div class="alineacion-overlay">
            <button type="button" class="${claseCapBtn}" onclick="seleccionarCapitan(${j.id})" title="${tituloCap}">C</button>
            <input type="checkbox" class="check-alinear" value="${j.id}" ${checked} onclick="actualizarContador(this)">
        </div>`;
    } else if (tipo === 'fichar') {
        if (j.miPuja && j.miPuja > 0) {
            contenido = `
                <div class="card-coste">Valor base: ${precio}</div>
                <div class="mi-puja-tag">Tu puja: ${formatoDinero.format(j.miPuja)}</div>
                <div style="display:flex; gap:5px; width:100%; margin-top:auto;">
                    <button class="btn-card btn-pujar-editar" style="flex:1;" onclick="abrirModalPuja(${j.id}, '${j.nombre}', ${j.valor}, ${j.miPuja})">✏️ Editar</button>
                    <button class="btn-card btn-pujar-eliminar" style="flex:0 0 38px;" onclick="eliminarPuja(${j.id}, '${j.nombre}', ${j.miPuja})" title="Eliminar puja">🗑️</button>
                </div>`;
        } else {
            contenido = `
                <button class="btn-card btn-pujar" onclick="abrirModalPuja(${j.id}, '${j.nombre}', ${j.valor}, 0)">Pujar (${precio})</button>`;
        }
    } else if (tipo === 'robar') {
        let btnRobar = `<button class="btn-card btn-robar" onclick="robar(${j.id}, ${j.clausula})">Fichar: ${clausula}</button>`;
        let btnOferta = `<button class="btn-card btn-ofertar" onclick="hacerOferta(${j.id}, '${j.nombre}')">Hacer oferta</button>`;

        if (j.blindado) {
            btnRobar = '';
        }

        contenido = `
            <div class="card-coste" style="margin-bottom:5px;">Valor: ${precio}</div>
            ${btnRobar}
            ${btnOferta}
        `;
    } else if (tipo === 'gestion') {
        let htmlBlindaje = '';

        if (j.blindado) {
            htmlBlindaje = `<div class="timer-blindaje timer-mini" data-segundos="${j.segundosBlindaje}">⏳ Calculando...</div>`;
        }

        contenido = `
            <div class="card-coste">Valor de mercado: ${precio}</div>
            <div class="card-clausula">Cláusula 🔒: ${clausula}</div>
            ${htmlBlindaje}
            <div style="display:flex; gap:5px; margin-top:auto; width:100%;">
                <button class="btn-card btn-vender" style="flex:1;" onclick="vender(${j.id}, ${j.valor}, ${j.clausula})">Vender</button>
                <button class="btn-card btn-blindar" style="flex:1;" onclick="blindar(${j.id})">Subir cláusula 🔒</button>
            </div>`;
    }

    //Estado de lesión/disponibilidad
    if (j.estado) {
        textoEstado = j.estado;
    }

    if (textoEstado === 'DUDOSO') {
        iconoEstado = '⚠️';
        colorEstado = '#f57c00';
    } else if (textoEstado === 'LESIONADO') {
        iconoEstado = '🚑';
        colorEstado = '#d32f2f';
    } else if (textoEstado === 'NO DISPONIBLE' || textoEstado === 'NO-DISPONIBLE') {
        iconoEstado = '❌';
        colorEstado = '#c62828';
    }

    badgeEstado = `<div style="font-size: 0.75em; font-weight: 900; color: ${colorEstado}; margin-top: 4px;">${iconoEstado} ${textoEstado}</div>`;

    if (tipo === 'alinear') {
        contenidoSuperior = contenido;
    }

    if (tipo !== 'alinear') {
        contenidoInferior = contenido;
    }

    let overlayCapitan = '';
    if (tipo === 'alinear') {
        overlayCapitan = `<div class="capitan-chip ${esCapitan ? '' : 'oculto'}">👑 ×2 PTS</div>`;
    } else if (tipo === 'robar' && esCapitan) {
        overlayCapitan = `<div class="capitan-armband-rival" title="Capitán del rival (×2)">C</div><div class="capitan-chip">👑 CAP ×2</div>`;
    }

    //HTML de la carta ya montada
    return `<div class="card ${extraClass}" id="card-${j.id}">
        <div class="puntos-triangle ${colorTriangulo}"></div>
        <div class="puntos-val">${j.puntosAcumulados}</div>
        ${contenidoSuperior}
        <div class="card-img-container" ${accionDetalle}><img src="${img}" class="card-img">${badgePujas}${overlay}${overlayCapitan}</div>
        <div class="card-body">
            <div ${accionDetalle}>
                <div class="card-name">${j.nombre}</div>
                <div class="card-pos-badge ${posClass}">${j.posicion}</div>
                ${badgeEstado}
            </div>
            ${contenidoInferior}
        </div>
    </div>`;
}

function pintarPlantilla(jugadores) {
    document.getElementById('grid-mi-plantilla').innerHTML = jugadores.filter(j => j.propietario && j.propietario.id == usuarioId).map(j => crearCarta(j, 'gestion')).join('') || '<p>Sin jugadores.</p>';
}

function pintarAlineacion(jugadores, idsAlineados) {
    const misJugadores = jugadores.filter(j => j.propietario && j.propietario.id == usuarioId);

    // Orden: primero el capitán, luego los alineados y por último el banquillo
    misJugadores.sort((a, b) => {
        const pesoA = (a.id === capitanSeleccionadoId) ? 2 : (idsAlineados.has(a.id) ? 1 : 0);
        const pesoB = (b.id === capitanSeleccionadoId) ? 2 : (idsAlineados.has(b.id) ? 1 : 0);
        return pesoB - pesoA;
    });

    document.getElementById('grid-alineacion').innerHTML = misJugadores.map(j => {
        const estaAlineado = idsAlineados.has(j.id);
        const esCap = estaAlineado && j.id === capitanSeleccionadoId;
        return crearCarta(j, 'alinear', estaAlineado, esCap);
    }).join('') || '<p>Sin jugadores.</p>';

    actualizarContador();
}

function pintarMercado(jugadores) {
    document.getElementById('grid-mercado').innerHTML = jugadores.map(j => crearCarta(j, 'fichar')).join('') || '<p>Mercado cerrado o vacío.</p>';
}

function pintarRivales(usuarios) {
    document.getElementById('lista-rivales').innerHTML = usuarios
        .filter(u => u.id != usuarioId)
        .map(u => {
            const capInfo = capitanesJornada[String(u.id)];
            const pillCap = (capInfo && capInfo.capitanNombre)
                ? `<span class="rival-cap-pill">👑 ${capInfo.capitanNombre}</span>`
                : '';
            return `<div style="background:white; padding:15px; border-radius:8px; cursor:pointer; font-weight:bold; display:flex; justify-content:space-between; align-items:center;" onclick="espiar(${u.id}, '${u.nombre}')">
                <div style="display:flex; align-items:center; flex-wrap:wrap; gap:4px;"><span>⚽ ${u.nombre}</span>${pillCap}</div>
                <span>🔍</span>
            </div>`;
        }).join('');
}

function espiar(id, nombre) {
    document.querySelectorAll('.seccion').forEach(s => s.classList.add('oculto'));
    const seccionEspia = document.getElementById('sec-detalle-rival');
    seccionEspia.classList.remove('oculto');

    const capInfo = capitanesJornada[String(id)];
    const capIdRival = capInfo ? capInfo.capitanId : null;

    const bannerCap = document.getElementById('info-capitan-rival');
    if (bannerCap) {
        if (capInfo && capInfo.capitanNombre) {
            bannerCap.innerHTML = `👑 Capitán actual: <strong>${capInfo.capitanNombre}</strong> (puntúa ×2)`;
            bannerCap.classList.remove('oculto');
        } else {
            bannerCap.classList.add('oculto');
        }
    }

    document.getElementById('titulo-espia').innerText = "Equipo de " + nombre;
    document.getElementById('grid-rival').innerHTML = window.todosLosJugadores
        .filter(j => j.propietario && j.propietario.id == id)
        .map(j => crearCarta(j, 'robar', false, j.id === capIdRival))
        .join('') || '<p>Sin jugadores.</p>';
}

function actualizarContador(checkbox) {
    if (checkbox) {
        const idJug = parseInt(checkbox.value, 10);
        const card = document.querySelector(`#grid-alineacion #card-${idJug}`);
        if (card) {
            if (checkbox.checked) {
                card.classList.add('alineado');
            } else {
                card.classList.remove('alineado');
                if (capitanSeleccionadoId === idJug) {
                    capitanSeleccionadoId = null;
                }
            }
        }
    }

    const total = document.querySelectorAll('#grid-alineacion .check-alinear:checked').length;
    document.getElementById('contador-alineados').innerText = total;
    refrescarUICapitan();
}

function seleccionarCapitan(idJugador) {
    const idNum = parseInt(idJugador, 10);
    const checkbox = document.querySelector(`#grid-alineacion .check-alinear[value="${idNum}"]`);
    if (!checkbox) return;

    // Si pulsan la C en un jugador no alineado, lo mete en el 7 automáticamente si hay hueco
    if (!checkbox.checked) {
        const yaAlineados = document.querySelectorAll('#grid-alineacion .check-alinear:checked').length;
        if (yaAlineados >= 7) {
            mostrarModal("Alineación completa", "Ya tienes 7 jugadores alineados. Desmarca uno primero para poner a este de capitán.", 'confirm', () => {});
            return;
        }
        checkbox.checked = true;
        const card = document.querySelector(`#grid-alineacion #card-${idNum}`);
        if (card) card.classList.add('alineado');
        document.getElementById('contador-alineados').innerText = yaAlineados + 1;
    }

    capitanSeleccionadoId = (capitanSeleccionadoId === idNum) ? null : idNum;
    refrescarUICapitan();
}

function refrescarUICapitan() {
    document.querySelectorAll('#grid-alineacion .card').forEach(card => {
        const idCard = parseInt(card.id.replace('card-', ''), 10);
        const checkbox = card.querySelector('.check-alinear');
        const btnCap = card.querySelector('.btn-capitan');
        const chipCap = card.querySelector('.capitan-chip');
        const estaAlineado = checkbox && checkbox.checked;
        const esCap = (capitanSeleccionadoId !== null && idCard === capitanSeleccionadoId && estaAlineado);

        card.classList.toggle('es-capitan', esCap);

        if (btnCap) {
            btnCap.classList.toggle('activo', esCap);
            btnCap.classList.toggle('deshabilitado', !estaAlineado);
            btnCap.title = esCap ? 'Quitar capitanía' : 'Hacer capitán (×2)';
        }
        if (chipCap) {
            chipCap.classList.toggle('oculto', !esCap);
        }
    });

    actualizarBadgeCapitanHeader();
}

function actualizarBadgeCapitanHeader() {
    const badge = document.getElementById('badge-capitan-alineacion');
    if (!badge) return;

    if (capitanSeleccionadoId !== null) {
        const jug = (window.todosLosJugadores || []).find(j => j.id === capitanSeleccionadoId);
        const nombreCap = jug ? jug.nombre : 'Elegido';
        badge.textContent = `👑 Cap: ${nombreCap} (×2)`;
        badge.classList.remove('sin-capitan');
    } else {
        badge.textContent = '👑 Sin capitán';
        badge.classList.add('sin-capitan');
    }
}

function guardarAlineacion() {
    const ids = Array.from(document.querySelectorAll('#grid-alineacion .check-alinear:checked'))
        .map(cb => parseInt(cb.value, 10));

    if (ids.length > 7) {
        mostrarModal("Alineación", "Máximo 7 jugadores.", 'confirm', () => {});
        return;
    }

    if (capitanSeleccionadoId !== null && !ids.includes(capitanSeleccionadoId)) {
        capitanSeleccionadoId = null;
        refrescarUICapitan();
    }

    if (ids.length > 0 && capitanSeleccionadoId === null) {
        mostrarModal(
            "⚠️ ¿Guardar sin capitán?",
            "No has elegido capitán en tu alineación.\n\nRecuerda que el capitán puntúa el DOBLE (×2), tanto en positivo como en negativo.\n\n¿Seguro que quieres guardar sin capitán?",
            'confirm',
            () => ejecutarGuardadoAlineacion(ids, null)
        );
    } else {
        ejecutarGuardadoAlineacion(ids, capitanSeleccionadoId);
    }
}

function ejecutarGuardadoAlineacion(ids, capId) {
    const btn = document.querySelector('.btn-action-big');
    if (btn) {
        btn.disabled = true;
        btn.innerText = "GUARDANDO...";
    }

    fetch(`/alinear/${usuarioId}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ idsJugadores: ids, capitanId: capId })
    })
    .then(r => r.text())
    .then(msg => {
        let titulo = "✅ Éxito";
        if (msg.includes("❌") || msg.includes("⛔")) {
            titulo = "Info";
        }
        mostrarModal(titulo, msg, 'confirm', () => {
            cargarTodo();
        });
    })
    .catch(() => {
        mostrarModal("Error", "No se pudo guardar la alineación.", 'confirm', () => {});
    })
    .finally(() => {
        if (btn) {
            btn.disabled = false;
            btn.innerText = "💾 GUARDAR ALINEACIÓN";
        }
    });
}

function actualizarResumenPujas() {
    fetch('/pujas/resumen/' + usuarioId + '?t=' + new Date().getTime())
        .then(function(r) {
            return r.json();
        })
        .then(function(data) {
            let total = 0;
            if (data && data.totalPujas > 0) {
                total = data.totalPujas;
            }
            totalPujasActivas = total;

            const el = document.getElementById('saldo-pujas-pendientes');
            if (el) {
                if (totalPujasActivas > 0) {
                    el.textContent = '-' + formatoDinero.format(totalPujasActivas);
                    el.title = 'Total comprometido en tus pujas activas (se cobra solo si ganas a las 0:00h)';
                    el.classList.remove('oculto');
                } else {
                    el.textContent = '';
                    el.classList.add('oculto');
                }
            }
        })
        .catch(function(err) {
            console.error("Error cargando resumen de pujas:", err);
        });
}

function parsearImportePuja(texto) {
    let resultado = 0;
    if (texto) {
        const limpio = String(texto).replace(/\./g, '').replace(/\D/g, '');
        if (limpio !== '') {
            resultado = parseInt(limpio, 10);
        }
    }
    return resultado;
}

function enviarPujaAlServidor(datos) {
    fetch('/pujas/pujar', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(datos)
    })
        .then(function(r) {
            return r.text();
        })
        .then(function(msg) {
            let titulo = "✅ Éxito";
            if (msg.includes("❌") || msg.includes("⛔")) {
                titulo = "Info";
            }
            cargarTodo();
            mostrarModal(titulo, msg, 'confirm', function() {});
        })
        .catch(function(err) {
            console.error("Error enviando la puja:", err);
            mostrarModal("Error", "No se pudo comunicar con el servidor al enviar la puja.", 'confirm', function() {});
        });
}

function abrirModalPuja(idJugador, nombreJugador, valorBase, pujaActual) {
    let titulo = "Pujar por " + nombreJugador;
    let mensaje = "Introduce tu puja (se cobra solo si ganas a las 0:00h).";
    let editando = false;

    if (pujaActual && pujaActual > 0) {
        titulo = "Editar puja por " + nombreJugador;
        mensaje = "Modifica el importe de tu puja activa.";
        editando = true;
    }

    let otrosCompromisos = totalPujasActivas;
    if (editando) {
        otrosCompromisos = totalPujasActivas - pujaActual;
    }
    if (otrosCompromisos < 0) {
        otrosCompromisos = 0;
    }

    mostrarModal(titulo, mensaje, 'puja', function(cantLimpia) {
        const inputReset = document.getElementById('modal-input');
        if (inputReset) {
            inputReset.oninput = null;
        }

        const cantidad = parsearImportePuja(cantLimpia);

        if (isNaN(cantidad) || cantidad <= 0) {
            mostrarModal("⛔ Error", "Debes introducir una cantidad válida.", 'confirm', function() {});
        } else if (cantidad < valorBase) {
            mostrarModal("⛔ Puja demasiado baja", "No puedes pujar por menos del valor base: " + formatoDinero.format(valorBase) + ".", 'confirm', function() {});
        } else {
            const datos = { idJugador: idJugador, idUsuario: parseInt(usuarioId, 10), cantidad: cantidad };
            const nuevoTotalPujas = otrosCompromisos + cantidad;
            const saldoSoloEsta = presupuesto - cantidad;
            const saldoSiGanaTodo = presupuesto - nuevoTotalPujas;

            if (saldoSiGanaTodo < 0) {
                let textoAviso = "";
                if (saldoSoloEsta < 0) {
                    textoAviso = "Si ganas solo esta puja ya te quedarías en " + formatoDinero.format(saldoSoloEsta) + ".";
                } else {
                    textoAviso = "Con esta puja sola no entras en negativo (" + formatoDinero.format(saldoSoloEsta) + "), pero sumada al resto de tus pujas activas (" + formatoDinero.format(otrosCompromisos) + ") podrías quedar en " + formatoDinero.format(saldoSiGanaTodo) + ".";
                }
                textoAviso = textoAviso + " Recuerda: si terminas una jornada en negativo, NO puntuarás en esa jornada. ¿Confirmas la puja igualmente?";

                mostrarModal("⚠️ Posible saldo negativo", textoAviso, 'confirm', function() {
                    enviarPujaAlServidor(datos);
                });
            } else {
                enviarPujaAlServidor(datos);
            }
        }
    });

    const input = document.getElementById('modal-input');
    const infoExtra = document.getElementById('modal-info-extra');

    if (editando) {
        input.value = pujaActual.toLocaleString('es-ES');
    } else {
        input.value = valorBase.toLocaleString('es-ES');
    }

    const actualizarVistaSaldo = function() {
        const importeIntroducido = parsearImportePuja(input.value);
        const totalConEsta = otrosCompromisos + importeIntroducido;
        const saldoRestante = presupuesto - totalConEsta;

        let html = "<strong>Valor base mínimo:</strong> " + formatoDinero.format(valorBase);
        if (editando) {
            html = html + "<br><strong>Tu puja actual:</strong> " + formatoDinero.format(pujaActual);
        }
        html = html + "<br><strong>Saldo actual:</strong> " + formatoDinero.format(presupuesto);
        html = html + "<br><strong>Total en pujas si confirmas:</strong> <span style='color:#c62828; font-weight:700;'>-" + formatoDinero.format(totalConEsta) + "</span>";

        if (saldoRestante < 0) {
            html = html + "<span class='aviso-negativo'>⚠️ Saldo si ganas todas: " + formatoDinero.format(saldoRestante) + ". Si terminas una jornada en negativo, NO puntuarás.</span>";
        } else {
            html = html + "<br><strong>Saldo si ganas todas:</strong> <span style='color:#2e7d32; font-weight:700;'>" + formatoDinero.format(saldoRestante) + "</span>";
        }

        infoExtra.innerHTML = html;
    };

    input.oninput = actualizarVistaSaldo;
    actualizarVistaSaldo();
    infoExtra.classList.remove('oculto');
}

function eliminarPuja(idJugador, nombreJugador, pujaActual) {
    mostrarModal(
        "Eliminar Puja",
        "¿Seguro que quieres retirar tu puja de " + formatoDinero.format(pujaActual) + " por " + nombreJugador + "? Como solo se cobra al ganar a las 0:00h, tu saldo original no cambiará, pero bajará el total en rojo.",
        'confirm',
        function() {
            fetch(`/pujas/${idJugador}/${usuarioId}`, { method: 'DELETE' })
                .then(function(r) {
                    return r.text();
                })
                .then(function(msg) {
                    let titulo = "✅ Éxito";
                    if (msg.includes("❌") || msg.includes("⛔")) {
                        titulo = "Info";
                    }
                    cargarTodo();
                    mostrarModal(titulo, msg, 'confirm', function() {});
                })
                .catch(function(err) {
                    console.error("Error eliminando la puja:", err);
                    mostrarModal("Error", "No se pudo eliminar la puja.", 'confirm', function() {});
                });
        }
    );
}

function robar(id, p) { //idJugador y precio p
    mostrarModal("Fichar por Cláusula", `¿Pagar cláusula de ${formatoDinero.format(p)}?`, 'confirm', () => post(`/mercado/robar/${id}/${usuarioId}`, {}, p));
}

function vender(id, valor, clausula) {
    let ingreso = valor;

    mostrarModal("Vender al Mercado", `⚠️ ATENCIÓN: Al vender al mercado SOLO recuperas el valor de mercado actual del jugador. Se perderá todo el dinero que hayas invertido en subir su cláusula.\n\n💰 Recibirás: ${formatoDinero.format(ingreso)}\n\n¿Confirmar venta?`,
        'vender', () => post(`/mercado/vender/${id}/${usuarioId}`, {}, -ingreso));
}

function blindar(id) {
    mostrarModal("Subir Cláusula 🔒", "Introduce cantidad a invertir.", 'blindar', (cant) => {
        let valor = parseInt(cant);

        if (!isNaN(valor) && valor > 0) {
            post(`/jugador/subir-clausula/${id}/${valor}`, {}, valor);
        } else {
            mostrarModal("⛔ Error", "Debes introducir un número válido.", 'confirm', ()=>{});
        }
    });
}

function hacerOferta(idJugador, nombreJugador) {
    mostrarModal("Oferta por " + nombreJugador, "Introduce cantidad:", 'oferta', (cant) => {

        if(cant > 0) {
            const data = { idJugador: idJugador, idComprador: usuarioId, cantidad: cant };
            post('/ofertas/crear', data);
        }
    });
}

function cargarOfertas() {
    fetch(`/ofertas/mis-ofertas/${usuarioId}`).then(r=>r.json()).then(data => {

        const divRecibidas = document.getElementById('lista-ofertas-recibidas');
        const divEnviadas = document.getElementById('lista-ofertas-enviadas');
        const tabButton = document.getElementById('tab-ofertas');
        const notifBadge = document.getElementById('notif-ofertas');

        if (data.recibidas.length > 0) {
            tabButton.classList.add('notif-active');
        } else {
            tabButton.classList.remove('notif-active');
        }

        if(data.recibidas.length === 0) {
            divRecibidas.innerHTML = '<p style="font-size:0.9em; color:#888;">No tienes ofertas pendientes.</p>';
        } else {
            divRecibidas.innerHTML = data.recibidas.map(o => `
                <div class="oferta-item">
                    <div class="oferta-info">
                        <strong>${o.comprador}</strong> quiere a <strong>${o.jugador}</strong><br>
                        Oferta: <span style="color:#2e7d32; font-weight:bold;">${o.cantidadFmt}</span>
                    </div>
                    <div>
                        <button class="btn-oferta-ok" onclick="responderOferta(${o.id}, 'aceptar')">✔</button>
                        <button class="btn-oferta-ko" onclick="responderOferta(${o.id}, 'rechazar')">✖</button>
                    </div>
                </div>
            `).join('');
        }

        if(data.enviadas.length === 0) {
            divEnviadas.innerHTML = '<p style="font-size:0.9em; color:#888;">No has hecho ofertas.</p>';
        } else {
            divEnviadas.innerHTML = data.enviadas.map(o => `
                <div class="oferta-item enviada">
                    <div class="oferta-info">
                        Quieres a <strong>${o.jugador}</strong> (de ${o.vendedor})<br>
                        Tu oferta: <span style="color:#0277bd; font-weight:bold;">${o.cantidadFmt}</span>
                    </div>
                    <div style="font-size:0.8em; color:#666; font-style:italic;">Pendiente...</div>
                </div>
            `).join('');
        }
    });
}

function responderOferta(idOferta, accion) {
    post(`/ofertas/responder/${idOferta}/${accion}`, {});
}

function expulsarUsuario(id, nombre) {
    mostrarModal("Expulsar", `¿Echar a ${nombre}?`, 'confirm', () => {
        fetch(`/admin/eliminar-usuario/${id}`, { method: 'DELETE' }).then(r=>r.text()).then(msg => {
            mostrarModal("Info", msg, 'confirm', ()=>{ cargarUsuariosAdmin(); cargarTodo(); });
        });
    });
}

function resetearLiga() {
    mostrarModal("⚠️ PELIGRO: RESET", "Escribe RESET para borrar todo:", 'danger', (t) => {

        if(t==="RESET") {
            fetch('/admin/reset-liga', { method: 'POST' }).then(r => r.text()).then(msg => {
                mostrarModal("Info", msg, 'confirm', () => { location.reload(); });
            });
        } else {
            mostrarModal("Error","Código mal.",'confirm',()=>{});
        }
    });
}

function editarUsuario(id, nombreActual) {
    mostrarModal("Cambiar Nombre", "Introduce el nuevo nombre para " + nombreActual + ":", 'input', (nuevoNombre) => {
        if (nuevoNombre && nuevoNombre.trim() !== "") {
            post(`/admin/editar-usuario/${id}`, { nombre: nuevoNombre.trim() });
            setTimeout(cargarUsuariosAdmin, 1000);
        }
    });
}

function post(url, data, coste = 0) {
    fetch(url, { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify(data) })
    .then(r => r.text()).then(msg => {

        let titulo = "✅ Éxito";
        if (msg.includes("❌") || msg.includes("⛔")) {
            titulo = "Info";
        }

        mostrarModal(titulo, msg, 'confirm', () => {

            if(!msg.includes("❌") && !msg.includes("⛔")) {

                if(coste !== 0) {
                    presupuesto = presupuesto - coste;
                    localStorage.setItem('presupuesto', presupuesto);
                    actualizarPresupuestoUI();
                }

                if (presupuesto < 0) {
                    mostrarModal("⚠️ AVISO DE SALDO", "Estás en números rojos\n\nAsegúrate de tener saldo positivo antes de que empiece la siguiente jornada para poder puntuar.", "confirm", ()=>{});
                }
                cargarTodo();
                cargarOfertas();
                if(esAdmin) {
                    cargarUsuariosAdmin();
                }
            }
        });
    });
}

function pintarSelectAdmin() {
    fetch('/admin/jugadores-pendientes').then(r=>r.json()).then(jugadores => {
        const select = document.getElementById('admin-jugador');

        if (jugadores.length === 0) {
            select.innerHTML = '<option>Todos puntuados</option>';
        } else {
            select.innerHTML = jugadores.map(j => `<option value="${j.id}">${j.nombre} (${j.posicion})</option>`).join('');
        }
    });
    cargarJugadoresPuntuados();
}

function cargarJugadoresPuntuados() {
    fetch('/admin/jugadores-puntuados').then(r=>r.json()).then(jugadores => {
        const select = document.getElementById('admin-jugador-reset');

        if (jugadores.length === 0) {
            select.innerHTML = '<option>Nadie ha puntuado aún</option>';
        } else {
            select.innerHTML = jugadores.map(j => `<option value="${j.id}">${j.nombre} (${j.posicion})</option>`).join('');
        }
    });
}

function resetearPuntos() {
    const idJugador = document.getElementById('admin-jugador-reset').value;
    if (!idJugador || isNaN(idJugador)) {
        mostrarModal("Error", "Selecciona un jugador válido.", 'confirm', ()=>{});
        return;
    }
    mostrarModal("⚠️ Confirmar Reset", "¿Seguro que quieres borrar los puntos de este jugador? Se revertirá su valor y cláusula.", 'confirm', () => {
        post(`/admin/reset-puntos/${idJugador}`, {});
        setTimeout(pintarSelectAdmin, 500);
    });
}

function registrarActa() {
    const resultado = document.getElementById('select-resultado').value;
    const datos = {
        idJugador: parseInt(document.getElementById('admin-jugador').value),
        jugado: document.getElementById('check-jugado').checked,
        victoria: resultado === 'victoria',
        derrota: resultado === 'derrota',
        goles: parseInt(document.getElementById('input-goles').value)||0,
        golesEncajados: parseInt(document.getElementById('input-encajados').value)||0,
        autogoles: parseInt(document.getElementById('input-autogoles').value)||0,
        colorEquipo: document.getElementById('select-equipo-color').value
    };
    post('/admin/registrar', datos);
    setTimeout(pintarSelectAdmin, 500);
}

function cerrarJornada() {
    mostrarModal("Cerrar Jornada", "¿Repartir puntos y dinero?", 'confirm', () => post('/admin/cerrar-jornada', {}));
}

function cambiarPestaña(tab) {
    document.querySelectorAll('.seccion').forEach(s => s.classList.add('oculto'));
    document.querySelectorAll('nav button').forEach(b => b.classList.remove('active'));
    document.getElementById('sec-' + tab).classList.remove('oculto');
    document.getElementById('tab-' + tab).classList.add('active');

    if(tab === 'ofertas') {
        cargarOfertas();
    }

    if(tab === 'admin') {
        cargarUsuariosAdmin();
        actualizarBotonBloqueo();
        pintarSelectAdmin();
        pintarSelectEliminar();
        pintarSelectsAdminJugadores();
    }
}

function actualizarPresupuestoUI() {
    const el = document.getElementById('presupuesto-display');
    el.innerText = formatoDinero.format(presupuesto);

    if(presupuesto < 0) {
        el.classList.add('presupuesto-negativo');
        document.getElementById('aviso-saldo').classList.remove('oculto');
    } else {
        el.classList.remove('presupuesto-negativo');
        document.getElementById('aviso-saldo').classList.add('oculto');
    }
}

function pingOnline() {

    if(!usuarioId) return;

    fetch(`/usuarios/ping/${usuarioId}`, { method: 'POST' })
        .then(r => r.json())
        .then(nombres => {
            listaUsuariosOnline = nombres;
            document.getElementById('num-online').innerText = nombres.length;
        });
}

function verQuienEstaOnline() {

    if(listaUsuariosOnline.length === 0) return;

    mostrarModal("Usuarios en línea 🟢", "", 'info', ()=>{});
    let listaHTML = listaUsuariosOnline.map(n => `<li style="margin-bottom:5px;">👤 ${n}</li>`).join('');
    document.getElementById('modal-mensaje').innerHTML = `<ul style="list-style:none; padding:0; font-size:1.1em; text-align:left;">${listaHTML}</ul>`;
}

function resetearMercado() {
    mostrarModal("Resetear Mercado", "¿Seguro que quieres cambiar los jugadores del mercado actual?", 'confirm', () => {
        post('/admin/reset-mercado', {});
    });
}

function eliminarJugador() {
    mostrarModal("Eliminar jugador", "¿Seguro que quieres borrar al jugador?", 'confirm', () => {
        post('/admin/eliminar-jugador', {});
    });
}

function toggleBloqueo() {
    post('/admin/toggle-bloqueo', {}, 0);
    setTimeout(actualizarBotonBloqueo, 500);
}

function actualizarBotonBloqueo() {

    if (!esAdmin) {
        return;
    }
    const btn = document.getElementById('btn-bloqueo');
    if (!btn) {
        return;
    }

    fetch('/admin/estado-bloqueo')
        .then(r => r.json())
        .then(bloqueado => {
            if (bloqueado) {
                btn.innerText = "🔒 EL BLOQUEO ESTÁ ACTIVO";
                btn.style.background = "#d32f2f";
                btn.style.color = "white";
                btn.style.boxShadow = "0 0 15px rgba(211, 47, 47, 0.6)";
            } else {
                btn.innerText = "🔓 EL BLOQUEO ESTÁ DESACTIVADO";
                btn.style.background = "#2e7d32";
                btn.style.color = "white";
                btn.style.boxShadow = "none";
            }
        });
}

function pintarSelectEliminar() {
    fetch('/jugadores').then(r => r.json()).then(jugadores => {
        jugadores.sort((a, b) => a.nombre.localeCompare(b.nombre));
        let opcionesHTML = '';

        if (jugadores.length === 0) {
            opcionesHTML = '<option>No hay jugadores</option>';
        } else {
            opcionesHTML = jugadores.map(j => {
                let propTexto = 'Libre';
                if (j.propietario && j.propietario.nombre) {
                    propTexto = j.propietario.nombre;
                }
                return `<option value="${j.id}">${j.nombre} (${j.posicion}) - ${propTexto}</option>`;
            }).join('');
        }

        document.getElementById('select-eliminar-jugador').innerHTML = opcionesHTML;
        const selectQuitar = document.getElementById('edit-jugador-quitar');
        if (selectQuitar) selectQuitar.innerHTML = opcionesHTML;

        const selectPoner = document.getElementById('edit-jugador-poner');
        if (selectPoner) selectPoner.innerHTML = opcionesHTML;
    });
}

function eliminarJugadorSeleccionado() {
    const select = document.getElementById('select-eliminar-jugador');
    const idJugador = select.value;
    const nombreJugador = select.options[select.selectedIndex].text;

    if (!idJugador) {
        return;
    }

    mostrarModal("Eliminar Jugador", `¿Estás seguro de que quieres eliminar a:\n\n👉 ${nombreJugador}?\n\nEsta acción es irreversible.`, 'confirm', () => {
        post(`/admin/eliminar-jugador/${idJugador}`, {});
        setTimeout(() => {
            pintarSelectEliminar();
            pintarSelectAdmin();
        }, 1000);
    });
}

function ejecutarQuitar() {
    const jor = document.getElementById('edit-num-jornada').value;
    const idJugador = document.getElementById('edit-jugador-quitar').value;

    if(!jor || !idJugador) {
        return alert("Rellena el número de jornada.");
    }

    mostrarModal("Corregir Jornada", "¿Seguro que quieres borrar la actuación de este jugador en la jornada " + jor + "?", 'confirm', () => {
        post(`/admin/reset-puntos-jornada/${idJugador}/${jor}`, {});
    });
}

function ejecutarPoner() {
    const jor = document.getElementById('edit-num-jornada').value;
    const idJugador = document.getElementById('edit-jugador-poner').value;
    const pts = document.getElementById('edit-puntos-poner').value;
    const color = document.getElementById('edit-color-poner').value;

    if(!jor || !idJugador || !pts) {
        return alert("Rellena la jornada y los puntos.");
    }

    mostrarModal("Añadir a Jornada", `¿Seguro que quieres sumar ${pts} puntos a este jugador en la jornada ${jor} con el equipo ${color}?`, 'confirm', () => {
        post(`/admin/add-puntos-jornada/${idJugador}/${jor}/${pts}/${color}`, {});
    });
}

function modificarPuntosManager() {
    const idUsuario = document.getElementById('admin-usuario-puntos').value;
    const puntos = parseInt(document.getElementById('input-puntos-extra').value);

    if (!idUsuario || isNaN(puntos)) {
        mostrarModal("Error", "Selecciona un mánager e introduce una cantidad válida.", "confirm", ()=>{});
        return;
    }

    let accion = "restar";
    if (puntos >= 0) {
        accion = "sumar";
    }

    mostrarModal("Compensar Puntos", `¿Seguro que quieres ${accion} ${Math.abs(puntos)} puntos a este mánager en la clasificación general?`, "confirm", () => {
        post(`/admin/modificar-puntos-extra/${idUsuario}/${puntos}`, {});
        document.getElementById('input-puntos-extra').value = '';
    });
}

function pintarSelectsAdminJugadores() {
    fetch('/jugadores').then(r => r.json()).then(jugadores => {
        const selectEstado = document.getElementById('admin-jugador-estado');
        const selectFoto = document.getElementById('admin-jugador-foto');

        const posiciones = ['PORTERO', 'DEFENSA', 'MEDIO', 'DELANTERO'];
        let htmlEstado = '';
        let htmlFoto = '';

        posiciones.forEach(pos => {
            let filtrados = jugadores.filter(j => j.posicion === pos).sort((a, b) => a.nombre.localeCompare(b.nombre));

            if (filtrados.length > 0) {
                htmlEstado += `<optgroup label="${pos}">`;
                htmlFoto += `<optgroup label="${pos}">`;

                filtrados.forEach(j => {
                    let estadoActual = 'DISPONIBLE';
                    if (j.estado) {
                        estadoActual = j.estado;
                    }

                    let icon;
                    if (estadoActual === 'DISPONIBLE') {
                        icon = '✅';
                    } else if (estadoActual === 'DUDOSO') {
                        icon = '⚠️';
                    } else if (estadoActual === 'LESIONADO') {
                        icon = '🚑';
                    } else {
                        icon = '❌';
                    }

                    htmlEstado += `<option value="${j.id}">${j.nombre} (${icon} ${estadoActual})</option>`;
                    htmlFoto += `<option value="${j.id}">${j.nombre}</option>`;
                });

                htmlEstado += `</optgroup>`;
                htmlFoto += `</optgroup>`;
            }
        });

        if (selectEstado) selectEstado.innerHTML = htmlEstado;
        if (selectFoto) selectFoto.innerHTML = htmlFoto;
    });
}

function cambiarEstadoJugador() {
    const idJug = document.getElementById('admin-jugador-estado').value;
    const nuevoEstado = document.getElementById('admin-nuevo-estado').value;
    if(!idJug) return;

    mostrarModal("Cambiar Estado", "¿Aplicar este nuevo estado médico?", "confirm", () => {
        post(`/admin/cambiar-estado/${idJug}/${nuevoEstado}`, {});
        setTimeout(() => {
            pintarSelectsAdminJugadores();
            cargarTodo();
        }, 500);
    });
}

function actualizarFotoJugador() {
    const idJug = document.getElementById('admin-jugador-foto').value;
    const nuevaUrl = document.getElementById('admin-nueva-foto-url').value;

    if (!idJug || !nuevaUrl.trim()) {
        mostrarModal("Error", "Debes seleccionar un jugador y escribir la ruta de la nueva imagen.", "confirm", ()=>{});
        return;
    }

    mostrarModal("Actualizar Foto", "¿Seguro que quieres aplicar esta nueva imagen?", "confirm", () => {
        post(`/admin/actualizar-imagen/${idJug}`, { urlImagen: nuevaUrl });
        document.getElementById('admin-nueva-foto-url').value = '';

        setTimeout(() => {
            cargarTodo();
        }, 500);
    });
}

function modificarSaldoManager(tipo) {
    const idUsuario = document.getElementById('admin-usuario-saldo').value;
    let cantidad = parseInt(document.getElementById('input-saldo-cantidad').value);

    if (isNaN(cantidad) || cantidad <= 0) {
        mostrarModal("Error", "Introduce una cantidad válida mayor que 0.", "confirm", ()=>{});
        return;
    }
    if (tipo === 'retirar') {
        cantidad = -cantidad;
    }

    let accionTxt = 'RETIRAR MULTA DE';
    if (tipo === 'ingresar') {
        accionTxt = 'INGRESAR';
    }

    let targetTxt = 'al mánager seleccionado';

    if (idUsuario === '0') {
        targetTxt = 'a TODOS los mánagers';
    }

    mostrarModal("Gestión de Saldo", `¿Seguro que quieres ${accionTxt} ${formatoDinero.format(Math.abs(cantidad))} ${targetTxt}?`, "confirm", () => {
        post(`/admin/modificar-saldo/${idUsuario}/${cantidad}`, {});

        document.getElementById('input-saldo-cantidad').value = '';
        setTimeout(() => {
            cargarTodo();
        }, 500);
    });
}

function actualizarAvatarManager() {
    const idUsuario = document.getElementById('admin-usuario-avatar').value;
    const nuevaUrl = document.getElementById('admin-nuevo-avatar-url').value;

    if (!idUsuario || !nuevaUrl.trim()) {
        mostrarModal("Error", "Debes seleccionar un mánager y escribir la ruta de la nueva imagen.", "confirm", ()=>{});
        return;
    }

    mostrarModal("Actualizar Avatar", "¿Seguro que quieres aplicar esta foto de perfil al mánager?", "confirm", () => {
        post(`/admin/actualizar-avatar/${idUsuario}`, { urlImagen: nuevaUrl });
        document.getElementById('admin-nuevo-avatar-url').value = '';
        setTimeout(() => {

            if (idUsuario === sessionStorage.getItem("usuarioId")) {
                sessionStorage.setItem("urlImagen", nuevaUrl);
                const avatarDiv = document.getElementById('dashboard-avatar');

                if (avatarDiv) {
                    avatarDiv.src = nuevaUrl;
                }
            }

            cargarTodo();
        }, 500);
    });
}

const CLOUDINARY_CLOUD_NAME = 'w1zhmtmj';
const CLOUDINARY_UPLOAD_PRESET = 'avatars_fantasy';
let subiendoAvatar = false;

function verFichaManager(nombre, urlImagen, puesto, esMio = false) {
    let imagen = urlImagen;

    if (!urlImagen || urlImagen === "null" || urlImagen === "undefined") {
        imagen = '/images/avatars/user.png';
    }

    document.getElementById('modal-perfil-imagen').src = imagen;
    document.getElementById('modal-perfil-nombre').innerText = nombre;
    document.getElementById('modal-perfil-puesto').innerText = puesto + "º";

    const bloqueAvatar = document.getElementById('bloque-cambiar-avatar');
    const estadoAvatar = document.getElementById('estado-subida-avatar');
    const inputAvatar = document.getElementById('input-subir-avatar');
    const btnAvatar = document.getElementById('btn-cambiar-avatar');

    if (bloqueAvatar) {
        if (esMio) {
            bloqueAvatar.classList.remove('oculto');
        } else {
            bloqueAvatar.classList.add('oculto');
        }
    }

    if (estadoAvatar && !subiendoAvatar) {
        estadoAvatar.textContent = '';
        estadoAvatar.className = 'estado-subida-avatar oculto';
    }

    if (inputAvatar && !subiendoAvatar) {
        inputAvatar.value = '';
    }

    if (btnAvatar && !subiendoAvatar) {
        btnAvatar.disabled = false;
        btnAvatar.textContent = '📷 Cambiar foto';
    }

    document.getElementById('modal-perfil-wrapper').classList.remove('oculto');
}

function verMiFichaPerfil() {
    let imagen = sessionStorage.getItem("urlImagen");
    let nombre = localStorage.getItem("usuarioNombre");
    let puestoNum = miPuestoActual.replace("º", "");

    let nombreFinal = "Mánager";
    if (nombre) {
        nombreFinal = nombre;
    }

    verFichaManager(nombreFinal, imagen, puestoNum, true);
}

function cerrarModalPerfil() {
    document.getElementById('modal-perfil-wrapper').classList.add('oculto');
}

function mostrarEstadoAvatar(texto, tipo) {
    const estado = document.getElementById('estado-subida-avatar');
    if (estado) {
        estado.textContent = texto;
        estado.className = 'estado-subida-avatar';

        if (tipo === 'ok') {
            estado.classList.add('avatar-ok');
        } else if (tipo === 'error') {
            estado.classList.add('avatar-error');
        } else {
            estado.classList.add('avatar-info');
        }
    }
}

function comprimirImagenAvatar(archivo) {
    return new Promise(function(resolve, reject) {
        const lector = new FileReader();

        lector.onload = function(evento) {
            const img = new Image();

            img.onload = function() {
                // Reducimos el lado mayor a 800 px sin recortar, para que Cloudinary detecte bien la cara
                const maxLado = 800;
                let ancho = img.width;
                let alto = img.height;

                if (ancho > maxLado || alto > maxLado) {
                    if (ancho >= alto) {
                        alto = Math.round((alto * maxLado) / ancho);
                        ancho = maxLado;
                    } else {
                        ancho = Math.round((ancho * maxLado) / alto);
                        alto = maxLado;
                    }
                }

                const canvas = document.createElement('canvas');
                canvas.width = ancho;
                canvas.height = alto;
                const ctx = canvas.getContext('2d');

                if (!ctx) {
                    reject(new Error('No se pudo procesar la imagen.'));
                    return;
                }

                // Fondo blanco para que los PNG con transparencia no queden negros al pasar a JPEG
                ctx.fillStyle = '#ffffff';
                ctx.fillRect(0, 0, ancho, alto);
                ctx.drawImage(img, 0, 0, ancho, alto);

                canvas.toBlob(function(blob) {
                    if (blob) {
                        resolve({ archivo: blob, nombre: 'avatar.jpg' });
                    } else {
                        reject(new Error('No se pudo comprimir la imagen.'));
                    }
                }, 'image/jpeg', 0.85);
            };

            img.onerror = function() {
                reject(new Error('Formato no soportado por el navegador.'));
            };

            img.src = evento.target.result;
        };

        lector.onerror = function() {
            reject(new Error('Error leyendo el archivo.'));
        };

        lector.readAsDataURL(archivo);
    });
}

function subirMiAvatar(input) {
    if (!input.files || input.files.length === 0 || subiendoAvatar) {
        return;
    }

    const archivo = input.files[0];
    const btnAvatar = document.getElementById('btn-cambiar-avatar');

    if (archivo.type && !archivo.type.startsWith('image/')) {
        mostrarEstadoAvatar('❌ Selecciona un archivo de imagen válido.', 'error');
        input.value = '';
        return;
    }

    subiendoAvatar = true;
    if (btnAvatar) {
        btnAvatar.disabled = true;
        btnAvatar.textContent = '⏳ Subiendo...';
    }
    mostrarEstadoAvatar('Optimizando y subiendo foto...', 'info');

    comprimirImagenAvatar(archivo)
        .catch(function() {
            // Respaldo por si el navegador no sabe dibujar el formato en canvas (p. ej. HEIC en PC)
            if (archivo.size <= 10 * 1024 * 1024) {
                return { archivo: archivo, nombre: archivo.name };
            }
            throw new Error('La imagen supera los 10 MB y no se pudo reducir.');
        })
        .then(function(resultadoImagen) {
            const formData = new FormData();
            let nombreEnvio = 'avatar.jpg';
            if (resultadoImagen.nombre) {
                nombreEnvio = resultadoImagen.nombre;
            }
            formData.append('file', resultadoImagen.archivo, nombreEnvio);
            formData.append('upload_preset', CLOUDINARY_UPLOAD_PRESET);

            const urlCloudinary = `https://api.cloudinary.com/v1_1/${CLOUDINARY_CLOUD_NAME}/image/upload`;
            return fetch(urlCloudinary, {
                method: 'POST',
                body: formData
            });
        })
        .then(function(r) {
            return r.json().then(function(data) {
                if (!r.ok) {
                    let detalle = 'Error al subir la imagen a Cloudinary.';
                    if (data && data.error && data.error.message) {
                        detalle = data.error.message;
                    }
                    throw new Error(detalle);
                }
                return data;
            });
        })
        .then(function(data) {
            if (!data || !data.secure_url) {
                throw new Error('Cloudinary no devolvió la URL de la foto.');
            }

            const urlFinal = data.secure_url;
            return fetch(`/usuarios/${usuarioId}/avatar`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ urlImagen: urlFinal })
            }).then(function(resBackend) {
                return resBackend.text().then(function(msg) {
                    if (!resBackend.ok || msg.includes('❌')) {
                        throw new Error(msg || 'No se pudo guardar la foto en el servidor.');
                    }
                    return { url: urlFinal, msg: msg };
                });
            });
        })
        .then(function(res) {
            sessionStorage.setItem("urlImagen", res.url);

            const imgModal = document.getElementById('modal-perfil-imagen');
            if (imgModal) {
                imgModal.src = res.url;
            }

            const imgHeader = document.getElementById('dashboard-avatar');
            if (imgHeader) {
                imgHeader.src = res.url;
            }

            mostrarEstadoAvatar(res.msg, 'ok');
            cargarTodo();
        })
        .catch(function(err) {
            console.error("Error subiendo avatar:", err);
            let textoError = 'No se pudo actualizar la foto.';
            if (err && err.message) {
                textoError = err.message;
            }
            mostrarEstadoAvatar(textoError, 'error');
        })
        .finally(function() {
            subiendoAvatar = false;
            if (btnAvatar) {
                btnAvatar.disabled = false;
                btnAvatar.textContent = '📷 Cambiar foto';
            }
            input.value = '';
        });
}