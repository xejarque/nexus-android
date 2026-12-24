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
// La página usa la paleta y las capturas del tema elegido.
const fotos = document.querySelectorAll(".foto");
const botones = [...document.querySelectorAll("[data-t]")];

function elegir(tema) {
  if (!botones.some((b) => b.dataset.t === tema)) return;
  document.documentElement.dataset.tema = tema;
  for (const b of botones) b.setAttribute("aria-pressed", String(b.dataset.t === tema));
  for (const f of fotos) f.src = `img/tema-${tema}.webp`;
  try {
    localStorage.setItem("meshtacore-web-tema", tema);
  } catch {}
}

for (const b of botones) b.addEventListener("click", () => elegir(b.dataset.t));
try {
  elegir(localStorage.getItem("meshtacore-web-tema"));
} catch {}
