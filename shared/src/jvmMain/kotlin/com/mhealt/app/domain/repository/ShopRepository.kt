package com.mhealt.app.domain.repository

import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PurchaseResult
import com.mhealt.app.domain.model.pet.ShopState

/**
 * Tienda de accesorios y apariencia de la mascota.
 *
 * @since 0.13.0
 */
interface ShopRepository {
    /**
     * Lee puntos, compras y apariencia.
     *
     * @param uid ID del usuario en Firebase.
     * @throws Exception si no se pudo leer.
     */
    suspend fun getState(uid: String): ShopState

    /**
     * Compra un accesorio con los puntos disponibles. No lanza excepciones: los errores vuelven como [PurchaseResult.Error].
     *
     * @param uid ID del usuario en Firebase.
     * @param item accesorio que se compra.
     */
    suspend fun buy(uid: String, item: Cosmetic): PurchaseResult

    /**
     * Guarda la mascota elegida y los accesorios puestos.
     *
     * @param uid ID del usuario en Firebase.
     * @param appearance apariencia nueva.
     * @throws Exception si no se pudo guardar.
     */
    suspend fun saveAppearance(uid: String, appearance: PetAppearance)
}
