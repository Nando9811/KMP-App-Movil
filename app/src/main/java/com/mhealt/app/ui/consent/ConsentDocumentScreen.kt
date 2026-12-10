package com.mhealt.app.ui.consent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mhealt.app.domain.model.consent.ConsentDocument

// Colores del prototipo Equilibria v8.
private val Teal = Color(0xFF2E9E7B)
private val TealDark = Color(0xFF0F6E56)
private val Ink = Color(0xFF16303A)
private val Muted = Color(0xFF6B7680)
private val Background = Color(0xFFF6F5F1)

/**
 * Documento completo de los términos y la privacidad ([ConsentDocument.sections]).
 *
 * Se abre desde el resumen antes de iniciar sesión y desde Perfil.
 *
 * @param onBack vuelve a la pantalla anterior (también con el botón Atrás).
 * @param acceptedSubtitle texto con la fecha y la versión aceptadas, o `null`
 *   si todavía no se ha aceptado.
 * @since 0.12.0
 */
@Composable
fun ConsentDocumentScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    acceptedSubtitle: String? = null
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = Ink
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = ConsentDocument.TITLE,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Ink
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = acceptedSubtitle ?: "Versión ${ConsentDocument.VERSION}",
                fontSize = 12.sp,
                color = Muted
            )

            ConsentDocument.sections.forEach { section ->
                Text(
                    text = section.title,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TealDark
                )
                section.paragraphs.forEach { paragraph ->
                    BodyText(paragraph)
                }
                section.bullets.forEach { bullet ->
                    Row(modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                        Text(text = "•", fontSize = 14.sp, color = Ink)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = bullet, fontSize = 14.sp, color = Ink, lineHeight = 20.sp)
                    }
                }
                section.closing?.let { BodyText(it) }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Teal,
                    contentColor = Color.White
                )
            ) {
                Text(text = "Volver", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun BodyText(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(bottom = 6.dp),
        fontSize = 14.sp,
        color = Ink,
        lineHeight = 20.sp
    )
}

@Preview(showBackground = true, heightDp = 2400)
@Composable
private fun ConsentDocumentScreenPreview() {
    ConsentDocumentScreen(onBack = {})
}
