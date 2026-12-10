package com.mhealt.app.ui.shop

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mhealt.app.data.local.preferences.PetAppearanceStore
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.BadgeRepositoryImpl
import com.mhealt.app.data.repository.ShopRepositoryImpl
import com.mhealt.app.domain.model.Badge
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.CosmeticSlot
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PetType
import com.mhealt.app.domain.model.pet.PurchaseResult
import com.mhealt.app.domain.model.pet.ShopState
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Estado de la pantalla de la tienda.
 *
 * @property isLoading `true` mientras se leen los datos.
 * @property loadError `true` si no se pudieron leer (por ejemplo, sin conexión).
 * @property shop puntos, compras y apariencia.
 * @property earnedBadges insignias ganadas (deciden qué mascotas están desbloqueadas).
 * @property slot categoría que se está viendo.
 * @property isBusy `true` mientras se guarda una compra o un cambio.
 * @property message aviso corto para el usuario, o `null`.
 * @since 0.13.0
 */
data class ShopUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val shop: ShopState = ShopState(),
    val earnedBadges: Set<Badge> = emptySet(),
    val slot: CosmeticSlot = CosmeticSlot.HAT,
    val isBusy: Boolean = false,
    val message: String? = null
)

/**
 * Tienda de accesorios y elección de mascota.
 *
 * Los cambios de apariencia se ven al instante (copia local, [PetAppearanceStore]) y se
 * guardan en la base de datos local; si no se pueden guardar, se deshacen.
 *
 * @since 0.13.0
 */
class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val getCurrentUser = GetCurrentUserUseCase(AuthRepositoryImpl())
    private val shopRepository = ShopRepositoryImpl()
    private val badgeRepository = BadgeRepositoryImpl()

    private val _uiState = MutableStateFlow(
        ShopUiState(shop = ShopState(appearance = PetAppearanceStore.current(application)))
    )

    /** Estado observable de la pantalla. */
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Vuelve a leer puntos, compras, apariencia e insignias. */
    fun refresh() {
        viewModelScope.launch {
            val uid = getCurrentUser()?.uid ?: return@launch
            _uiState.update { it.copy(isLoading = true, loadError = false) }
            try {
                val (shop, badges) = withContext(Dispatchers.IO) {
                    val shop = async { shopRepository.getState(uid) }
                    val badges = async { badgeRepository.getEarnedBadges(uid).map { it.badge }.toSet() }
                    shop.await() to badges.await()
                }
                PetAppearanceStore.save(getApplication(), shop.appearance)
                _uiState.update { it.copy(isLoading = false, shop = shop, earnedBadges = badges) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "No se pudo cargar la tienda", exception)
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    /** Muestra la categoría [slot]. */
    fun selectSlot(slot: CosmeticSlot) = _uiState.update { it.copy(slot = slot) }

    /** Elige la mascota [pet], si está desbloqueada. */
    fun selectPet(pet: PetType) {
        val state = _uiState.value
        if (!pet.isUnlocked(state.earnedBadges)) {
            _uiState.update {
                it.copy(message = "Gana la insignia «${pet.unlockBadge?.title}» para desbloquear al ${pet.label.lowercase()}.")
            }
            return
        }
        changeAppearance(state.shop.appearance.copy(pet = pet))
    }

    /** Se pone o se quita un accesorio comprado. */
    fun toggle(item: Cosmetic) {
        val state = _uiState.value
        if (item !in state.shop.owned) return
        changeAppearance(state.shop.appearance.toggle(item))
    }

    /** Compra [item] y, si sale bien, se lo pone. */
    fun buy(item: Cosmetic) {
        val uid = getCurrentUser()?.uid ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { shopRepository.buy(uid, item) }
            when (result) {
                is PurchaseResult.Bought -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            shop = it.shop.copy(
                                spentPoints = it.shop.totalPoints - result.availablePoints,
                                owned = it.shop.owned + item
                            ),
                            message = "¡Compraste ${item.title}!"
                        )
                    }
                    changeAppearance(_uiState.value.shop.appearance.let { look ->
                        if (look[item.slot] == item) look else look.toggle(item)
                    })
                }
                PurchaseResult.AlreadyOwned -> {
                    _uiState.update { it.copy(isBusy = false, shop = it.shop.copy(owned = it.shop.owned + item)) }
                }
                is PurchaseResult.NotEnoughPoints -> _uiState.update {
                    it.copy(isBusy = false, message = "Te faltan ${result.missing} pts para ${item.title}.")
                }
                is PurchaseResult.Error -> _uiState.update {
                    it.copy(isBusy = false, message = "No se pudo comprar. Inténtalo de nuevo.")
                }
            }
        }
    }

    /** Borra el aviso ya mostrado. */
    fun clearMessage() = _uiState.update { it.copy(message = null) }

    // Aplica el cambio al instante y lo guarda; si falla, lo deshace.
    private fun changeAppearance(next: PetAppearance) {
        val uid = getCurrentUser()?.uid ?: return
        val previous = _uiState.value.shop.appearance
        if (next == previous) return
        _uiState.update { it.copy(shop = it.shop.copy(appearance = next)) }
        PetAppearanceStore.save(getApplication(), next)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { shopRepository.saveAppearance(uid, next) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e(TAG, "No se pudo guardar la apariencia", exception)
                _uiState.update {
                    it.copy(
                        shop = it.shop.copy(appearance = previous),
                        message = "No se pudo guardar el cambio. Inténtalo de nuevo."
                    )
                }
                PetAppearanceStore.save(getApplication(), previous)
            }
        }
    }

    private companion object {
        const val TAG = "MHEALT_SHOP"
    }
}
