package com.mhealt.app.data.local.preferences

import android.content.Context
import androidx.core.content.edit
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.CosmeticSlot
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PetType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Copia local de la apariencia de la mascota (mascota elegida y accesorios puestos).
 *
 * La fuente de verdad es el perfil en la base de datos local; esta copia sirve para dibujar la
 * mascota al instante, sin conexión y en las notificaciones. Se guarda por cuenta
 * ([AccountPreferences]) y avisa a las pantallas abiertas cuando cambia.
 *
 * Formato: `pet` = `"GATO"`, `equipped` = `"HAT:GORRA,NECK:BUFANDA"`.
 *
 * @since 0.13.0
 */
object PetAppearanceStore {

    private const val PREFERENCES = "mhealt_pet_appearance"
    private const val KEY_PET = "pet"
    private const val KEY_EQUIPPED = "equipped"

    private val state = MutableStateFlow(PetAppearance.DEFAULT)
    private var loadedFor: String? = null

    /**
     * Apariencia actual; se vuelve a leer si cambió la cuenta.
     *
     * @param context contexto de la app.
     */
    fun appearance(context: Context): StateFlow<PetAppearance> {
        val uid = AccountPreferences.currentUid()
        if (loadedFor != uid || loadedFor == null) {
            state.value = read(context, uid)
            loadedFor = uid
        }
        return state.asStateFlow()
    }

    /**
     * Apariencia actual, sin suscribirse a cambios (por ejemplo, para una notificación).
     *
     * @param context contexto de la app.
     */
    fun current(context: Context): PetAppearance = appearance(context).value

    /**
     * Vuelve a leer la apariencia guardada de la cuenta actual (por ejemplo, desde un aviso en segundo plano).
     *
     * @param context contexto de la app.
     */
    fun reload(context: Context): PetAppearance {
        val uid = AccountPreferences.currentUid()
        state.value = read(context, uid)
        loadedFor = uid
        return state.value
    }

    /**
     * Guarda la apariencia de la cuenta actual y avisa a las pantallas abiertas.
     *
     * @param context contexto de la app.
     * @param appearance apariencia nueva.
     */
    fun save(context: Context, appearance: PetAppearance) {
        AccountPreferences.get(context, PREFERENCES).edit {
            putString(KEY_PET, appearance.pet.name)
            putString(
                KEY_EQUIPPED,
                appearance.equipped.entries.joinToString(",") { (slot, item) -> "${slot.name}:${item.id}" }
            )
        }
        loadedFor = AccountPreferences.currentUid()
        state.value = appearance
    }

    private fun read(context: Context, uid: String?): PetAppearance {
        val preferences = AccountPreferences.get(context, PREFERENCES, uid)
        val equipped = preferences.getString(KEY_EQUIPPED, null)
            ?.split(',')
            ?.mapNotNull { pair ->
                val (slotId, itemId) = pair.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
                val slot = CosmeticSlot.entries.firstOrNull { it.name == slotId }
                val item = Cosmetic.fromId(itemId)
                if (slot != null && item != null && item.slot == slot) slot to item else null
            }
            ?.toMap()
            .orEmpty()
        return PetAppearance(PetType.fromId(preferences.getString(KEY_PET, null)), equipped)
    }
}
