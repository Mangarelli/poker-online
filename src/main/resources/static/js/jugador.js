import { $, alEnviar, api, carta, escucharCambios, html, intentar, mostrarError, nombreCarta, pintar, plata, prepararSalida, sinSuperponer, volverAlIngreso } from './comun.js';

const SEGUNDOS_POR_DECISION = 45;
const SIN_FIGURA = 'Sin figura';
const elegidas = new Set(); // posiciones de las cartas a cambiar
let estado;
let vencimiento = 0;
let etapaAnterior = '';

const actualizar = sinSuperponer(async () => {
  estado = await api('/jugador/estado');
  const { nombre, saldo, partida } = estado;
  $('#nombre').textContent = nombre;
  $('#saldo').textContent = plata(saldo);
  $('#salon').hidden = !!partida;
  $('#partida').hidden = !partida;
  document.body.classList.toggle('jugando', !!partida);
  partida ? pintarPartida(partida) : pintarSalon(estado);
});

// ---------- Salón ----------

function pintarSalon({ aviso, puedePedirFichas, mesas }) {
  etapaAnterior = '';
  document.title = 'Mano Brava';
  mostrarError($('#aviso'), aviso);
  $('#sinFichas').hidden = !puedePedirFichas;
  pintar('#mesas', mesas.length ? mesas.map(m => html`<article class="tarjeta mesa">
    <h3>Mesa ${m.numero}</h3>
    <ul class="lugares" aria-label="${m.jugadores.length} de ${m.requeridos} lugares ocupados">
      ${Array.from({ length: m.requeridos }, (_, i) => html`<li class="${m.jugadores[i] && 'ocupado'}">${m.jugadores[i] ?? 'Libre'}</li>`)}
    </ul>
    <dl><dt>Luz</dt><dd>${plata(m.apuestaBase)}</dd><dt>Comisión</dt><dd>${m.comision} %</dd></dl>
    <button class="principal" data-mesa="${m.numero}">Ingresar</button></article>`)
    : html`<p class="vacio">No hay mesas abiertas. Podés jugar contra rivales automáticos mientras se abre una.</p>`);
}

$('#mesas').addEventListener('click', evento => {
  const boton = evento.target.closest('[data-mesa]');
  if (boton) jugar(`/mesas/${boton.dataset.mesa}/ingresar`, {}, $('#errorMesas'), [boton]);
});
alEnviar($('#formPractica'), $('#errorPractica'), async ({ rivales }) => {
  await api('/jugador/practica', { rivales: Number(rivales) });
  await actualizar();
});
$('#pedirFichas').addEventListener('click', evento => jugar('/fichas', {}, $('#errorPractica'), [evento.target]));

// ---------- Partida ----------

const montoApuesta = $('#formApostar').monto;

function pintarPartida({ mesa, mano }) {
  pintar('#datosMesa', html`<strong>Mesa ${mesa.numero}</strong>${mano && html` <span>Mano ${mano.numero}</span>`} <span>Luz ${plata(mesa.apuestaBase)}</span> <span>Comisión ${mesa.comision} %</span>`);
  document.title = `Mesa ${mesa.numero}, Mano Brava`;
  const etapa = mano ? `${mano.numero} ${mano.estado}` : 'espera';
  if (etapa !== etapaAnterior) alCambiarDeEtapa(etapa, mesa, mano);
  if (!mano) return pintarEspera(mesa);

  const { yo } = mano;
  const terminada = mano.estado === 'Terminada';
  vencimiento = performance.now() + mano.segundos * 1000;
  pintar('#rivales', mano.rivales.map(r => pintarRival({ ...r, decidiendo: r.pendiente && !terminada })));
  pintar('#pozo', html`<span>Pozo</span> ${plata(mano.pozo)}`);
  pintar('#mensaje', mensajeDe(mano));
  pintarMisCartas(mano);
  pintar('#miFigura', yo.figura ? (yo.figura === SIN_FIGURA ? 'No tenés ninguna figura' : html`Tenés <strong>${yo.figura}</strong>`) : yo.cartasPedidas ? 'Tus cartas nuevas se ven al terminar la mano' : '');
  marcarFigura(yo.figura);

  $('#tiempo').hidden = !yo.pendiente;
  const decide = estadoMano => yo.pendiente && mano.estado === estadoMano;
  $('#formApostar').hidden = !decide('Esperando apuesta');
  $('#responder').hidden = !decide('Apuesta iniciada');
  $('#pedir').hidden = !decide('Pidiendo cartas');
  $('#final').hidden = !decide('Terminada');
  $('#pagar').textContent = `Pagar ${plata(mano.apuesta)}`;
  $('#abandonar').textContent = terminada && yo.sinSaldo ? 'Volver al salón' : 'Dejar la mesa';
  montoApuesta.max = mano.apuestaMaxima;
  pintar('#atajos', atajos(mesa.apuestaBase, mano.apuestaMaxima));
  document.title = `${yo.pendiente ? 'Te toca: ' : ''}mesa ${mesa.numero}, Mano Brava`;
}

function alCambiarDeEtapa(etapa, mesa, mano) {
  etapaAnterior = etapa;
  elegidas.clear();
  mostrarError($('#errorJuego'));
  if (mano?.estado === 'Esperando apuesta') montoApuesta.value = Math.min(mesa.apuestaBase, mano.apuestaMaxima);
}

function pintarEspera({ jugadores, requeridos }) {
  pintar('#rivales', Array.from({ length: requeridos - 1 }, (_, i) => {
    const otros = jugadores.filter(j => j !== estado.nombre);
    return html`<article class="rival ${!otros[i] && 'libre'}"><h3>${otros[i] ?? 'Lugar libre'}</h3></article>`;
  }));
  pintar('#pozo', '');
  pintar('#mensaje', html`<strong>Esperando inicio del juego</strong> Hay ${jugadores.length} de ${requeridos} jugadores en la mesa.`);
  pintar('#misCartas', '');
  pintar('#miFigura', '');
  marcarFigura(null);
  ['#tiempo', '#formApostar', '#responder', '#pedir', '#final'].forEach(s => { $(s).hidden = true; });
}

const pintarRival = r => html`<article class="rival ${!r.activo && 'afuera'} ${r.ganador && 'ganador'}">
  <h3>${r.nombre}</h3><p class="fichas">${plata(r.saldo)}</p>
  <div class="cartas-chicas" role="img" aria-label="${r.figura ? r.cartas.map(nombreCarta).join(', ') : 'Cartas ocultas'}">${r.cartas.map(carta)}</div>
  <p class="situacion ${r.decidiendo && 'pensando'}">${r.figura ?? (r.ganador ? 'Ganó la mano' : r.sinSaldo ? 'Sin saldo' : r.situacion)}</p></article>`;

function mensajeDe(mano) {
  const { yo, rivales } = mano;
  const nombres = lista => new Intl.ListFormat('es').format(lista.map(r => r.nombre));
  const faltan = nombres(rivales.filter(r => r.pendiente));
  switch (mano.estado) {
    case 'Esperando apuesta':
      return yo.pendiente ? html`<strong>¿Abrís la apuesta?</strong> Si todos pasan, el pozo se acumula.`
        : html`<strong>Pasaste</strong> Falta que decida ${faltan}.`;
    case 'Apuesta iniciada': {
      const apostador = rivales.find(r => r.situacion === 'Apostó');
      if (yo.pendiente) return html`<strong>${apostador ? `${apostador.nombre} apostó` : 'La apuesta es de'} ${plata(mano.apuesta)}</strong> Pagá para seguir en la mano.`;
      return html`<strong>${yo.situacion}</strong> Falta que responda ${faltan}.`;
    }
    case 'Pidiendo cartas':
      if (yo.pendiente) return html`<strong>Cambiá tus cartas</strong> Tocá las que quieras descartar, de 0 a 5.`;
      return html`<strong>${yo.cartasPedidas === null ? 'Quedaste afuera de esta mano' : yo.cartasPedidas === 1 ? 'Pediste 1 carta nueva' : `Pediste ${yo.cartasPedidas} cartas nuevas`}</strong> Falta que pida ${faltan}.`;
    default:
      return html`${resultado(mano)} ${yo.sinSaldo ? 'No tenés saldo para continuar en esta mesa.' : !yo.pendiente && faltan ? html`Falta que responda ${faltan}.` : ''}`;
  }
}

const conFigura = figura => figura === SIN_FIGURA ? 'Con la carta más alta' : `Con ${figura.toLowerCase()}`;

function resultado({ yo, rivales, premio, pozo, huboComparacion }) {
  if (yo.ganador) return html`<strong class="gane">Ganaste ${plata(premio)}</strong> ${huboComparacion ? `${conFigura(yo.figura)}.` : 'Nadie más siguió en la mano.'}`;
  const ganador = rivales.find(r => r.ganador);
  if (ganador) return html`<strong>Ganó ${ganador.nombre}</strong> ${huboComparacion ? `${conFigura(ganador.figura)}. ` : ''}Se llevó ${plata(premio)}.`;
  return html`<strong>Nadie apostó</strong> El pozo de ${plata(pozo)} pasa a la próxima mano.`;
}

// ---------- Cartas propias ----------

function pintarMisCartas({ numero, estado: estadoMano, yo }) {
  const eligiendo = yo.pendiente && estadoMano === 'Pidiendo cartas';
  pintar('#misCartas', html`<div data-mano="${numero}" class="${yo.ganador && 'ganador'} ${!yo.activo && 'afuera'}">${yo.cartas.map((c, i) => eligiendo
    ? html`<button type="button" data-posicion="${i}" aria-pressed="false" aria-label="Descartar ${nombreCarta(c)}">${carta(c)}</button>`
    : html`<span role="img" aria-label="${nombreCarta(c)}">${carta(c)}</span>`)}</div>`);
  mostrarElegidas();
}

function mostrarElegidas() {
  document.querySelectorAll('[data-posicion]').forEach(b => b.setAttribute('aria-pressed', elegidas.has(Number(b.dataset.posicion))));
  $('#cambiar').textContent = elegidas.size ? `Cambiar ${elegidas.size} ${elegidas.size === 1 ? 'carta' : 'cartas'}` : 'Quedarme con estas';
}

$('#misCartas').addEventListener('click', evento => {
  const boton = evento.target.closest('[data-posicion]');
  if (!boton) return;
  const posicion = Number(boton.dataset.posicion);
  elegidas.has(posicion) ? elegidas.delete(posicion) : elegidas.add(posicion);
  mostrarElegidas();
});

// ---------- Jugadas ----------

function atajos(luz, maximo) {
  const montos = [luz, luz * 2, luz * 5].filter(m => m < maximo);
  return [...montos.map(m => html`<button type="button" data-monto="${m}">${plata(m)}</button>`),
    html`<button type="button" data-monto="${maximo}">Máximo, ${plata(maximo)}</button>`];
}

$('#atajos').addEventListener('click', evento => {
  const { monto } = evento.target.dataset;
  if (monto) montoApuesta.value = monto;
});

function jugar(ruta, datos, elementoError, botones) {
  return intentar(async () => {
    try {
      await api('/jugador' + ruta, datos);
    } finally {
      await actualizar(); // también si falló: puede que la partida haya avanzado
    }
  }, elementoError, botones);
}

alEnviar($('#formApostar'), $('#errorJuego'), ({ monto }) => jugar('/apostar', { monto: Number(monto) }, $('#errorJuego'), []));
document.querySelectorAll('[data-accion]').forEach(boton => boton.addEventListener('click', () => {
  const { accion } = boton.dataset;
  jugar('/' + accion, accion === 'cartas' ? { posiciones: [...elegidas] } : {}, $('#errorJuego'), [boton]);
}));
$('#abandonar').addEventListener('click', evento => {
  const { mano } = estado.partida;
  const pierde = mano && mano.estado !== 'Terminada' && mano.yo.activo;
  if (!pierde || confirm('Si dejás la mesa ahora perdés lo que pusiste en el pozo. ¿Salir igual?')) {
    jugar('/abandonar', {}, $('#errorJuego'), [evento.target]);
  }
});

// ---------- Figuras y reloj ----------

function marcarFigura(nombre) {
  document.querySelectorAll('#figuras li').forEach(li => li.toggleAttribute('data-actual', li.dataset.figura === nombre));
}

setInterval(() => {
  const segundos = Math.max(0, Math.ceil((vencimiento - performance.now()) / 1000));
  $('#tiempo span').textContent = `${segundos} s`;
  $('#tiempo i').style.setProperty('--resta', segundos / SEGUNDOS_POR_DECISION);
  $('#tiempo').classList.toggle('urgente', segundos <= 10);
}, 250);

if (innerWidth < 1000) $('#panelFiguras').open = false;
prepararSalida();
try {
  pintar('#figuras', (await api('/jugador/figuras')).map(f => html`<li data-figura="${f.nombre}"><strong>${f.nombre}</strong><span>${f.descripcion}</span></li>`));
  await actualizar();
  escucharCambios(mesa => {
    if (mesa === null || !estado.partida || estado.partida.mesa.numero === mesa) actualizar().catch(volverAlIngreso);
  });
} catch (error) {
  if (!volverAlIngreso(error)) {
    $('#salon').hidden = false;
    mostrarError($('#aviso'), error.message);
  }
}
