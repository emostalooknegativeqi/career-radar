package com.careeradar.domain

import com.careeradar.model.PostSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun listaDeStrings_roundtrip() {
        val original = listOf("revisão", "preparação de originais")
        val stored = converters.fromStringList(original)
        assertEquals(original, converters.toStringList(stored))
    }

    @Test
    fun listaDeStrings_nulaOuIlegivel_viraVazia() {
        assertTrue(converters.toStringList(null).isEmpty())
        assertTrue(converters.toStringList("").isEmpty())
        assertTrue(converters.toStringList("isso nao é json").isEmpty())
    }

    @Test
    fun listaDeFontes_roundtrip() {
        val original = listOf(PostSource(title = "PublishNews", url = "https://exemplo.com", date = "2026-12-09"))
        val stored = converters.fromPostSourceList(original)
        assertEquals(original, converters.toPostSourceList(stored))
        assertTrue(converters.toPostSourceList(null).isEmpty())
    }
}
