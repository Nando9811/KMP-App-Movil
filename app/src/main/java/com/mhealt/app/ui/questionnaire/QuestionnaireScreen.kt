package com.mhealt.app.ui.questionnaire

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mhealt.app.domain.model.nmpq.Demographics
import com.mhealt.app.domain.model.nmpq.LimitSuggestion
import com.mhealt.app.domain.model.nmpq.NmpqCatalog
import com.mhealt.app.domain.model.nmpq.NmpqDimension
import com.mhealt.app.domain.model.nmpq.NmpqQuestion
import com.mhealt.app.domain.model.nmpq.QuestionnaireType

/**
 * Pantalla del cuestionario NMP-Q.
 * Paso 0: presentación (y datos generales en el inicial). Pasos 1 a 4: un bloque por pantalla.
 * Al terminar se muestra un agradecimiento (el puntaje no se le muestra al usuario)
 * y, tras el inicial, una sugerencia de límite diario basada en el uso real.
 *
 * @since 0.10.0
 */
@Composable
fun QuestionnaireScreen(
    uiState: QuestionnaireUiState,
    questionnaireViewModel: QuestionnaireViewModel
) {
    if (uiState.isDone) {
        ThankYou(uiState = uiState, viewModel = questionnaireViewModel)
        return
    }

    val scrollState = rememberScrollState()

    // Al cambiar de paso, volver arriba.
    LaunchedEffect(uiState.step) { scrollState.scrollTo(0) }

    // Atrás del celular: paso anterior (en el primer paso se comporta normal).
    BackHandler(enabled = uiState.step > 0) { questionnaireViewModel.back() }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (uiState.activeType == QuestionnaireType.FINAL) "Cuestionario final"
                    else "Cuestionario inicial",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Cuestionario de Nomofobia (NMP-Q)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { (uiState.step + 1).toFloat() / uiState.totalSteps },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Paso ${uiState.step + 1} de ${uiState.totalSteps} · " +
                            "${uiState.answeredCount} de ${NmpqCatalog.totalQuestions} respondidas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val dimension = uiState.currentDimension
                if (dimension == null) {
                    IntroStep(uiState, questionnaireViewModel)
                } else {
                    BlockStep(dimension, uiState, questionnaireViewModel)
                }

                uiState.errorMessage?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Botones inferiores.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.step > 0) {
                    OutlinedButton(
                        onClick = questionnaireViewModel::back,
                        enabled = !uiState.isSubmitting,
                        modifier = Modifier.weight(1f)
                    ) { Text("Atrás") }
                }
                Button(
                    onClick = questionnaireViewModel::next,
                    enabled = uiState.canContinue && !uiState.isSubmitting,
                    modifier = Modifier.weight(1f)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            when {
                                uiState.isLastStep -> "Enviar"
                                uiState.step == 0 -> "Comenzar"
                                else -> "Siguiente"
                            }
                        )
                    }
                }
            }
        }
    }
}

// Presentación y, en el inicial, datos generales.
@Composable
private fun IntroStep(uiState: QuestionnaireUiState, viewModel: QuestionnaireViewModel) {
    Text(
        text = NmpqCatalog.INTRO,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    if (uiState.activeType != QuestionnaireType.INITIAL) {
        Text(
            text = "Han pasado unas semanas desde tu primer cuestionario. Responde de nuevo " +
                    "según cómo te sientes ahora.",
            style = MaterialTheme.typography.bodyMedium
        )
        return
    }

    // Si todo viene de Mis datos, no hay nada que preguntar aquí.
    if (uiState.demographicsFromSetup && uiState.sexFromSetup) return

    Text(
        text = "A. Datos generales",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )

    // Desde la 0.13.0 la edad y el programa se piden en los datos iniciales.
    if (!uiState.demographicsFromSetup) OutlinedTextField(
        value = uiState.ageText,
        onValueChange = viewModel::setAge,
        label = { Text("Edad (en años)") },
        supportingText = {
            Text("Equilibria es para personas de ${Demographics.MIN_AGE} a ${Demographics.MAX_AGE} años.")
        },
        isError = uiState.ageText.length == 2 &&
                uiState.ageText.toInt() !in Demographics.MIN_AGE..Demographics.MAX_AGE,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )

    // Desde la 0.13.0 el sexo también se pide en Mis datos.
    if (!uiState.sexFromSetup) {
        Text("¿Con cuál sexo se identifica?", style = MaterialTheme.typography.bodyMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Demographics.SEX_OPTIONS.forEach { option ->
                FilterChip(
                    selected = uiState.sex == option,
                    onClick = { viewModel.setSex(option) },
                    label = { Text(option) }
                )
            }
        }
    }

    if (!uiState.demographicsFromSetup) OutlinedTextField(
        value = uiState.program,
        onValueChange = viewModel::setProgram,
        label = { Text("Programa académico (opcional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

// Un bloque del NMP-Q con sus afirmaciones.
@Composable
private fun BlockStep(
    dimension: NmpqDimension,
    uiState: QuestionnaireUiState,
    viewModel: QuestionnaireViewModel
) {
    Text(
        text = "Bloque ${dimension.block} · ${dimension.title}",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold
    )
    Text(
        text = "Indique qué tan de acuerdo está con cada afirmación. ${NmpqCatalog.SCALE_HINT}.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    NmpqCatalog.questionsOf(dimension).forEach { question ->
        QuestionCard(
            question = question,
            selected = uiState.answers[question.number - 1],
            onSelect = { value -> viewModel.setAnswer(question.number, value) }
        )
    }
}

@Composable
private fun QuestionCard(question: NmpqQuestion, selected: Int?, onSelect: (Int) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected != null) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "${question.number}. ${question.text}",
                style = MaterialTheme.typography.bodyLarge
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (NmpqCatalog.MIN_VALUE..NmpqCatalog.MAX_VALUE).forEach { value ->
                    val isSelected = selected == value
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                CircleShape
                            )
                            .clickable { onSelect(value) }
                    ) {
                        Text(
                            text = value.toString(),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row {
                Text(
                    text = "Totalmente en desacuerdo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Totalmente de acuerdo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// Agradecimiento (sin puntaje) y, tras el inicial, la sugerencia de límite.
@Composable
private fun ThankYou(uiState: QuestionnaireUiState, viewModel: QuestionnaireViewModel) {
    val suggestion = uiState.suggestion

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Text("💜", style = MaterialTheme.typography.displayMedium)
            Text(
                text = "¡Gracias por responder!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Tus respuestas quedaron guardadas de forma confidencial.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (suggestion == null) {
                Button(onClick = viewModel::finish, modifier = Modifier.fillMaxWidth()) {
                    Text("Continuar")
                }
            } else {
                SuggestionCard(
                    suggestion = suggestion,
                    currentLimitMinutes = uiState.currentLimitMinutes,
                    isSaving = uiState.savingSuggestion,
                    onAccept = viewModel::acceptSuggestion,
                    onKeep = viewModel::keepCurrentLimit
                )
            }
        }
    }
}

@Composable
private fun SuggestionCard(
    suggestion: LimitSuggestion,
    currentLimitMinutes: Int,
    isSaving: Boolean,
    onAccept: () -> Unit,
    onKeep: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "⏱️ Tu límite diario",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Según tu uso de los últimos ${suggestion.baselineDays} días " +
                        "(promedio ${formatMinutes(suggestion.baselineMinutes)} al día), te sugerimos " +
                        "un límite de:",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = formatMinutes(suggestion.suggestedMinutes),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                text = "Es un poco menos de lo que usas hoy: un reto alcanzable. " +
                        "Si la usas, empieza a regir mañana. Puedes cambiarlo cuando quieras en Objetivos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onAccept,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("Usar sugerencia (${formatMinutes(suggestion.suggestedMinutes)})")
                }
            }
            OutlinedButton(
                onClick = onKeep,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Mantener mi límite actual (${formatMinutes(currentLimitMinutes)})")
            }
        }
    }
}

// 255 -> "4 h 15 min", 45 -> "45 min", 240 -> "4 h"
private fun formatMinutes(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours == 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}