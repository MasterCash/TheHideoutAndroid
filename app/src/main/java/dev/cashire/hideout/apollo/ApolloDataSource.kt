package dev.cashire.hideout.apollo

import dev.cashire.hideout.AmmoQuery
import dev.cashire.hideout.fragment.ItemFragment
import dev.cashire.hideout.realm.converters.ItemWrapper
import dev.cashire.hideout.type.ItemType
import kotlinx.coroutines.flow.Flow

interface ApolloDataSource {
    fun getAllItems(type: ItemType = ItemType.any): Flow<List<ItemFragment>?>
    fun getItemsByType(type: ItemType): Flow<List<ItemWrapper>?>
    //fun getItem(id: String): Flow<ItemWrapper?>
    fun getAllAmmunition(): Flow<List<AmmoQuery.Data.Ammo>?>

    fun <T> getItem(id: String? = null): Flow<T?>
}