    //Intentamos leer la jornada de la URL si vienes desde otra página (ej: historial)

document.addEventListener('DOMContentLoaded', () => {
    const urlParams = new URLSearchParams(window.location.search); //Lee los parámetros que vengan en la barra de direcciones
    const jornadaUrl = urlParams.get('jornada');

    if (jornadaUrl) {
        document.getElementById('numJornada').value = jornadaUrl;
        cargarTodo();
    } else {
        fetch('/jornada/actual')
            .then(res => res.text())
            .then(num => {
                if (num && !isNaN(num)) { //Si ha llegado algo y es un número correcto
                    let jornadaTerminada = parseInt(num) - 1;
                    if (jornadaTerminada < 1) {
                        jornadaTerminada = 1;
                    }
                    document.getElementById('numJornada').value = jornadaTerminada;
                }
                cargarTodo();
            })
            .catch(err => {
                console.error("Error obteniendo la jornada actual:", err);
                cargarTodo();
            });
    }
});

function cargarTodo() {
    const numeroJornada = document.getElementById('numJornada').value;

    if (numeroJornada) {
        const marcador = document.getElementById('marcador');
        const areaA = document.getElementById('area-equipo-a');
        const areaB = document.getElementById('area-equipo-b');

        marcador.innerText = "Cargando partido...";
        areaA.innerHTML = "";
        areaB.innerHTML = "";

        //Petición de los datos del partido
        fetch(`/jornada/${numeroJornada}/resumen-partido`)
            .then(res => res.json())
            .then(data => {
                if (data.error) {
                    marcador.innerText = data.error;
                } else {
                    const ptsA = data.equipoA.reduce((sum, j) => sum + j.puntos, 0); //Para sumar de golpe todos los puntos de
                                                                                     //la matriz de jugadores del equipo A
                    const ptsB = data.equipoB.reduce((sum, j) => sum + j.puntos, 0);

                    marcador.innerText = `${data.colorA} ${ptsA} - ${ptsB} ${data.colorB}`;

                    dibujarEquipoEnCampo(data.equipoA, areaA, 'top');
                    dibujarEquipoEnCampo(data.equipoB, areaB, 'bottom');
                }
            })
            .catch(err => {
                console.error("Error al cargar la jornada:", err);
                marcador.innerText = "Error de conexión con el servidor";
            });

        //Petición de los datos de la lista de mánagers
        fetch(`/jornada/${numeroJornada}/resumen-managers`)
            .then(res => res.json())
            .then(managers => {
                const listaDiv = document.getElementById('lista-contenido');

                if (!managers || managers.length === 0) {
                    listaDiv.innerHTML = '<p style="text-align:center; padding:20px;">No hay datos de mánagers.</p>';
                } else {
                    listaDiv.innerHTML = managers.map(m => {
                        let jugadoresHtml = m.jugadores.map(j => {
                            let colorPuntos;

                            if (j.puntos > 0) {
                                colorPuntos = '#2e7d32';
                            } else if (j.puntos < 0) {
                                colorPuntos = '#d32f2f';
                            } else {
                                colorPuntos = '#f57c00';
                            }

                            return `
                            <div class="player-row">
                                <span>${j.nombre} <small style="color:#666;">(${j.posicion})</small></span>
                                <strong style="color:${colorPuntos};">${j.puntos}</strong>
                            </div>`;
                        }).join('');

                        return `
                        <div class="manager-card">
                            <div class="manager-header">
                                <span>${m.manager}</span>
                                <span class="pts-badge">${m.puntosTotal} pts</span>
                            </div>
                            <div>
                                ${jugadoresHtml}
                            </div>
                        </div>`;
                    }).join('');
                }
            })
            .catch(err => console.error("Error cargando vista lista:", err));
    }
}

function dibujarEquipoEnCampo(jugadores, contenedor, posicionCampo) {
    contenedor.innerHTML = '';
    contenedor.style.display = 'flex';
    contenedor.style.flexDirection = 'column';
    contenedor.style.justifyContent = 'space-evenly';
    contenedor.style.height = '50%';
    contenedor.style.width = '100%';
    contenedor.style.position = 'absolute';

    if (posicionCampo === 'top') {
        contenedor.style.top = '0';
    } else {
        contenedor.style.bottom = '0';
    }

    const lineas = {
        'POR': [],
        'DEF': [],
        'MED': [],
        'DEL': []
    };

    jugadores.forEach(j => {
        let posStr = 'MED';
        if (j.posicion) {
            posStr = j.posicion.trim().toUpperCase();
        }

        let posKey = 'MED';

        if (posStr.includes('POR') || posStr === 'PT') {
            posKey = 'POR';
        } else if (posStr.includes('DEF') || posStr === 'DF') {
            posKey = 'DEF';
        } else if (posStr.includes('MED') || posStr.includes('CEN') || posStr === 'MC') {
            posKey = 'MED';
        } else if (posStr.includes('DEL') || posStr === 'DL') {
            posKey = 'DEL';
        }

        lineas[posKey].push(j);
    });

    let ordenPosiciones;
    if (posicionCampo === 'top') {
        ordenPosiciones = ['POR', 'DEF', 'MED', 'DEL'];
    } else {
        ordenPosiciones = ['DEL', 'MED', 'DEF', 'POR'];
    }

    ordenPosiciones.forEach(pos => {
        if (lineas[pos].length > 0) {
            const divLinea = document.createElement('div');
            divLinea.className = `linea-${pos.toLowerCase()}`;
            divLinea.style.display = 'flex';
            divLinea.style.flexDirection = 'row';
            divLinea.style.justifyContent = 'center';
            divLinea.style.gap = '20px';
            divLinea.style.width = '100%';

            lineas[pos].forEach(j => {
                let img;
                if (j.imagen) {
                    img = j.imagen;
                } else {
                    img = 'https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791819/user.png';
                }

                let colorPuntos;
                if (j.puntos > 0) {
                    colorPuntos = '#2e7d32';
                } else if (j.puntos === 0) {
                    colorPuntos = '#f57c00';
                } else {
                    colorPuntos = '#d32f2f';
                }

                let mvpEstilo;
                if (j.mvp) {
                    mvpEstilo = 'border: 3px solid gold; box-shadow: 0 0 15px gold;';
                } else {
                    mvpEstilo = 'border: 2px solid white;';
                }

                const divJugador = document.createElement('div');
                divJugador.className = 'jugador-campo';
                divJugador.style.display = 'flex';
                divJugador.style.flexDirection = 'column';
                divJugador.style.alignItems = 'center';
                divJugador.style.zIndex = '2';

                divJugador.innerHTML = `
                    <div style="position:relative; display:inline-block; margin-bottom: 5px;">
                        <img src="${img}" style="width:45px; height:45px; border-radius:50%; object-fit:cover; background:white; ${mvpEstilo}" onerror="this.src='https://res.cloudinary.com/w1zhmtmj/image/upload/v1790791819/user.png'">
                        <div style="position:absolute; bottom:-5px; right:-8px; background:${colorPuntos}; color:white; border-radius:50%; width:22px; height:22px; display:flex; justify-content:center; align-items:center; font-size:12px; font-weight:bold; border: 2px solid white;">
                            ${j.puntos}
                        </div>
                    </div>
                    <div style="color:white; font-size:11px; background:rgba(0,0,0,0.65); padding:2px 6px; border-radius:4px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; max-width:70px; font-weight:600;">
                        ${j.nombre}
                    </div>
                `;
                divLinea.appendChild(divJugador);
            });
            contenedor.appendChild(divLinea);
        }
    });
}

function alternarVista() {
    const vistaCampo = document.getElementById('vista-campo');
    const vistaLista = document.getElementById('vista-lista');

    if (vistaCampo.classList.contains('oculto')) {
        vistaCampo.classList.remove('oculto');
        vistaLista.classList.add('oculto');
    } else {
        vistaCampo.classList.add('oculto');
        vistaLista.classList.remove('oculto');
    }
}