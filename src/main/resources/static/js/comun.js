export const $ = selector => document.querySelector(selector);

// ---------- Servidor ----------

/** La sesión se guarda por pestaña: cada una puede tener un jugador distinto. */
const TOKEN = 'token';
export const guardarSesion = token => sessionStorage.setItem(TOKEN, token);
const autorizacion = () => ({ Authorization: 'Bearer ' + sessionStorage.getItem(TOKEN) });

/** Llama a la API. Ante un error lanza una excepción con el mensaje que envió el servidor. */
export async function api(ruta, datos, metodo = datos ? 'POST' : 'GET') {
  let respuesta;
  try {
    respuesta = await fetch('/api' + ruta, {
      method: metodo,
      headers: { ...autorizacion(), ...(datos && { 'Content-Type': 'application/json' }) },
      body: datos && JSON.stringify(datos),
    });
  } catch {
    throw new Error('No hay conexión con el servidor. Probá de nuevo en unos segundos.');
  }
  const texto = await respuesta.text();
  let cuerpo = null;
  try { cuerpo = texto && JSON.parse(texto); } catch { /* respuesta sin JSON */ }
  if (!respuesta.ok) {
    const error = new Error(cuerpo?.mensaje ?? 'El servidor no pudo completar la operación.');
    error.estado = respuesta.status;
    throw error;
  }
  return cuerpo;
}

/** Si la sesión ya no es válida, vuelve a la pantalla de ingreso. */
export function volverAlIngreso(error) {
  if (error.estado !== 401) return false;
  sessionStorage.removeItem(TOKEN);
  sessionStorage.setItem('mensajeIngreso', error.message);
  location.replace('/');
  return true;
}

export function prepararSalida() {
  $('#salir').addEventListener('click', async () => {
    await api('/sesion/salir', {}).catch(() => {});
    sessionStorage.removeItem(TOKEN);
    location.replace('/');
  });
}

/**
 * Lee los avisos del servidor (Server-Sent Events) y se reconecta si se corta. Usa fetch porque
 * EventSource no permite enviar el token en una cabecera.
 * @param alCambiar recibe el número de la mesa que cambió, o null al conectarse
 */
export async function escucharCambios(alCambiar) {
  for (;;) {
    try {
      const respuesta = await fetch('/api/sesion/eventos', { headers: autorizacion() });
      if (respuesta.status === 401) return alCambiar(null); // al pedir los datos se vuelve al ingreso
      const lector = respuesta.body.pipeThrough(new TextDecoderStream()).getReader();
      let pendiente = '';
      for (;;) {
        const { value, done } = await lector.read();
        if (done) break;
        const eventos = (pendiente + value).split('\n\n');
        pendiente = eventos.pop();
        for (const evento of eventos) {
          if (evento.includes('event:conectado')) alCambiar(null);
          if (evento.includes('event:cambio')) alCambiar(Number(evento.match(/data:(\d+)/)[1]));
        }
      }
    } catch { /* se reintenta */ }
    await new Promise(listo => setTimeout(listo, 1500));
  }
}

/** Evita pedidos superpuestos: si llega un aviso durante una actualización, se hace una sola más al terminar. */
export function sinSuperponer(actualizar) {
  let enCurso = null, repetir = false;
  return () => {
    if (enCurso) { repetir = true; return enCurso; }
    enCurso = (async () => {
      do { repetir = false; await actualizar(); } while (repetir);
    })().finally(() => { enCurso = null; });
    return enCurso;
  };
}

// ---------- Plantillas: todo valor interpolado se escapa, salvo que ya sea otra plantilla ----------

class Html { constructor(texto) { this.texto = texto; } }

const ENTIDADES = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };

function aTexto(valor) {
  if (valor instanceof Html) return valor.texto;
  if (Array.isArray(valor)) return valor.map(aTexto).join('');
  if (valor === null || valor === undefined || valor === false) return '';
  return String(valor).replace(/[&<>"']/g, c => ENTIDADES[c]);
}

export const html = (partes, ...valores) => new Html(partes.reduce((t, parte, i) => t + aTexto(valores[i - 1]) + parte));

const pintado = new Map();

/** Solo toca la página si algo cambió, para no perder el foco ni repetir animaciones. */
export function pintar(selector, plantilla) {
  const texto = aTexto(plantilla);
  if (pintado.get(selector) === texto) return;
  pintado.set(selector, texto);
  $(selector).innerHTML = texto;
}

// ---------- Componentes ----------

export const plata = n => '$ ' + Number(n).toLocaleString('es-UY');

const PALOS = {
  corazon: 'M12 21C5 15 2 11.5 2 7.8 2 4.8 4.3 3 6.8 3 9 3 11 4.3 12 6.2 13 4.3 15 3 17.2 3 19.7 3 22 4.8 22 7.8 22 11.5 19 15 12 21Z',
  diamante: 'M12 1.5 20 12 12 22.5 4 12Z',
  trebol: 'M12 2a4.6 4.6 0 0 0-4 6.900A4.6 4.6 0 1 0 10.9 16c-.2 2.6-1 4.5-2.6 6h7.400c-1.6-1.5-2.4-3.4-2.6-6A4.6 4.6 0 1 0 16 8.9 4.6 4.6 0 0 0 12 2Z',
  pique: 'M12 2C12 2 3 9 3 14c0 2.8 2 4.5 4.3 4.5 1.6 0 2.9-.8 3.7-2 0 2.5-.8 4.3-2.5 5.500h7c-1.7-1.2-2.5-3-2.5-5.5.8 1.2 2.1 2 3.7 2C19 18.5 21 16.8 21 14 21 9 12 2 12 2Z',
};
const NOMBRES = { A: 'As', K: 'Rey', Q: 'Reina', J: 'Jota' };
const NOMBRES_PALOS = { corazon: 'corazón', diamante: 'diamante', trebol: 'trébol', pique: 'pique' };

export const nombreCarta = c => c ? `${NOMBRES[c.valor] ?? c.valor} de ${NOMBRES_PALOS[c.palo]}` : 'Carta boca abajo';

/** Cara de una carta, o su dorso si es null. */
export function carta(c) {
  if (!c) return html`<span class="carta dorso"></span>`;
  const palo = html`<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${PALOS[c.palo]}"/></svg>`;
  return html`<span class="carta ${c.palo}"><b>${c.valor}</b>${palo}${palo}</span>`;
}

/** columnas: [título, función que devuelve la celda, esNúmero] */
export function tabla(filas, columnas, vacio) {
  if (!filas.length) return html`<p class="vacio">${vacio}</p>`;
  const clase = c => c[2] ? 'num' : '';
  return html`<div class="tabla"><table>
    <thead><tr>${columnas.map(c => html`<th class="${clase(c)}">${c[0]}</th>`)}</tr></thead>
    <tbody>${filas.map(f => html`<tr>${columnas.map(c => html`<td class="${clase(c)}">${c[1](f)}</td>`)}</tr>`)}</tbody>
  </table></div>`;
}

export function mostrarError(elemento, mensaje) {
  elemento.textContent = mensaje ?? '';
  elemento.hidden = !mensaje;
}

/** Ejecuta una acción mostrando su error en el lugar indicado y bloqueando los botones mientras tanto. */
export async function intentar(accion, elementoError, botones = []) {
  botones.forEach(b => { b.disabled = true; });
  mostrarError(elementoError);
  try {
    await accion();
  } catch (error) {
    if (!volverAlIngreso(error)) mostrarError(elementoError, error.message);
  } finally {
    botones.forEach(b => { b.disabled = false; });
  }
}

export function alEnviar(formulario, elementoError, accion) {
  formulario.addEventListener('submit', evento => {
    evento.preventDefault();
    intentar(() => accion(Object.fromEntries(new FormData(formulario))), elementoError, [...formulario.querySelectorAll('button')]);
  });
}
