package com.lucasrech.thebill.ui.nav

import java.io.Serializable

/** Serializable para a pilha poder ser guardada com rememberSaveable. */
sealed interface Screen : Serializable {
    data object Home : Screen
    data object Purchases : Screen
    data object Sales : Screen
    data object Stock : Screen
    data object CashFlow : Screen
    data object Calendar : Screen
    data object More : Screen
    data object Report : Screen

    data object Cards : Screen
    data class CardEdit(val id: Long = 0) : Screen
    data class PurchaseDetail(val id: Long) : Screen
    data class PurchaseEdit(val id: Long = 0) : Screen
    data object Invoices : Screen

    /** [month] no formato AAAA-MM. */
    data class InvoiceDetail(val cardId: Long, val month: String) : Screen
    data class ProductEdit(val id: Long = 0) : Screen
    data class SaleDetail(val id: Long) : Screen
    data object SaleNew : Screen
    data object Expenses : Screen
    data class ExpenseEdit(val id: Long = 0) : Screen
    data object Settings : Screen
}
