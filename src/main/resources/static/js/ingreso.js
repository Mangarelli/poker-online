import { $, alEnviar, api, carta, guardarSesion, html, mostrarError, pintar } from './comun.js';

const PANELES = { jugador: '/jugador.html', administrador: '/admin.html' };
const CUENTAS = [
  ['jugador', '1', '1', 'Ana, $ 1.000'], ['jugador', '2', '2', 'Bruno, $ 2.000'], ['jugador', '3', '3', 'Carla, $ 3.000'],
  ['jugador', '5', '5', 'Elena, $ 5.000'], ['jugador', '9', '9', 'Inés, $ 9.000'], ['administrador', '100', '100', 'Administración'],
];
const formulario = $('#formIngreso');

pintar('#abanico', ['10', 'J', 'Q', 'K', 'A'].map(valor => carta({ valor, palo: 'corazon' })));
pintar('#cuentas', CUENTAS.map(([, , , texto], i) => html`<button type="button" class="secundario" data-cuenta="${i}">${texto}</button>`));

mostrarError($('#error'), sessionStorage.getItem('mensajeIngreso'));
sessionStorage.removeItem('mensajeIngreso');

$('#cuentas').addEventListener('click', evento => {
  const boton = evento.target.closest('[data-cuenta]');
  if (!boton) return;
  const [rol, cedula, password] = CUENTAS[boton.dataset.cuenta];
  Object.entries({ rol, cedula, password }).forEach(([campo, valor]) => { formulario[campo].value = valor; });
  formulario.querySelector('.principal').focus();
});

alEnviar(formulario, $('#error'), async ({ rol, cedula, password }) => {
  const { token } = await api('/ingreso/' + rol, { cedula, password });
  guardarSesion(token);
  location.assign(PANELES[rol]);
});
