package com.careeradar.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpportunityTest {

    private fun opp(discovered: String?, status: String = "nova") = Opportunity(
        id = "t1",
        title = "Estágio editorial",
        discoveredDate = discovered,
        status = status
    )

    @Test
    fun nova_quandoDescobertaNaUltimaSemana() {
        assertTrue(opp("2026-12-09").isNew("2026-12-10"))
        assertTrue(opp("2026-12-03").isNew("2026-12-10")) // limite: há exatamente 7 dias
    }

    @Test
    fun naoNova_quandoAntigaFuturaOuSemData() {
        assertFalse(opp("2026-12-01").isNew("2026-12-10"))
        assertFalse(opp("2026-12-12").isNew("2026-12-10"))
        assertFalse(opp(null).isNew("2026-12-10"))
        assertFalse(opp("").isNew("2026-12-10"))
    }

    @Test
    fun expiradaNuncaEhNova() {
        assertFalse(opp("2026-12-10", status = "expirada").isNew("2026-12-10"))
        assertFalse(opp("2026-12-10", status = "indisponível").isNew("2026-12-10"))
    }
}
