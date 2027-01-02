# El Tesoro del Barco (0.2.0, armas)

Mod de Fabric para Minecraft 26.2. Incluye roles, rondas, victorias, revólver y cuchillo.
Hay que instalarlo en el servidor y en todos los jugadores, junto con Fabric API.

## Comandos
- `/barco listo` y `/barco salir`: unirse o salir de la ronda.
- Operadores: `/barco iniciar`, `/barco parar`, `/barco min <n>`,
  `/barco asesinos <n>`, `/barco cuidadores <n>`,
  `/barco modo <sintiempo|evacuacion>`, `/barco bote` (zona de escape donde estás).

Prueba rápida con 2 cuentas: `/barco min 2`, ambos `/barco listo`.
La ronda empieza sola. Las opciones se reinician al apagar el servidor.

## Armas
- Revólver: clic derecho para apuntar, izquierdo para disparar.
- Cuchillo: mantén clic derecho 1 segundo y suelta cerca del objetivo.
- `/barco cooldown_revolver <segundos>` y `/barco cooldown_cuchillo <segundos>`.

## Misiones y cordura
1. Párate en cada lugar y marca el punto: `/barco mapa motor` (también trapear, cocinar,
   radio, carga, comer, dormir). `/barco mapa borrar` los elimina.
2. En la ronda, el panel muestra tus 2 misiones con flecha y distancia.
3. Para cumplir una, agáchate una vez junto al punto y completa el minijuego.

## Alcantarillas (solo el Asesino)
- Colócalas en creativo: `/give @s tesoro_barco:alcantarilla`.
- Clic derecho para entrar; agáchate para salir. Espera de 5 s antes de volver a entrar.
- Dentro eres invisible, no te mueves ni atacas, y no te pueden dañar.
- Tecla M: mapa de conductos. El viaje tarda de 2 a 8 s según la distancia.
- Las rejillas se registran al hacerles clic derecho una vez (hazlo tras colocarlas).
- Modelo para Blockbench: `modelos/alcantarilla.bbmodel`.

## Tiendas
- Tecla B durante la ronda. Tripulación: linterna, comida, soda, silbato.
- Asesino: cuchillo (ya no empieza con él), granada, paralizador, apagón.
