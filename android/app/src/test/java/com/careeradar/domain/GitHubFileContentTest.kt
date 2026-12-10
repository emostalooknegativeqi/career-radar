package com.careeradar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Base64

class GitHubFileContentTest {

    private fun response(content: String?) = GitHubFileResponse(
        name = "latest.json",
        path = "data/latest.json",
        sha = "abc123",
        size = 42,
        url = "https://api.github.com/repos/o/r/contents/data/latest.json",
        htmlUrl = "https://github.com/o/r/blob/main/data/latest.json",
        gitUrl = "https://api.github.com/repos/o/r/git/blobs/abc123",
        downloadUrl = null,
        type = "file",
        content = content,
        encoding = "base64"
    )

    @Test
    fun decodificaBase64DaApiDoGitHub() {
        val json = """{"newJobs": 3}"""
        val encoded = Base64.getEncoder().encodeToString(json.toByteArray())
        // A API devolve o conteúdo com quebras de linha a cada 60 caracteres.
        val withBreaks = encoded.chunked(4).joinToString("\n")
        assertEquals(json, response(withBreaks).decodedContent())
    }

    @Test
    fun conteudoAusenteOuInvalido_retornaNullSemInventar() {
        assertNull(response(null).decodedContent())
        assertNull(response("!!! não é base64 !!!").decodedContent())
    }
}
