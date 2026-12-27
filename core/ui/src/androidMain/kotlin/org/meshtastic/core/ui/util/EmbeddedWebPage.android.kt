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
package org.meshtastic.core.ui.util

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri

actual val isEmbeddedWebSupported: Boolean = true

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun EmbeddedWebPage(url: String, clickOnLoad: String?, modifier: Modifier) {
    val host = url.toUri().host
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams =
                    ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient =
                    object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            request.url.scheme != "https" || request.url.host != host

                        override fun onPageFinished(view: WebView, finishedUrl: String) {
                            clickOnLoad?.let { view.evaluateJavascript(clickWhenPresent(it), null) }
                        }
                    }
                loadUrl(url)
            }
        },
        onRelease = WebView::destroy,
    )
}

/**
 * Waits up to twenty seconds for the element, which the page draws after fetching its data, then clicks it once, a
 * moment later so the page has finished wiring it.
 */
private fun clickWhenPresent(selector: String): String =
    """
    (function() {
        if (window.meshtasticClick) return;
        var tries = 0;
        window.meshtasticClick = setInterval(function() {
            var target = document.querySelector('$selector');
            if (target) {
                clearInterval(window.meshtasticClick);
                setTimeout(function() { target.click(); }, 1000);
            } else if (++tries > 40) {
                clearInterval(window.meshtasticClick);
            }
        }, 500);
    })();
"""
        .trimIndent()
