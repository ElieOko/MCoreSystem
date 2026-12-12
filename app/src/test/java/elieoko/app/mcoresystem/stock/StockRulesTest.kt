package elieoko.app.mcoresystem.stock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockRulesTest {
    @Test
    fun parseAmountAllowsZeroAndRejectsNegative() {
        assertEquals(0.0, StockRules.parseAmount("")!!, 0.0)
        assertEquals(0.0, StockRules.parseAmount("0")!!, 0.0)
        assertEquals(12.5, StockRules.parseAmount("12,5")!!, 0.0001)
        assertNull(StockRules.parseAmount("-1"))
        assertNull(StockRules.parseAmount("abc"))
    }

    @Test
    fun parseQuantityAcceptsCommaAndDot() {
        assertEquals(2.5, StockRules.parseQuantity("2,5")!!, 0.0001)
        assertEquals(10.0, StockRules.parseQuantity("10")!!, 0.0001)
        assertNull(StockRules.parseQuantity("0"))
        assertNull(StockRules.parseQuantity("-3"))
        assertNull(StockRules.parseQuantity("abc"))
    }

    @Test
    fun cannotGiveMoreThanCentralStock() {
        assertNull(StockRules.giveError(central = 10.0, requested = 4.0))
        assertEquals(
            "Stock central insuffisant (3 disponible)",
            StockRules.giveError(central = 3.0, requested = 5.0)
        )
    }

    @Test
    fun cannotTakeMoreThanMiniStock() {
        assertNull(StockRules.takeFromMiniError(available = 2.0, requested = 2.0))
        assertEquals(
            "Mini-stock insuffisant (1 disponible)",
            StockRules.takeFromMiniError(available = 1.0, requested = 4.0)
        )
    }

    @Test
    fun subtractClearsDust() {
        assertEquals(0.0, StockRules.subtract(5.0, 5.0), 0.0)
        assertEquals(1.5, StockRules.subtract(4.0, 2.5), 0.0001)
    }

    @Test
    fun formatWholeNumbersWithoutDecimals() {
        assertEquals("12", StockRules.formatQty(12.0))
        assertEquals("1,50", StockRules.formatQty(1.5))
    }

    @Test
    fun usernameRejectsShortOrSpacedValues() {
        assertNull(StockRules.normalizeUsername("ab"))
        assertNull(StockRules.normalizeUsername("jean paul"))
        assertEquals("jean", StockRules.normalizeUsername(" jean "))
    }

    @Test
    fun duplicateArticleNameIsDetectedInTheSameSpace() {
        val existing = listOf("Pain", "Eau minérale")
        assertTrue(StockRules.nameTaken(existing, "pain"))
        assertTrue(StockRules.nameTaken(existing, "  EAU MINÉRALE "))
        assertTrue(StockRules.namesMatch("Pain", " pain "))
        assertFalse(StockRules.nameTaken(existing, "Riz"))
        assertFalse(StockRules.nameTaken(existing, "   "))
        assertEquals(
            "Cet article « Pain » existe déjà dans cet espace.",
            StockRules.duplicateArticleMessage("Pain")
        )
    }

    @Test
    fun articleFormExplainsDuplicateAndInvalidValues() {
        val existing = listOf("Pain")
        assertTrue(
            StockRules.articleFormError("", "1", "10", existing, true)!!
                .contains("Cette information n'est pas correcte")
        )
        assertEquals(
            "Cet article « Pain » existe déjà dans cet espace.",
            StockRules.articleFormError("pain", "1", "10", existing, true)
        )
        assertTrue(
            StockRules.articleFormError("Riz", "abc", "10", existing, true)!!
                .contains("quantité initiale")
        )
        assertNull(StockRules.articleFormError("Riz", "0", "10", existing, true))
        assertNull(StockRules.articleFormError("Riz", "", "10", existing, true))
    }

    @Test
    fun initialQuantityAllowsZero() {
        assertEquals(0.0, StockRules.parseInitialQuantity("")!!, 0.0)
        assertEquals(0.0, StockRules.parseInitialQuantity("0")!!, 0.0)
        assertEquals(4.5, StockRules.parseInitialQuantity("4,5")!!, 0.0001)
        assertNull(StockRules.parseInitialQuantity("-1"))
    }

    @Test
    fun livreurFormExplainsTakenLogin() {
        val error = StockRules.livreurFormError("Jean", "mars", "secret", true, listOf("mars"))
        assertEquals("Cet identifiant « mars » existe déjà dans cet espace.", error)
        assertNull(StockRules.livreurFormError("Jean", "mars", "secret", true, listOf("mars"), "mars"))
        assertTrue(StockRules.livreurFormError("", "mars", "secret", true, emptyList())!!.contains("Cette information n'est pas correcte"))
    }

    @Test
    fun productWithZeroQuantityCanBeDeleted() {
        assertNull(StockRules.productDeleteError("Pain", 0.0, 0.0, "pièce"))
        assertTrue(StockRules.productDeleteError("Pain", 2.0, 0.0, "pièce")!!.contains("dépôt contient encore"))
        assertTrue(StockRules.productDeleteError("Pain", 0.0, 1.0, "pièce")!!.contains("chez les livreurs"))
    }

    @Test
    fun orderBecomesDeliveredOnlyWhenEveryLineIsCovered() {
        assertEquals(
            "EN_LIVRAISON",
            StockRules.nextOrderStatus(listOf(5.0 to 2.0, 1.0 to 1.0))
        )
        assertEquals(
            "LIVREE",
            StockRules.nextOrderStatus(listOf(5.0 to 5.0, 1.0 to 2.0))
        )
    }
}
