package com.mhealt.app.ui.shop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.domain.model.PetMood
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.CosmeticSlot
import com.mhealt.app.domain.model.pet.PetType
import com.mhealt.app.ui.components.PetPortrait
import com.mhealt.app.ui.components.cosmeticDrawable
import com.mhealt.app.ui.components.petImage

private val Gold = Color(0xFFE0A100)
private val GoldLight = Color(0xFFFFF3D6)
private val Teal = Color(0xFF2E9E7B)
private val TealLight = Color(0xFFE4F4EE)
private val Halo = Color(0xFFE4F4EE)

/**
 * Tienda de la mascota: elegir mascota (erizo, gato o perro) y comprar o ponerse
 * accesorios (gorros, gafas, prendas y fondos) con los puntos.
 *
 * Gastar puntos no baja el nivel: el nivel se calcula con los puntos ganados.
 *
 * @param onBack vuelve a Progreso.
 * @since 0.13.0
 */
@Composable
fun ShopScreen(
    onBack: () -> Unit,
    shopViewModel: ShopViewModel = viewModel()
) {
    val uiState by shopViewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var toBuy by remember { mutableStateOf<Cosmetic?>(null) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbar.showSnackbar(it)
            shopViewModel.clearMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
                Text(
                    text = "Tienda",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                PointsChip(uiState.shop.availablePoints)
            }

            // Vista previa con lo que lleva puesto.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PetPortrait(
                    mood = PetMood.FELIZ,
                    appearance = uiState.shop.appearance,
                    size = 170.dp,
                    halo = Halo,
                    animate = false,
                    contentDescription = "Vista previa de tu mascota"
                )
            }

            if (uiState.loadError) {
                Text(
                    text = "No se pudo cargar la tienda. Inténtalo de nuevo.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = shopViewModel::refresh) { Text("Reintentar") }
            }

            SectionTitle("TU MASCOTA")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetType.entries.forEach { pet ->
                    PetOption(
                        pet = pet,
                        selected = uiState.shop.appearance.pet == pet,
                        unlocked = pet.isUnlocked(uiState.earnedBadges),
                        onClick = { shopViewModel.selectPet(pet) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionTitle("ACCESORIOS")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CosmeticSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = uiState.slot == slot,
                        onClick = { shopViewModel.selectSlot(slot) },
                        label = { Text(slot.label) }
                    )
                }
            }

            Cosmetic.entries.filter { it.slot == uiState.slot }.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { item ->
                        val owned = item in uiState.shop.owned
                        ItemTile(
                            item = item,
                            owned = owned,
                            equipped = uiState.shop.appearance[item.slot] == item,
                            affordable = uiState.shop.availablePoints >= item.price,
                            enabled = !uiState.isLoading && !uiState.isBusy && !uiState.loadError,
                            onClick = { if (owned) shopViewModel.toggle(item) else toBuy = item },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            Text(
                text = "Gana puntos con tareas, pausas, respiraciones y cumpliendo tu límite. " +
                        "Gastarlos no baja tu nivel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    toBuy?.let { item ->
        val available = uiState.shop.availablePoints
        val affordable = available >= item.price
        AlertDialog(
            onDismissRequest = { toBuy = null },
            title = { Text(item.title) },
            text = {
                Text(
                    if (affordable) "¿Comprarlo por ${item.price} pts? Te quedarán ${available - item.price} pts."
                    else "Cuesta ${item.price} pts y tienes $available. Te faltan ${item.price - available} pts."
                )
            },
            confirmButton = {
                if (affordable) {
                    Button(onClick = { shopViewModel.buy(item); toBuy = null }) { Text("Comprar") }
                } else {
                    TextButton(onClick = { toBuy = null }) { Text("Entendido") }
                }
            },
            dismissButton = if (affordable) {
                { TextButton(onClick = { toBuy = null }) { Text("Cancelar") } }
            } else null
        )
    }
}

@Composable
private fun PointsChip(points: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GoldLight)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = Gold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(4.dp))
        Text("$points pts", fontWeight = FontWeight.Bold, color = Color(0xFF8A6200))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PetOption(
    pet: PetType,
    selected: Boolean,
    unlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        border = if (selected) BorderStroke(2.dp, Teal) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) TealLight else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(petImage(PetMood.FELIZ, pet)),
                    contentDescription = pet.label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(240f / 200f)
                        .alpha(if (unlocked) 1f else 0.35f)
                )
                if (!unlocked) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = "Bloqueado",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color.White.copy(alpha = 0.85f), CircleShape)
                            .padding(5.dp)
                    )
                }
            }
            Text(pet.label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
            Text(
                text = when {
                    selected -> "Elegido"
                    unlocked -> "Elegir"
                    else -> "Insignia: ${pet.unlockBadge?.title}"
                },
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ItemTile(
    item: Cosmetic,
    owned: Boolean,
    equipped: Boolean,
    affordable: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        border = if (equipped) BorderStroke(2.dp, Teal) else null,
        colors = CardDefaults.cardColors(containerColor = if (equipped) TealLight else Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Image(
                painter = painterResource(cosmeticDrawable(item)),
                contentDescription = item.title,
                contentScale = if (item.slot == CosmeticSlot.BACKGROUND) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier
                    .size(64.dp)
                    .clip(if (item.slot == CosmeticSlot.BACKGROUND) CircleShape else RoundedCornerShape(0.dp))
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            when {
                equipped -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Teal, modifier = Modifier.size(14.dp))
                    Text(" Puesto", style = MaterialTheme.typography.labelSmall, color = Teal)
                }
                owned -> Text("Ponerse", style = MaterialTheme.typography.labelSmall, color = Teal)
                else -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = Gold, modifier = Modifier.size(14.dp))
                    Text(
                        " ${item.price}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (affordable) Color(0xFF8A6200) else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
