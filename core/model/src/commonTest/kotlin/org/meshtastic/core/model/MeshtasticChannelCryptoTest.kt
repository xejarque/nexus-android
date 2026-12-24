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

import okio.ByteString
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.toByteString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MeshtasticChannelCryptoTest {
    private val plain =
        (
            "6bc1bee22e409f96e93d7e117393172aae2d8a571e03ac9c9eb76fac45af8e51" +
                "30c81c46a35ce411e5fbc1191a0a52eff69f2445df4f9b17ad2b417be66c3710"
            )
            .decodeHex()
    private val counter = "f0f1f2f3f4f5f6f7f8f9fafbfcfdfeff".decodeHex().toByteArray()

    private fun ctr(key: String, data: ByteString) =
        Aes.ctr(key.decodeHex().toByteArray(), counter, data.toByteArray())?.toByteString()?.hex()

    @Test
    fun ctrMatchesNistVectorsWithA128BitKey() {
        val expected =
            "874d6191b620e3261bef6864990db6ce9806f66b7970fdff8617187bb9fffdff" +
                "5ae4df3edbd5d35e5b4f09020db03eab1e031dda2fbe03d1792170a0f3009cee"

        assertEquals(expected, ctr("2b7e151628aed2a6abf7158809cf4f3c", plain))
    }

    @Test
    fun ctrMatchesNistVectorsWithA256BitKey() {
        val expected =
            "601ec313775789a5b7a7f504bbf3d228f443e3ca4d62b59aca84e990cacaf5c5" +
                "2b0930daa23de94ce87017ba2d84988ddfc9c58db67aada613c2dd08457941a6"

        assertEquals(expected, ctr("603deb1015ca71be2b73aef0857d77811f352c073b6108d72d9810a30914dff4", plain))
    }

    @Test
    fun blocksMatchFips197WithA256BitKey() {
        val key = "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f".decodeHex().toByteArray()
        val block = "00112233445566778899aabbccddeeff".decodeHex()

        val cipher = Aes.encryptEcb(key, block.toByteArray())!!

        assertEquals("8ea2b7ca516745bfeafc49904b496089", cipher.toByteString().hex())
        assertEquals(block, Aes.decryptEcb(key, cipher)!!.toByteString())
        assertNull(Aes.encryptEcb(ByteArray(24), ByteArray(16)))
    }

    @Test
    fun theDefaultChannelHasTheFirmwaresHash() {
        assertEquals(0x08, MeshtasticChannelCrypto.channelHash("LongFast", "01".decodeHex()))
    }

    @Test
    fun keysAreExpandedAsTheFirmwareDoes() {
        val key = { psk: String -> MeshtasticChannelCrypto.expandedKey(psk.decodeHex()).hex() }

        assertEquals("", key("00"))
        assertEquals("d4f1bb3a20290759f0bcffabcf4e6901", key("01"))
        assertEquals("d4f1bb3a20290759f0bcffabcf4e6903", key("03"))
        assertEquals("aabb" + "00".repeat(14), key("aabb"))
        assertEquals("11".repeat(17) + "00".repeat(15), key("11".repeat(17)))
    }

    @Test
    fun theNonceIsPacketIdThenSenderLittleEndian() {
        val nonce = MeshtasticChannelCrypto.nonce(fromNode = 0x11223344, packetId = -2)

        assertEquals("feffffff000000004433221100000000", nonce.toByteString().hex())
    }
}
