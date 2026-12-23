package com.lucasrech.thebill

import org.junit.Assert.assertEquals
import org.junit.Test

/** Confirma que os testes rodam no GitHub Actions. Será trocado pelos testes de parcelas. */
class SetupTest {
    @Test
    fun testesEstaoRodando() {
        assertEquals(4, 2 + 2)
    }
}
