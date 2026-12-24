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
package org.meshtastic.core.model

/**
 * A message that is a GIF. Only the Giphy [id] travels over the radio; every app downloads the image itself.
 *
 * The download URLs are always rebuilt from the id, so a received message can never make the app contact a host of the
 * sender's choosing.
 *
 * @property mention the `@[name]` or `@!hex` token that opened the message, empty when there was none.
 */
data class GifLink(val id: String, val mention: String = "") {

    /** The animated rendition, 200 px wide. */
    val animatedUrl: String
        get() = "$MEDIA_BASE_URL/$id/200w.gif"

    /** The animated rendition for search results, 100 px wide. */
    val animatedThumbnailUrl: String
        get() = "$MEDIA_BASE_URL/$id/100w.gif"

    /** The first frame only, for platforms that cannot animate a GIF. */
    val stillUrl: String
        get() = "$MEDIA_BASE_URL/$id/200w_s.gif"

    companion object {
        private const val MEDIA_BASE_URL = "https://media.giphy.com/media"
        private const val PREVIEW_LABEL = "GIF"

        private const val ID = """([A-Za-z0-9]{5,64})"""
        private const val SCHEME = """(?:https?://)?"""
        private const val QUERY = """(?:\?\S*)?"""

        private val MENTION_PREFIX = Regex("""^(@\[[^\]\n]+]|@![0-9a-fA-F]{8})\s+""")

        /** Every accepted spelling; the first capture group of each is the Giphy id. */
        private val FORMATS =
            listOf(
                // meshcore-open's compact form.
                Regex("""g:$ID"""),
                // The page link this app sends, with or without a title slug.
                Regex("""$SCHEME(?:www\.)?giphy\.com/gifs/(?:[\w-]*-)?$ID/?$QUERY""", RegexOption.IGNORE_CASE),
                // Direct media links, including the variant carrying a `v1.<token>` segment.
                Regex(
                    """$SCHEME(?:media\d*|i)\.giphy\.com/media/(?:v1\.[\w.=-]+/)?$ID/[\w.-]+$QUERY""",
                    RegexOption.IGNORE_CASE,
                ),
                Regex("""${SCHEME}i\.giphy\.com/$ID\.(?:gif|webp)$QUERY""", RegexOption.IGNORE_CASE),
            )

        /** The text to send for the GIF [id]: a link that also opens in apps that cannot show GIFs. */
        fun wireText(id: String): String = "https://giphy.com/gifs/$id"

        /** The GIF in [text], or null unless the whole message, after an optional mention, is one. */
        fun parse(text: String): GifLink? {
            val trimmed = text.trim()
            val mention = MENTION_PREFIX.find(trimmed)
            val body = trimmed.substring(mention?.range?.last?.plus(1) ?: 0)
            val id = FORMATS.firstNotNullOfOrNull { it.matchEntire(body)?.groupValues?.get(1) }
            return id?.let { GifLink(id = it, mention = mention?.groupValues?.get(1).orEmpty()) }
        }

        /** [text] as shown in one-line previews: a GIF link reads as "GIF". */
        fun previewText(text: String): String {
            val gif = parse(text) ?: return text
            return listOf(gif.mention, PREVIEW_LABEL).filter { it.isNotEmpty() }.joinToString(" ")
        }
    }
}
