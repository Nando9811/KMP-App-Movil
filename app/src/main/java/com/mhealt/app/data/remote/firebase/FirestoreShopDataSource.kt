package com.mhealt.app.data.remote.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.CosmeticSlot
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PetType
import com.mhealt.app.domain.model.pet.PurchaseResult
import com.mhealt.app.domain.model.pet.ShopState
import kotlinx.coroutines.tasks.await

/**
 * Tienda de accesorios y apariencia de la mascota en Firestore.
 *
 * Estructura:
 *   users/{uid}                         -> totalPoints, spentPoints, selectedPet, equipped {HAT: "GORRA", ...}
 *   users/{uid}/purchases/{COSMETIC_ID} -> title, slot, price, purchasedAt
 *
 * Gastar puntos suma a `spentPoints`; `totalPoints` no baja, así el nivel no se pierde.
 * Las compras nunca se borran (las reglas lo impiden).
 *
 * @since 0.13.0
 */
class FirestoreShopDataSource(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    private fun userRef(uid: String) = firestore.collection(USERS).document(uid)
    private fun purchases(uid: String) = userRef(uid).collection(PURCHASES)

    /**
     * Lee puntos, compras y apariencia.
     *
     * @param uid ID del usuario en Firebase.
     * @throws Exception si Firestore falla.
     */
    suspend fun getState(uid: String): ShopState {
        val user = userRef(uid).get().await()
        val owned = purchases(uid).get().await().documents
            .mapNotNull { Cosmetic.fromId(it.id) }
            .toSet()
        return ShopState(
            totalPoints = user.getLong(FIELD_TOTAL_POINTS)?.toInt() ?: 0,
            spentPoints = user.getLong(FIELD_SPENT_POINTS)?.toInt() ?: 0,
            owned = owned,
            appearance = appearanceOf(user)
        )
    }

    /**
     * Compra [item] en una transacción: comprueba que no lo tenga y que le alcancen los puntos,
     * guarda la compra y suma su precio a `spentPoints`.
     *
     * @param uid ID del usuario en Firebase.
     * @param item accesorio que se compra.
     * @throws Exception si la transacción falla.
     */
    suspend fun buy(uid: String, item: Cosmetic): PurchaseResult {
        val userRef = userRef(uid)
        val purchaseRef = purchases(uid).document(item.id)

        return firestore.runTransaction { transaction ->
            if (transaction.get(purchaseRef).exists()) return@runTransaction PurchaseResult.AlreadyOwned

            val user = transaction.get(userRef)
            val total = user.getLong(FIELD_TOTAL_POINTS)?.toInt() ?: 0
            val spent = user.getLong(FIELD_SPENT_POINTS)?.toInt() ?: 0
            val available = (total - spent).coerceAtLeast(0)
            if (available < item.price) {
                return@runTransaction PurchaseResult.NotEnoughPoints(item.price - available)
            }

            transaction.set(
                purchaseRef,
                hashMapOf(
                    FIELD_TITLE to item.title,
                    FIELD_SLOT to item.slot.name,
                    FIELD_PRICE to item.price,
                    FIELD_PURCHASED_AT to FieldValue.serverTimestamp()
                )
            )
            transaction.update(userRef, FIELD_SPENT_POINTS, spent + item.price)
            PurchaseResult.Bought(available - item.price)
        }.await()
    }

    /**
     * Guarda la mascota elegida y los accesorios puestos en el perfil.
     *
     * @param uid ID del usuario en Firebase.
     * @param appearance apariencia nueva.
     * @throws Exception si Firestore falla.
     */
    suspend fun saveAppearance(uid: String, appearance: PetAppearance) {
        userRef(uid).update(
            mapOf(
                FIELD_SELECTED_PET to appearance.pet.name,
                FIELD_EQUIPPED to appearance.equipped.entries.associate { (slot, item) -> slot.name to item.id }
            )
        ).await()
    }

    /** Constantes y funciones de apoyo de [FirestoreShopDataSource]. */
    companion object {
        private const val USERS = "users"
        private const val PURCHASES = "purchases"
        private const val FIELD_TOTAL_POINTS = "totalPoints"
        private const val FIELD_SPENT_POINTS = "spentPoints"
        private const val FIELD_SELECTED_PET = "selectedPet"
        private const val FIELD_EQUIPPED = "equipped"
        private const val FIELD_TITLE = "title"
        private const val FIELD_SLOT = "slot"
        private const val FIELD_PRICE = "price"
        private const val FIELD_PURCHASED_AT = "purchasedAt"

        /**
         * Lee la apariencia guardada en el documento del usuario; lo que no se reconozca se ignora.
         *
         * @param user documento `users/{uid}`.
         */
        fun appearanceOf(user: DocumentSnapshot): PetAppearance {
            val equipped = (user.get(FIELD_EQUIPPED) as? Map<*, *>).orEmpty()
                .mapNotNull { (slotId, itemId) ->
                    val slot = CosmeticSlot.entries.firstOrNull { it.name == slotId }
                    val item = Cosmetic.fromId(itemId as? String)
                    if (slot != null && item != null && item.slot == slot) slot to item else null
                }
                .toMap()
            return PetAppearance(PetType.fromId(user.getString(FIELD_SELECTED_PET)), equipped)
        }
    }
}
