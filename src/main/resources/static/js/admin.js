import { $, alEnviar, api, escucharCambios, html, pintar, plata, prepararSalida, sinSuperponer, tabla, volverAlIngreso } from './comun.js';

/** La mesa elegida vive en la URL, así sobrevive a una recarga. */
const mesaElegida = () => Number(location.hash.slice(1));

const actualizar = sinSuperponer(async () => {
  const elegida = mesaElegida();
  const { nombre, recaudado, mesas } = await api('/admin/mesas');
  $('#nombre').textContent = nombre;
  $('#recaudado').textContent = plata(recaudado);
  pintar('#mesas', tabla(mesas, [
    ['Mesa', m => html`<a href="#${m.numero}" ${m.numero === elegida && html`aria-current="true"`}>Mesa ${m.numero}</a>`],
    ['Estado', m => html`<span class="estado ${m.estado.toLowerCase()}">${m.estado}</span>`],
    ['Jugadores', m => html`${m.jugadores.length} de ${m.requeridos}${m.jugadores.length > 0 && html`<small>${m.jugadores.join(', ')}</small>`}`],
    ['Luz', m => plata(m.apuestaBase), true],
    ['Comisión', m => m.comision + ' %', true],
    ['Manos', m => m.manos, true],
    ['Apostado', m => plata(m.apostado), true],
    ['Recaudado', m => plata(m.recaudado), true],
  ], 'Todavía no hay mesas.'));

  const mesa = mesas.find(m => m.numero === elegida);
  $('#historial').hidden = !mesa;
  if (mesa) {
    $('#tituloHistorial').textContent = `Manos de la mesa ${elegida}`;
    pintar('#manos', tabla((await api(`/admin/mesas/${elegida}/manos`)).reverse(), [
      ['Mano', m => m.numero],
      ['Estado', m => m.estado],
      ['Jugadores', m => m.jugadores, true],
      ['Apostado', m => plata(m.apostado), true],
      ['Ganador', m => m.ganador ?? '—'],
      ['Figura', m => m.figura ?? '—'],
    ], 'La mesa todavía no jugó ninguna mano.'));
  }
  $('#contenido').hidden = false;
});

alEnviar($('#formMesa'), $('#errorMesa'), async datos => {
  await api('/admin/mesas', Object.fromEntries(Object.entries(datos).map(([campo, valor]) => [campo, Number(valor)])));
  await actualizar();
});

prepararSalida();
const actualizarSinErrores = () => actualizar().catch(volverAlIngreso);
addEventListener('hashchange', actualizarSinErrores);
await actualizarSinErrores();
escucharCambios(actualizarSinErrores);
