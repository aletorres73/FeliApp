package com.feliapp.domain.model.finance

import com.feliapp.domain.model.customers.Customer
import com.feliapp.domain.model.order.OrderModel
import com.feliapp.domain.model.order.OrderStatus
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class CustomerShareSettings(
    val businessName: String = "",
    val includeBusinessName: Boolean = true,
    val paymentInfo: String = "",
    val includePaymentInfo: Boolean = true
)

private fun roundMoney2(value: Double): Double = round(value * 100.0) / 100.0

private fun roundQty3(value: Double): Double = round(value * 1000.0) / 1000.0

fun formatShareMoney(value: Double): String {
    val safe = if (value.isFinite()) roundMoney2(value) else 0.0
    val symbols = DecimalFormatSymbols(Locale("es", "AR")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    val hasDecimals = abs(safe - round(safe)) > 0.001
    val pattern = if (hasDecimals) "#,##0.00" else "#,##0"
    val formatted = DecimalFormat(pattern, symbols).format(safe)
    return "$ $formatted"
}

fun formatShareDate(
    timestampMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    if (timestampMs <= 0L) return "—"
    return Instant.ofEpochMilli(timestampMs)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
}

fun formatShareDateTime(
    timestampMs: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    if (timestampMs <= 0L) return "—"
    return Instant.ofEpochMilli(timestampMs)
        .atZone(zoneId)
        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}

private fun formatShareQty(qty: Float): String {
    val clean = roundQty3(qty.toDouble())
    val asLong = clean.toLong()
    val text = if (abs(clean - asLong.toDouble()) < 0.0001) {
        asLong.toString()
    } else {
        clean.toString()
    }
    return "${text}x"
}

fun normalizePhoneForWhatsApp(rawPhone: String?): String? {
    var digits = rawPhone.orEmpty().filter(Char::isDigit)
    if (digits.isEmpty()) return null

    if (digits.startsWith("00")) {
        digits = digits.drop(2)
    }
    if (digits.length < 7) return null

    if (digits.startsWith("549") && digits.length >= 12) {
        return digits
    }

    if (digits.startsWith("54")) {
        var rest = digits.drop(2)
        if (rest.startsWith("0")) {
            rest = rest.drop(1)
        }
        if (rest.isEmpty()) return null
        return if (rest.startsWith("9")) "54$rest" else "549$rest"
    }

    if (digits.startsWith("0")) {
        digits = digits.drop(1)
    }
    if (digits.length < 7) return null

    if (digits.length == 10) {
        return "549$digits"
    }
    if (digits.length == 11 && digits.startsWith("9")) {
        return "54$digits"
    }

    return digits
}

fun buildWhatsAppUrl(message: String, rawPhone: String? = null): String {
    val normalizedPhone = normalizePhoneForWhatsApp(rawPhone)
    val encodedText = URLEncoder.encode(message, StandardCharsets.UTF_8.name()).replace("+", "%20")
    return if (normalizedPhone != null) {
        "https://wa.me/$normalizedPhone?text=$encodedText"
    } else {
        "https://wa.me/?text=$encodedText"
    }
}

fun getCustomerPendingOrders(orders: List<OrderModel>): List<OrderModel> =
    orders
        .filter { order ->
            order.status != OrderStatus.CANCELLED && (order.total - order.payed) > BALANCE_EPSILON
        }
        .sortedByDescending { it.createdAt }

private fun MutableList<String>.appendBusinessHeader(settings: CustomerShareSettings) {
    val name = settings.businessName.trim()
    if (settings.includeBusinessName && name.isNotEmpty()) {
        add("*$name*")
    }
}

private fun MutableList<String>.appendPaymentInfoBlock(settings: CustomerShareSettings) {
    val info = settings.paymentInfo.trim()
    if (settings.includePaymentInfo && info.isNotEmpty()) {
        add("")
        add("Datos para transferencia:")
        add(info)
    }
}

fun formatOrderShareMessage(
    order: OrderModel,
    customer: Customer? = null,
    settings: CustomerShareSettings = CustomerShareSettings(),
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val isCancelled = order.status == OrderStatus.CANCELLED
    val orderLabel = if (order.id > 0) order.id.toString() else order.docId
    val total = order.total.coerceAtLeast(0.0)
    val payed = order.payed.coerceAtLeast(0.0)
    val pending = if (isCancelled) 0.0 else roundMoney2((total - payed).coerceAtLeast(0.0))

    val manualDiscount =
        order.discount.takeIf { it > 0.0 } ?: order.pricing?.manualDiscount?.takeIf { it > 0.0 }
        ?: 0.0
    val promoDiscount = (order.promotionDiscount ?: 0.0).takeIf { it > 0.0 }
        ?: order.pricing?.promotionDiscount?.takeIf { it > 0.0 } ?: 0.0
    val volumeDiscount = (order.pricing?.volumeDiscount ?: 0.0).takeIf { it > 0.0 } ?: 0.0
    val totalDiscount = roundMoney2(manualDiscount + promoDiscount + volumeDiscount)
    val itemsSum = roundMoney2(
        order.items.sumOf { item ->
            if (item.subtotal > 0.0) item.subtotal else item.unitPrice * item.quantity.toDouble()
        }
    )
    val grossSubtotal = roundMoney2(
        order.pricing?.grossSubtotal ?: if (itemsSum > total) itemsSum else total + totalDiscount
    )

    val lines = mutableListOf<String>()
    lines.appendBusinessHeader(settings)
    lines.add("*Comprobante de Venta #$orderLabel*${if (isCancelled) " (ANULADA)" else ""}")
    lines.add("Fecha: ${formatShareDateTime(order.createdAt, zoneId)}")
    if (customer != null) {
        lines.add("Cliente: ${customerFullName(customer)}")
    }

    lines.add("")
    lines.add("*Detalle:*")
    if (order.items.isEmpty()) {
        lines.add("• Sin artículos detallados")
    } else {
        order.items.forEach { item ->
            val itemSubtotal =
                if (item.subtotal > 0.0) item.subtotal else item.unitPrice * item.quantity.toDouble()
            lines.add(
                "• ${formatShareQty(item.quantity)} ${item.article} (${formatShareMoney(item.unitPrice)}) = ${
                    formatShareMoney(
                        itemSubtotal
                    )
                }"
            )
        }
    }

    lines.add("")
    if (totalDiscount > BALANCE_EPSILON && grossSubtotal > total) {
        lines.add("Subtotal: ${formatShareMoney(grossSubtotal)}")
        lines.add("Descuentos: -${formatShareMoney(totalDiscount)}")
    }
    lines.add("*Total: ${formatShareMoney(total)}*")

    if (isCancelled) {
        lines.add("Estado: Venta anulada")
    } else {
        lines.add("Abonado: ${formatShareMoney(payed)}")
        if (pending > BALANCE_EPSILON) {
            lines.add("*Saldo pendiente: ${formatShareMoney(pending)}*")
        } else {
            lines.add("Estado de pago: Pagado")
        }
    }

    lines.appendPaymentInfoBlock(settings)

    if (!isCancelled) {
        lines.add("")
        lines.add("¡Gracias por tu compra!")
    }

    return lines.joinToString("\n")
}

fun formatCustomerBalanceShareMessage(
    customer: Customer,
    orders: List<OrderModel>,
    settings: CustomerShareSettings = CustomerShareSettings(),
    hasMorePendingOrders: Boolean = false,
    nowMs: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault()
): String {
    val status = getCustomerBalanceStatus(customer.currentBalance)
    val balanceAbs = roundMoney2(abs(customer.currentBalance))

    val lines = mutableListOf<String>()
    lines.appendBusinessHeader(settings)
    lines.add("*Resumen de Cuenta*")
    lines.add("Cliente: ${customerFullName(customer)}")
    lines.add("Fecha: ${formatShareDate(nowMs, zoneId)}")
    lines.add("")

    when (status) {
        CustomerBalanceStatus.DEBTOR -> {
            lines.add("*Saldo pendiente total: ${formatShareMoney(balanceAbs)}*")
            val pendingOrders = getCustomerPendingOrders(orders)
            if (pendingOrders.isNotEmpty()) {
                lines.add("")
                lines.add("*Ventas con saldo pendiente:*")
                pendingOrders.forEach { order ->
                    val total = order.total.coerceAtLeast(0.0)
                    val payed = order.payed.coerceAtLeast(0.0)
                    val pending = roundMoney2((total - payed).coerceAtLeast(0.0))
                    val payedPart =
                        if (payed > BALANCE_EPSILON) " · Abonado ${formatShareMoney(payed)}" else ""
                    val orderLabel = if (order.id > 0) order.id.toString() else order.docId
                    lines.add(
                        "• Orden #$orderLabel (${
                            formatShareDate(
                                order.createdAt,
                                zoneId
                            )
                        }) — Total ${formatShareMoney(total)}$payedPart · Pendiente: *${
                            formatShareMoney(
                                pending
                            )
                        }*"
                    )
                }
                if (hasMorePendingOrders) {
                    lines.add("_(Se muestran las últimas ${pendingOrders.size} ventas pendientes)_")
                }
            }
            lines.appendPaymentInfoBlock(settings)
            lines.add("")
            lines.add("Quedamos a disposición ante cualquier consulta.")
        }

        CustomerBalanceStatus.CREDIT -> {
            lines.add("*Saldo a favor: ${formatShareMoney(balanceAbs)}*")
            lines.add("Tenés este monto disponible para usar en tu próxima compra.")
        }

        CustomerBalanceStatus.SETTLED -> {
            lines.add("*Estado de cuenta: Al día (${formatShareMoney(0.0)})*")
            lines.add("No registrás saldo pendiente a la fecha.")
        }
    }

    return lines.joinToString("\n")
}
