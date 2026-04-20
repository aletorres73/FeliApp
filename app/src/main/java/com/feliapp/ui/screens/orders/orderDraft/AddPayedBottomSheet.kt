package com.feliapp.ui.screens.orders.orderDraft

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imeNestedScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feliapp.domain.model.order.OrderPayStatus
import com.feliapp.domain.model.order.PaymentMethod
import com.feliapp.ui.viewmodel.OrderViewModel
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
fun AddPayedBottomSheet(
//    vm: OrderViewModel,
    overlay: OrderViewModel.OrderOverlay.ConfirmOrder,
    clearOverlay: () -> Unit,
    commitOrder: (status: OrderPayStatus, amountPaid: Float, paymentMethod: PaymentMethod?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val scopeModal = rememberCoroutineScope()

    ModalBottomSheet(
        modifier = Modifier.imeNestedScroll(),
        onDismissRequest = {
            scopeModal.launch {
                sheetState.hide()
                clearOverlay()
            }
        },
        sheetState = sheetState
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            var payed by remember { mutableStateOf("") }
            val focusRequester = remember { FocusRequester() }
            var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }

//            val subtotal = overlay.draft.subtotal
            val total = overlay.draft.total

            // Estado derivado: cálculo automático del vuelto
            val change by remember(payed, total) {
                derivedStateOf {
                    val paidFloat = payed.toFloatOrNull() ?: 0f
                    paidFloat - total
                }
            }

            Text(
                text = "Agregar monto a pagar",
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = "Total: $${"%.2f".format(total)}",
                style = MaterialTheme.typography.bodyLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                InputChip(
                    onClick = { paymentMethod = PaymentMethod.CASH },
                    label = { Text("Efectivo") },
                    selected = paymentMethod == PaymentMethod.CASH
                )
                InputChip(
                    onClick = { paymentMethod = PaymentMethod.TRANSFER },
                    label = { Text("Transferencia") },
                    selected = paymentMethod == PaymentMethod.TRANSFER
                )
            }

            OutlinedTextField(
                value = payed,
                onValueChange = { newValue ->
                    // Permite vacío o solo un punto decimal
                    if (newValue.isEmpty() || newValue.count { it == '.' } <= 1) {
                        payed = newValue
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                prefix = { Text("$") },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    textAlign = TextAlign.Center,
                    fontSize = MaterialTheme.typography.headlineSmall.fontSize
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp)
            )

            // Mostrar vuelto o faltante solo si hay algo escrito
            if (payed.isNotEmpty()) {
                Text(
                    text = if (change >= 0f)
                        "Vuelto: $${"%.2f".format(change)}"
                    else
                        "Faltan: $${"%.2f".format(-change)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (change >= 0f)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }

            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val paid = payed.toFloatOrNull()

                    if (paid != null && paid >= 0f) {

                        commitOrder(
                            overlay.payStatus,
                            paid,
                            paymentMethod
                        )
                    }
                },
                enabled = payed.toFloatOrNull() != null
            ) {
                Text("Aceptar")
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
