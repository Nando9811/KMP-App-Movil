package com.mhealt.app.ui.progress

import androidx.compose.foundation.Image
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.Instant
import com.mhealt.app.domain.model.pet.PetType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.layout.fillMaxSize
import com.mhealt.app.ui.components.PetPortrait
import com.mhealt.app.ui.components.BadgeIcon
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.ui.components.StreakCard
import com.mhealt.app.ui.components.petImage

private val Gold = Color(0xFFE0A100)
private val GoldLight = Color(0xFFFFF3D6)

/**
 * Subpestaña Mascota de Progreso.
 * Muestra el erizo con su nombre y ánimo, el nivel, los puntos acumulados,
 * las insignias y cómo se decide el ánimo (solo por el uso frente al límite).
 *
 * Desde 0.13.0 muestra la mascota elegida con sus accesorios, un acceso a la tienda
 * y un ícono propio para cada insignia.
 *
 * @param onOpenShop abre la tienda de la mascota.
 * @param onEditPetName abre la ventana para cambiar el nombre (antes estaba en Inicio).
 * @since 0.8.0
 */
@Composable
fun PetTab(
    uiState: ProgressUiState,
    onOpenShop: () -> Unit = {},
    onEditPetName: () -> Unit = {}
) {
    var selectedBadge by remember { mutableStateOf<Badge?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PetHeader(uiState, onEditPetName)
        ShopButton(onOpenShop)
        LevelCard(uiState)
        StreakCard()
        BadgesSection(uiState, onSelect = { selectedBadge = it })
        MoodRules(current = uiState.mood)
    }

    selectedBadge?.let { badge ->
        BadgeDetailDialog(
            badge = badge,
            earned = badge in uiState.earnedBadges,
            unlockedAt = uiState.earnedBadges[badge],
            onDismiss = { selectedBadge = null }
        )
    }
}

@Composable
private fun PetHeader(uiState: ProgressUiState, onEditPetName: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val appearance by PetAppearanceStore.appearance(LocalContext.current).collectAsState()
        PetPortrait(
            mood = uiState.mood,
            appearance = appearance,
            size = 150.dp,
            halo = MaterialTheme.colorScheme.surfaceVariant,
            animate = false,
            contentDescription = "${appearance.pet.label} ${uiState.mood.label}"
        )
        Text(
            text = "${uiState.petName} · ${uiState.mood.label}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        // Nombre de la mascota: bloqueado hasta ganar "Primer paso" (antes en Inicio).
        if (uiState.canNamePet) {
            TextButton(onClick = onEditPetName) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (uiState.hasCustomPetName) "Cambiar el nombre"
                    else "Ponle nombre a tu ${appearance.pet.label.lowercase()}"
                )
            }
        } else {
            Text(
                text = "🔒 Gana la insignia Primer paso para ponerle nombre.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = if (uiState.hasUsageData) uiState.mood.message
            else "Aún no hay uso registrado hoy.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// Acceso a la tienda: accesorios, fondos y otras mascotas.
@Composable
private fun ShopButton(onOpenShop: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenShop),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE4F4EE))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color(0xFF2E9E7B))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Tienda y mascotas", fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Viste a tu mascota, cambia el fondo o elige otra",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun LevelCard(uiState: ProgressUiState) {
    val progress = uiState.level
    val next = progress.level.next

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = GoldLight)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${uiState.totalPoints} puntos acumulados",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "Nivel ${progress.level.number} · ${progress.level.title}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )

            LinearProgressIndicator(
                progress = { progress.fraction },
                color = Gold,
                trackColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Text(
                text = if (next == null) "¡Llegaste al nivel máximo!"
                else "Faltan ${progress.pointsToNext} pts para Nivel ${next.number} · ${next.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BadgesSection(uiState: ProgressUiState, onSelect: (Badge) -> Unit) {
    val earnedCount = uiState.earnedBadges.size

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "INSIGNIAS · $earnedCount de ${Badge.entries.size}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Toca una insignia para ver cómo se gana.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Cuadrícula de 3 columnas (sin LazyGrid para poder usar el scroll de la pestaña).
        Badge.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { badge ->
                    BadgeTile(
                        badge = badge,
                        earned = badge in uiState.earnedBadges,
                        onClick = { onSelect(badge) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // Completa la fila si quedan menos de 3.
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// Todas las tarjetas miden lo mismo: ícono y nombre (hasta dos líneas). El detalle se ve al tocarla.
@Composable
private fun BadgeTile(badge: Badge, earned: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .height(BADGE_TILE_HEIGHT)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (earned) GoldLight else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
        ) {
            BadgeMedal(badge = badge, earned = earned, size = 48.dp)
            Text(
                text = badge.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (earned) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Ícono de la insignia en un círculo, con un candado pequeño si está bloqueada.
@Composable
private fun BadgeMedal(badge: Badge, earned: Boolean, size: Dp) {
    Box(contentAlignment = Alignment.BottomEnd) {
        BadgeIcon(
            badge = badge,
            earned = earned,
            modifier = Modifier
                .size(size)
                .background(Color.White.copy(alpha = 0.7f), CircleShape)
                .padding(size * 0.15f)
        )
        if (!earned) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Bloqueada",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .size(size * 0.38f)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(2.dp)
            )
        }
    }
}

// Detalle de una insignia: ícono y nombre grandes, cómo se gana y, si ya la tiene, cuándo la ganó.
@Composable
private fun BadgeDetailDialog(badge: Badge, earned: Boolean, unlockedAt: Long?, onDismiss: () -> Unit) {
    val unlocksPet = PetType.entries.firstOrNull { it.unlockBadge == badge }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BadgeMedal(badge = badge, earned = earned, size = 110.dp)
                Text(
                    text = badge.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (earned) "🏅 Ganada" else "🔒 Bloqueada",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (earned) Gold else MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Cómo se gana",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = badge.requirement + ".",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                if (unlocksPet != null) {
                    Text(
                        text = "Desbloquea al ${unlocksPet.label.lowercase()}.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (earned) {
                    Text(
                        text = unlockedAt?.let { "Obtenida el ${formatBadgeDate(it)}" } ?: "Obtenida hace un momento",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    )
}

// "9 de diciembre de 2026"
private fun formatBadgeDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-CO")))

private val BADGE_TILE_HEIGHT = 128.dp

// Explica la regla real del ánimo: solo el uso de hoy frente al límite diario.
@Composable
private fun MoodRules(current: PetMood) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "¿CÓMO SE DECIDE SU ÁNIMO?",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        listOf(
            PetMood.FELIZ to "Usaste menos del 80 % de tu límite diario.",
            PetMood.NORMAL to "Vas entre el 80 % y el 100 % de tu límite.",
            PetMood.PREOCUPADO to "Te quedan 30 minutos o menos para tu límite.",
            PetMood.TRISTE to "Llegaste a tu límite diario o lo superaste.",
            PetMood.CONFUNDIDO to "Todavía no hay datos de uso de hoy."
        ).forEach { (mood, rule) ->
            val isCurrent = mood == current
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(petImage(mood)),
                        contentDescription = null,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(mood.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = rule,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Text(
            text = "Los puntos no cambian su ánimo: sirven para subir de nivel y ganar insignias.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}