package com.mhealt.app.domain.model.pet

/**
 * Lugar donde se pone un accesorio. Solo se puede llevar uno por lugar.
 *
 * @property label nombre visible de la categoría en la tienda.
 * @since 0.13.0
 */
enum class CosmeticSlot(val label: String) {
    HAT("Gorros"),
    GLASSES("Gafas"),
    NECK("Prendas"),
    BACKGROUND("Fondos")
}

/**
 * Accesorios de la tienda. Se compran una vez con puntos y sirven para todas las mascotas.
 *
 * El ID de cada uno es el nombre de la constante (`users/{uid}/purchases/{id}`).
 *
 * @property title nombre visible.
 * @property slot lugar donde se pone.
 * @property price precio en puntos.
 * @since 0.13.0
 */
enum class Cosmetic(
    val title: String,
    val slot: CosmeticSlot,
    val price: Int
) {
    GORRO_LANA("Gorro de lana", CosmeticSlot.HAT, 60),
    GORRA("Gorra azul", CosmeticSlot.HAT, 80),
    CORONA("Corona", CosmeticSlot.HAT, 250),
    GAFAS_REDONDAS("Gafas redondas", CosmeticSlot.GLASSES, 50),
    GAFAS_SOL("Gafas de sol", CosmeticSlot.GLASSES, 90),
    GAFAS_CORAZON("Gafas de corazón", CosmeticSlot.GLASSES, 120),
    BUFANDA("Bufanda", CosmeticSlot.NECK, 70),
    MONO("Moño", CosmeticSlot.NECK, 40),
    PANOLETA("Pañoleta", CosmeticSlot.NECK, 60),
    FONDO_JARDIN("Jardín", CosmeticSlot.BACKGROUND, 100),
    FONDO_PLAYA("Playa", CosmeticSlot.BACKGROUND, 120),
    FONDO_ATARDECER("Atardecer", CosmeticSlot.BACKGROUND, 150),
    FONDO_NOCHE("Noche estrellada", CosmeticSlot.BACKGROUND, 180);

    /** ID del documento de la compra. */
    val id: String get() = name

    /** Constantes y funciones de apoyo de [Cosmetic]. */
    companion object {
        /** Devuelve el accesorio con ese [id], o `null` si no existe. */
        fun fromId(id: String?): Cosmetic? = entries.firstOrNull { it.name == id }
    }
}

/**
 * Cómo se ve la mascota: cuál está elegida y qué accesorio lleva en cada lugar.
 *
 * @property pet mascota elegida.
 * @property equipped accesorio puesto en cada lugar (los lugares sin accesorio no aparecen).
 * @since 0.13.0
 */
data class PetAppearance(
    val pet: PetType = PetType.ERIZO,
    val equipped: Map<CosmeticSlot, Cosmetic> = emptyMap()
) {
    /** Accesorio puesto en [slot], o `null`. */
    operator fun get(slot: CosmeticSlot): Cosmetic? = equipped[slot]

    /**
     * Copia con [item] puesto en su lugar, o quitado si ya estaba puesto.
     */
    fun toggle(item: Cosmetic): PetAppearance =
        if (equipped[item.slot] == item) copy(equipped = equipped - item.slot)
        else copy(equipped = equipped + (item.slot to item))

    /** Constantes y funciones de apoyo de [PetAppearance]. */
    companion object {
        /** Apariencia inicial: el erizo sin accesorios. */
        val DEFAULT = PetAppearance()
    }
}

/**
 * Estado de la tienda de un usuario.
 *
 * @property totalPoints puntos ganados en total (deciden el nivel).
 * @property spentPoints puntos gastados en la tienda.
 * @property owned accesorios comprados.
 * @property appearance mascota y accesorios puestos.
 * @since 0.13.0
 */
data class ShopState(
    val totalPoints: Int = 0,
    val spentPoints: Int = 0,
    val owned: Set<Cosmetic> = emptySet(),
    val appearance: PetAppearance = PetAppearance.DEFAULT
) {
    /** Puntos que se pueden gastar. Gastar no baja el nivel. */
    val availablePoints: Int get() = (totalPoints - spentPoints).coerceAtLeast(0)
}

/**
 * Resultado de intentar comprar un accesorio.
 *
 * @since 0.13.0
 */
sealed class PurchaseResult {
    /** Comprado; [availablePoints] son los puntos que quedan. */
    data class Bought(val availablePoints: Int) : PurchaseResult()

    /** Ya lo tenía; no se cobra de nuevo. */
    data object AlreadyOwned : PurchaseResult()

    /** No alcanzan los puntos; faltan [missing]. */
    data class NotEnoughPoints(val missing: Int) : PurchaseResult()

    /** Falló la base de datos local (por ejemplo, sin conexión). */
    data class Error(val message: String?) : PurchaseResult()
}
