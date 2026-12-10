package com.mhealt.app.data.repository

import com.mhealt.app.data.local.db.LocalShopDataSource
import com.mhealt.app.domain.model.pet.Cosmetic
import com.mhealt.app.domain.model.pet.PetAppearance
import com.mhealt.app.domain.model.pet.PurchaseResult
import com.mhealt.app.domain.model.pet.ShopState
import com.mhealt.app.domain.repository.ShopRepository
import kotlinx.coroutines.CancellationException

/**
 * Implementa la tienda usando la base de datos local.
 *
 * @since 0.13.0
 */
class ShopRepositoryImpl(
    private val dataSource: LocalShopDataSource = LocalShopDataSource()
) : ShopRepository {

    override suspend fun getState(uid: String): ShopState = dataSource.getState(uid)

    override suspend fun buy(uid: String, item: Cosmetic): PurchaseResult =
        try {
            dataSource.buy(uid, item)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            PurchaseResult.Error(exception.message)
        }

    override suspend fun saveAppearance(uid: String, appearance: PetAppearance) =
        dataSource.saveAppearance(uid, appearance)
}
