package dev.cashire.hideout.realm.models

import dev.cashire.hideout.BossesQuery
import dev.cashire.hideout.realm.converters.findObjectById
import io.realm.kotlin.MutableRealm
import io.realm.kotlin.ext.realmListOf
import io.realm.kotlin.ext.toRealmList
import io.realm.kotlin.types.EmbeddedRealmObject
import io.realm.kotlin.types.RealmList
import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey

class MobInfo : RealmObject {
    @PrimaryKey
    var id: String = ""
    var name: String = ""
    var normalizedName: String = ""
    var health: RealmList<HealthPart>? = null
    var equipment: RealmList<Item.ContainedItem> = realmListOf()
    var items: RealmList<Item> = realmListOf()

    class HealthPart : EmbeddedRealmObject {
        var max: Int? = null
        var bodyPart: String? = null
        var id: String? = null
    }
}

fun BossesQuery.Data.Boss.toRealm(realm: MutableRealm): MobInfo {
    val b = this
    return MobInfo().apply {
        id = b.normalizedName
        name = b.name
        normalizedName = b.normalizedName
        health = b.health?.map { h ->
            MobInfo.HealthPart().apply {
                max = h?.max
                bodyPart = h?.bodyPart
                id = h?.id
            }
        }?.toRealmList()
        equipment = b.equipment.filterNotNull().map {
            it.toRealm(realm)
        }.toRealmList()
        items = b.items.filterNotNull().mapNotNull {
            findObjectById<Item>(realm, it.id)
        }.toRealmList()
    }
}