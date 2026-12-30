# Mano Brava: póker de cinco cartas en línea

[![CI](https://github.com/Mangarelli/poker-online/actions/workflows/ci.yml/badge.svg)](https://github.com/Mangarelli/poker-online/actions/workflows/ci.yml)

Póker multijugador en tiempo real, hecho con Java 17 y Spring Boot. Se juega entre varias personas, cada una desde su navegador, o contra rivales automáticos.

![Final de una mano, con las cartas a la vista](docs/final.png)

## Qué hace

**Jugadores**
- Eligen una mesa abierta, que arranca sola cuando se ocupa el último lugar, o juegan en el momento contra 1 a 4 bots.
- Apuestan, pagan o pasan, cambian de 0 a 5 cartas y ven el resultado sin recargar la página.
- Tienen 45 segundos por decisión. Si alguien se desconecta, la partida sigue.
- Pueden recargar la página y seguir en la misma mano.

**Administradores**
- Crean mesas con su cantidad de jugadores, luz y comisión.
- Siguen en vivo el estado de cada mesa, lo apostado, lo recaudado y el historial de manos.

| Cambio de cartas | Panel de administración |
|---|---|
| ![Cambio de cartas](docs/cambio.png) | ![Panel de administración](docs/admin.png) |

| Ingreso | En el celular |
|---|---|
| ![Pantalla de ingreso](docs/ingreso.png) | <img src="docs/movil.png" alt="La mesa en un celular" width="260"> |

## Cómo ejecutarlo

Solo hace falta un JDK 17 o superior.

```bash
./mvnw spring-boot:run      # en Windows: mvnw.cmd spring-boot:run
```

Después abrí <http://localhost:8080>. Los datos son ficticios, viven en memoria y vuelven al inicio con cada arranque.

| Rol | Cédula | Contraseña |
|---|---|---|
| Jugador | `1` a `9` (saldo de $ 1.000 a $ 9.000) | la misma cédula |
| Jugador sin fichas | `0` | `0` |
| Administrador | `100` | `100` |
| Administrador | `200` | `101` |

Cada pestaña tiene su propia sesión, así que se puede probar una mesa completa en un solo navegador. Los navegadores limitan las conexiones simultáneas a un mismo sitio: para usar más de 5 pestañas, abrí el resto en otro navegador.

## Reglas

1. Cada jugador pone la luz y recibe cinco cartas.
2. Cualquiera puede abrir la apuesta, sin orden de turnos. El resto paga o queda afuera. Si todos pasan, el pozo se acumula para la mano siguiente.
3. Quienes siguen cambian las cartas que quieran.
4. Gana la mejor figura y se lleva el pozo, menos la comisión de la mesa. Los empates se resuelven por el valor de las cartas y, por último, por el palo: corazón, diamante, trébol y pique.

La mesa termina cuando queda un solo jugador.

## Diseño

```
dominio/          reglas del juego, sin dependencias de Spring
  estado/         etapas de una mano
  figura/         figuras y comparación de manos
servicios/        usuarios, mesas y la fachada que los reúne
web/              API REST, sesiones y avisos en tiempo real
static/           interfaz en HTML, CSS y JavaScript, sin frameworks
```

- **State:** cada etapa de la mano (`EsperandoApuesta`, `ApuestaIniciada`, `PidiendoCartas`, `Terminada`) define qué jugadas permite y cuál es la siguiente.
- **Polimorfismo en las figuras:** para agregar una se crea una subclase de `Figura` y se suma a la lista del evaluador.
- **Observer:** las mesas avisan sus cambios a la fachada, y de ahí llegan a los navegadores por Server-Sent Events.
- **Fachada:** único punto de entrada a la lógica. Procesa las jugadas de a una para evitar conflictos.
- **Cartas ajenas protegidas:** el servidor solo envía las cartas que cada jugador tiene derecho a ver, así que no se pueden espiar desde el navegador.

## Tests

```bash
./mvnw verify
```

Cubren las figuras y sus desempates, las reglas de la mesa, la API y la privacidad de las cartas. Uno de ellos juega 300 partidas al azar y comprueba, después de cada jugada, que no se cree ni se pierda dinero.

## Origen

Nació como obligatorio de Diseño y Desarrollo de Aplicaciones, una aplicación de escritorio en Java Swing que quedó sin terminar. Esta versión conserva el diseño por capas y los patrones de aquella, completa las reglas y reemplaza la interfaz por una web.
