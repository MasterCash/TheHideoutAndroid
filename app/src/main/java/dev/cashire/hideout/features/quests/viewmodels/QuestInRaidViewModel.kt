package dev.cashire.hideout.features.quests.viewmodels

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.cashire.hideout.tarkovapi.models.QuestExtra
import dev.cashire.hideout.tarkovapi.repository.TarkovRepo
import dev.cashire.hideout.tarkovapi.room.enums.Traders
import dev.cashire.hideout.tarkovapi.room.models.Pricing
import dev.cashire.hideout.tarkovapi.room.models.Quest
import dev.cashire.hideout.tarkovapi.utils.QuestExtraHelper
import dev.cashire.hideout.mapsList
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuestInRaidViewModel @Inject constructor(
    private val repository: TarkovRepo,
    @ApplicationContext context: Context
) : ViewModel() {

    private val _questsExtras = MutableLiveData<List<QuestExtra.QuestExtraItem>>()
    val questsExtra = _questsExtras

    init {
        _questsExtras.value = QuestExtraHelper.getQuests(context = context)
    }

    private val _questDetails = MutableLiveData<Quest?>(null)
    val questDetails = _questDetails

    suspend fun getObjectiveText(questObjective: Quest.QuestObjective): String {
        questObjective.description?.takeIf { it.isNotEmpty() }?.let { return it }
        val location = mapsList.getMap(questObjective.location?.toInt()) ?: "Any Map"
        val item = if (questObjective.type == "key" || questObjective.targetItem == null) {
            repository.getItemByID(questObjective.target?.get(0) ?: "").firstOrNull()?.pricing ?: questObjective.target?.first()
        } else {
            questObjective.targetItem
        }

        val itemName = if (item is Pricing) {
            item.name
        } else {
            item as String
        }

        return when (questObjective.type) {
            "key" -> "$itemName needed"
            "pickup" -> "$itemName"
            "kill" -> "${questObjective.number} $itemName"
            "collect" -> "${questObjective.number} $itemName"
            "place" -> "$itemName"
            "mark" -> "Mark with $itemName marker"
            "locate" -> "$itemName"
            "find" -> "${questObjective.number} $itemName"
            "reputation" -> "Loyalty level ${questObjective.number} with ${Traders.values().find { it.int == questObjective.target?.first()?.toInt() ?: 0}?.id}"
            "warning" -> "$itemName"
            "skill" -> "Skill level ${questObjective.number} with $itemName"
            "survive" -> "$location ${questObjective.number} times."
            "build" -> "$itemName"
            else -> ""
        }
    }
}