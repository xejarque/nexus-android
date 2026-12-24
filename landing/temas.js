/*
 * Copyright (c) 2026 Jentastic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
// La página usa la paleta y la captura del tema elegido. En "Todo lo que hace", el móvil enseña los paquetes.
const foto = document.getElementById("foto");
const pie = document.getElementById("pie");
const botones = [...document.querySelectorAll("[data-t]")];
const funciones = document.getElementById("funciones");
const ancho = matchMedia("(min-width: 861px)");
let paquetes = false;

function pintar() {
  const tema = document.documentElement.dataset.tema;
  foto.src = paquetes ? "img/paquetes.webp" : `img/tema-${tema}.webp`;
  foto.alt = paquetes ? "Lista de paquetes de radio en MeshtaCore" : "Lista de nodos de MeshtaCore con batería, distancia y señal";
  pie.textContent = paquetes ? "Lista de paquetes, con el tráfico según llega." : botones.find((b) => b.dataset.t === tema).dataset.pie;
}

for (const boton of botones) {
  boton.addEventListener("click", () => {
    document.documentElement.dataset.tema = boton.dataset.t;
    for (const otro of botones) otro.setAttribute("aria-pressed", String(otro === boton));
    paquetes = false;
    pintar();
  });
}

new IntersectionObserver(
  ([entrada]) => {
    const ahora = ancho.matches && entrada.isIntersecting;
    if (ahora === paquetes) return;
    paquetes = ahora;
    pintar();
  },
  { rootMargin: "-45% 0px -45% 0px" },
).observe(funciones);
