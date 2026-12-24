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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GifLinkTest {

    @Test
    fun recognizesEverySpelling() {
        listOf(
            "g:$ID",
            "https://giphy.com/gifs/$ID",
            "http://www.giphy.com/gifs/$ID/",
            "giphy.com/gifs/funny-cat-$ID",
            "https://media.giphy.com/media/$ID/giphy.gif",
            "https://media3.giphy.com/media/v1.Y2lkPTc5_Mz-k/$ID/200w.gif?cid=abc&ct=g",
            "https://i.giphy.com/media/$ID/giphy.webp",
            "i.giphy.com/$ID.gif",
            "  HTTPS://GIPHY.COM/gifs/$ID\n",
        )
            .forEach { assertEquals(GifLink(ID), GifLink.parse(it), it) }
    }

    @Test
    fun keepsTheLeadingMention() {
        assertEquals(GifLink(ID, "@[Ana Pérez]"), GifLink.parse("@[Ana Pérez] g:$ID"))
        assertEquals(GifLink(ID, "@!ffccee11"), GifLink.parse("@!ffccee11 https://giphy.com/gifs/$ID"))
    }

    @Test
    fun ignoresEverythingElse() {
        listOf(
            "",
            "hola",
            "mira https://giphy.com/gifs/$ID",
            "https://giphy.com/gifs/$ID jaja",
            "https://giphy.com.example.org/gifs/$ID",
            "https://example.org/giphy.com/gifs/$ID",
            "https://media.giphy.com.evil.net/media/$ID/giphy.gif",
            "https://giphy.com/search/cats",
            "g:no valid",
            "g:ab",
            "@[Ana]",
        )
            .forEach { assertNull(GifLink.parse(it), it) }
    }

    @Test
    fun buildsDownloadUrlsFromTheIdOnly() {
        val gif = GifLink.parse("https://media4.giphy.com/media/$ID/giphy.gif?cid=abc")!!

        assertEquals("https://media.giphy.com/media/$ID/200w.gif", gif.animatedUrl)
        assertEquals("https://media.giphy.com/media/$ID/200w_s.gif", gif.stillUrl)
    }

    @Test
    fun sendsALinkThatParsesBack() {
        assertEquals("https://giphy.com/gifs/$ID", GifLink.wireText(ID))
        assertEquals(GifLink(ID), GifLink.parse(GifLink.wireText(ID)))
    }

    @Test
    fun labelsOnlyGifsInPreviews() {
        assertEquals("GIF", GifLink.previewText(GifLink.wireText(ID)))
        assertEquals("@[Ana] GIF", GifLink.previewText("@[Ana] g:$ID"))
        assertEquals("hola", GifLink.previewText("hola"))
    }

    private companion object {
        const val ID = "JgWZYoIgjzsIQO8joZ"
    }
}
