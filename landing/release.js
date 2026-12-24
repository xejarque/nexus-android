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
// Points the button at the newest universal APK. Without an answer the link keeps opening the releases page.
fetch("https://api.github.com/repos/xejarque/nexus-android/releases/latest")
  .then((response) => (response.ok ? response.json() : null))
  .then((release) => {
    const apk = release?.assets.find((asset) => /-\d+(\.\d+)+\.apk$/.test(asset.name));
    if (!apk) return;
    const version = release.tag_name.replace("nexus-v", "");
    const button = document.getElementById("download");
    button.href = apk.browser_download_url;
    button.textContent = "Descargar " + version;
    document.getElementById("version").textContent =
      `APK universal, ${Math.round(apk.size / 1e6)} MB. Android 8.0 o posterior. Se instala junto a la app oficial.`;
  })
  .catch(() => {});
