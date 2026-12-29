package dev.cashire.hideout.tarkovapi.room.models

import androidx.room.Entity
import androidx.room.PrimaryKey
import dev.cashire.hideout.tarkovapi.room.enums.Traders
import dev.cashire.hideout.tarkovapi.utils.Maps

@Entity(tableName = "quests")
data class Quest(
    @PrimaryKey val id: String,
    val title: String? = null,
    val wikiLink: String? = null,
    val exp: Int? = null,
    val giver: TraderFragment? = null,
    val turnin: TraderFragment? = null,
    val unlocks: List<String?>? = null,
    //@Embedded(prefix = "requirement_") val requirement: QuestRequirement? = null,
    val requirement: QuestRequirement? = null,
    //val reputation: List<RepFragment>? = null,
    val objective: List<QuestObjective>? = null,
) {

    fun getGiverName(): String? = giver?.name

    data class TraderFragment (
        val name: String?,
        val id: String?
    )

    data class QuestRequirement(
        val level: Int? = null,
        val quests: List<List<String?>?>? = null,
        val prerequisiteQuests: List<List<Quest?>?>? = null,
        val kappa: Boolean? = null
    )

    fun requiredQuestsList(): List<String?>? {
        return requirement?.quests?.flatMap { it.orEmpty() }
    }

    data class QuestObjective(
        val id: String? = null,
        val type: String? = null,
        val target: List<String>? = null,
        val number: Int? = null,
        val location: String? = null,
        val targetItem: Pricing? = null,
        /** The full text of the objective, when the service sent one. */
        val description: String? = null
    ) {
        fun toStringBasic(): String {
            if (!description.isNullOrEmpty()) return description
            val location = dev.cashire.hideout.tarkovapi.room.enums.Maps.values().find { it.int == location?.toInt() }?.id
            return when (type) {
                "kill" -> "${getNumber()} ${target?.first()} on $location"
                "collect" -> "${getNumber()}${target?.first()}"
                "pickup" -> "${getNumber()}${target?.first()} on $location"
                "key" -> "${target?.first()} needed on $location"
                "place" -> "${target?.first()} on $location"
                "mark" -> "MS2000 marker at ${target?.first()} on $location"
                "locate" -> "${target?.first()} on $location"
                "find" -> "$number ${target?.first()}"
                "reputation" -> "Loyalty Level $number with ${Traders.values().find { it.int == target?.first()?.toInt() ?: 0}?.id}"
                "warning" -> target?.first() ?: ""
                "skill" -> "$number with ${target?.first()}"
                "survive" -> "At $location $number times."
                else -> ""
            }
        }

        fun getNumberString(): String {
            return if (number ?: 0 <= 1) "" else "${number}x "
        }

        private fun getNumber(): String {
            return if (number ?: 0 <= 1) "" else "$number "
        }

        fun isFIR(): Boolean = type == "find"
    }

    fun getObjective(itemID: String? = null): QuestObjective? {
        return objective?.find { it.targetItem?.id == itemID }
    }

    fun getMaps(mapsList: Maps): String {
        val list = objective?.map {  it.location?.toInt() }?.distinct()
        val mapList = list?.map { mapsList.getMap(it) }
        //Timber.d(list.toString())
        //Timber.d(mapList.toString())
        return mapList?.joinToString(separator = ", ") { it?.locale?.en ?: "Any Map" } ?: ""
    }

    fun getMapsIDs(): List<Int?>? = objective?.map { it.location?.toInt() }?.distinct()
}