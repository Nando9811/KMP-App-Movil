package com.mhealt.app.ui.consent

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.domain.model.consent.ConsentDocument

// Colores del prototipo Equilibria v8.
private val Teal = Color(0xFF2E9E7B)
private val TealDisabled = Color(0xFFB9D9CF)
private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val Background = Color(0xFFF6F5F1)
private val Border = Color(0xFFE2E0D8)

// Un ícono por tarjeta, en el mismo orden de ConsentDocument.summaryCards.
private val cardIcons: List<ImageVector> = listOf(
    Icons.Outlined.Science,
    Icons.Outlined.CalendarMonth,
    Icons.Outlined.BarChart,
    Icons.Outlined.Lock,
    Icons.Outlined.VerifiedUser,
    Icons.AutoMirrored.Outlined.ExitToApp,
    Icons.Outlined.Email
)

/**
 * Resumen del consentimiento (términos y privacidad). Se muestra antes de iniciar sesión.
 *
 * Muestra las tarjetas de [ConsentDocument.summaryCards] y las casillas de
 * [ConsentDocument.checkboxes]. "Acepto y continúo" solo se activa con todas
 * marcadas. "No acepto" pide confirmación y, si se confirma, llama a [onDecline]
 * sin guardar nada.
 *
 * @param onAccept se llama al aceptar con todas las casillas marcadas.
 * @param onDecline se llama cuando la persona confirma que no acepta.
 * @param onOpenDocument abre el documento completo.
 * @since 0.12.0
 */
@Composable
fun ConsentScreen(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenDocument: () -> Unit,
    modifier: Modifier = Modifier
) {
    val checkCount = ConsentDocument.checkboxes.size
    var checked by rememberSaveable { mutableStateOf(List(checkCount) { false }) }
    var showDeclineDialog by rememberSaveable { mutableStateOf(false) }
    val allChecked = checked.all { it }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {
        Text(
            text = ConsentDocument.SUMMARY_TITLE,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Ink
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = ConsentDocument.SUMMARY_INTRO, fontSize = 14.sp, color = Muted)
        Spacer(modifier = Modifier.height(8.dp))

        ConsentDocument.summaryCards.forEachIndexed { index, card ->
            SummaryCard(
                icon = cardIcons.getOrElse(index) { Icons.Outlined.Science },
                title = card.title,
                text = card.text
            )
        }

        Text(
            text = "Leer el documento completo",
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDocument)
                .padding(vertical = 12.dp),
            textAlign = TextAlign.Center,
            color = Teal,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline
        )

        HorizontalDivider(color = Border)
        Spacer(modifier = Modifier.height(4.dp))

        ConsentDocument.checkboxes.forEachIndexed { index, label ->
            CheckRow(
                label = label,
                checked = checked[index],
                onCheckedChange = { value ->
                    checked = checked.toMutableList().also { it[index] = value }
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onAccept,
            enabled = allChecked,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Teal,
                contentColor = Color.White,
                disabledContainerColor = TealDisabled,
                disabledContentColor = Color.White
            )
        ) {
            Text(text = "Acepto y continúo", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        TextButton(
            onClick = { showDeclineDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "No acepto", color = Muted)
        }
    }

    if (showDeclineDialog) {
        AlertDialog(
            onDismissRequest = { showDeclineDialog = false },
            title = { Text("¿No quieres continuar?") },
            text = {
                Text(
                    "Sin aceptar los términos y la privacidad no puedes " +
                            "usar Equilibria. No guardamos ningún dato tuyo. Puedes volver cuando quieras."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeclineDialog = false
                    onDecline()
                }) {
                    Text("Salir de la app")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineDialog = false }) {
                    Text("Volver a leer")
                }
            }
        )
    }
}

@Composable
private fun SummaryCard(icon: ImageVector, title: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Teal,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(text = text, fontSize = 13.sp, color = Ink, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = Teal)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = label, fontSize = 13.sp, color = Ink, lineHeight = 18.sp)
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun ConsentScreenPreview() {
    ConsentScreen(onAccept = {}, onDecline = {}, onOpenDocument = {})
}
