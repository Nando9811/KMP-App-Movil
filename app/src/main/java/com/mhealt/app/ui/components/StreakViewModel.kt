package com.mhealt.app.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.domain.model.StreakInfo
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.GetStreakUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

/**
 * Estado de la tarjeta de racha.
 * Se usa en Inicio y en Progreso > Mascota; cada pantalla tiene su propia instancia.
 *
 * @since 0.8.0
 */
class StreakViewModel : ViewModel() {

    private val getCurrentUserUseCase = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val getStreakUseCase = GetStreakUseCase(BadgeRepositoryImpl())

    // null mientras carga la primera vez.
    private val _streak = MutableStateFlow<StreakInfo?>(null)
    /** Racha del usuario; `null` mientras carga la primera vez. */
    val streak: StateFlow<StreakInfo?> = _streak.asStateFlow()

    /** Vuelve a calcular la racha. Si falla, se mantiene el último valor. */
    fun refresh() {
        val uid = getCurrentUserUseCase()?.uid ?: return

        viewModelScope.launch {
            try {
                _streak.value = withContext(Dispatchers.IO) { getStreakUseCase(uid) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                // Si falla, se mantiene el último valor y se reintenta en la próxima actualización.
            }
        }
    }
}