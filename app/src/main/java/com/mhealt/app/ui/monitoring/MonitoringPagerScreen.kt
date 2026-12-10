package com.mhealt.app.ui.monitoring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mhealt.app.monitoring.usage.UsagePermissionManager
import kotlinx.coroutines.launch

private val TABS = listOf("Tiempo", "Activaciones", "Apps y\nhorarios")

/**
 * Pantalla de Monitoreo. Reúne las secciones Tiempo,
 * Activaciones y Apps y horarios en un deslizador horizontal que comparte
 * el mismo día seleccionado y el mismo navegador de fecha (prototipo v8).
 *
 * @since 0.2.0
 */
@Composable
fun MonitoringPagerScreen(
    viewModel: MonitoringViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Carga al mostrar la pantalla y al volver de los ajustes del teléfono.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { TABS.size })
    val scope = rememberCoroutineScope()
    var showDayPicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Encabezado.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Monitoreo",
                modifier = Modifier.weight(1f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MonInk
            )
            IconButton(
                onClick = { viewModel.refresh() },
                enabled = !state.isLoading
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar",
                    tint = MonMuted
                )
            }
        }

        // Pestañas.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MonCard)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            TABS.forEachIndexed { index, title ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .then(
                            if (selected) {
                                Modifier.shadow(1.dp, RoundedCornerShape(10.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) MonTeal else MonMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Navegador de fecha compartido por las tres secciones.
        if (state.hasPermission) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                DateNavigator(
                    dayOffset = state.dayOffset,
                    enabled = true,
                    onPrevious = viewModel::previousDay,
                    onNext = viewModel::nextDay,
                    onOpenPicker = { showDayPicker = true },
                    onToday = viewModel::goToToday
                )
            }
        }

        // Contenido de cada sección.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp)
            ) {
                when {
                    !state.hasPermission -> PermissionBlock(
                        onOpenSettings = {
                            UsagePermissionManager.openUsageAccessSettings(context)
                        }
                    )

                    // Si ya hay una semana en pantalla, se queda mientras carga el
                    // nuevo día: así el gráfico no salta ni se pierde la posición.
                    state.isLoading && state.weekDays.isEmpty() -> LoadingBlock()

                    state.errorMessage != null -> ErrorBlock(
                        message = state.errorMessage!!,
                        onRetry = viewModel::refresh
                    )

                    else -> when (page) {
                        0 -> MonitoringScreen(state = state, onSelectDay = viewModel::selectDay)
                        1 -> ScreenFrequencyScreen(state = state, onSelectDay = viewModel::selectDay)
                        else -> AppUsageScreen(state = state)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showDayPicker) {
        DayPickerSheet(
            selectedOffset = state.dayOffset,
            onSelect = { offset ->
                showDayPicker = false
                viewModel.selectDay(offset)
            },
            onDismiss = { showDayPicker = false }
        )
    }
}
