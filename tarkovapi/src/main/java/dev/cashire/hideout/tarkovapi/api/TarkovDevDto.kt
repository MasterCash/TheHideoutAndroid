package dev.cashire.hideout.tarkovapi.api

/**
 * The parts of the json.tarkov.dev responses that the app uses.
 *
 * Gson fills these in without calling the constructor, so anything the service can leave out has to be nullable.
 * Text such as names is sent as a key that has to be looked up in the matching translation file.
 */
internal data class ApiResponse<T>(val data: T?)

internal data class ItemsDto(
    val items: Map<String, ItemDto>?,
    val fleaMarket: FleaMarketDto?
)

internal data class FleaMarketDto(val minPlayerLevel: Int?)

internal data class ItemDto(
    val id: String,
    val name: String?,
    val shortName: String?,
    val updated: String?,
    val width: Int?,
    val height: Int?,
    val types: List<String>?,
    val wikiLink: String?,
    val iconLink: String?,
    val gridImageLink: String?,
    val inspectImageLink: String?,
    val basePrice: Int?,
    val avg24hPrice: Int?,
    val lastLowPrice: Int?,
    val changeLast48h: Double?,
    val low24hPrice: Int?,
    val high24hPrice: Int?,
    val minLevelForFlea: Int?,
    val containsItems: List<ItemCountDto>?,
    val buyFromTrader: List<TraderPriceDto>?,
    val sellToTrader: List<TraderPriceDto>?
)

internal data class ItemCountDto(
    val item: String?,
    val count: Double?,
    val attributes: Map<String, Any?>?
)

internal data class TraderPriceDto(
    val trader: String?,
    val price: Int?,
    val priceRUB: Int?,
    val currency: String?,
    val minTraderLevel: Int?,
    val taskUnlock: String?
)

internal data class TraderDto(
    val id: String,
    val name: String?,
    val normalizedName: String?,
    val resetTime: String?
)

internal data class StationDto(val id: String, val name: String?)

internal data class CraftDto(
    val id: String,
    val requiredItems: List<ItemCountDto>?,
    val productItem: ItemCountDto?,
    val station: String?,
    val level: Int?,
    val duration: Int?
)

internal data class BarterDto(
    val trader: String?,
    val minTraderLevel: Int?,
    val requiredItems: List<ItemCountDto>?,
    val offeredItem: ItemCountDto?
)

internal data class TasksDto(
    val tasks: Map<String, TaskDto>?,
    val questItems: Map<String, QuestItemDto>?
)

internal data class QuestItemDto(val id: String, val name: String?)

internal data class TaskDto(
    val id: String,
    val name: String?,
    val trader: String?,
    val wikiLink: String?,
    val minPlayerLevel: Int?,
    val experience: Int?,
    val factionName: String?,
    val kappaRequired: Boolean?,
    val taskRequirements: List<TaskRequirementDto>?,
    val objectives: List<ObjectiveDto>?,
    val neededKeys: List<NeededKeysDto>?
)

internal data class TaskRequirementDto(val task: String?, val status: List<String>?)

internal data class NeededKeysDto(val map: String?, val keys: List<String>?)

internal data class ObjectiveDto(
    val id: String,
    val type: String?,
    val description: String?,
    val count: Int?,
    val foundInRaid: Boolean?,
    val maps: List<String>?,
    val items: List<String>?,
    val item: String?,
    val markerItem: String?,
    val questItem: String?,
    val targetNames: List<String>?,
    val skill: String?,
    val level: Int?,
    val trader: String?
)

internal data class MapsDto(
    val maps: Map<String, MapDto>?,
    val mobs: Map<String, MobDto>?
)

internal data class MapDto(
    val id: String,
    val name: String?,
    val players: String?,
    val raidDuration: Int?,
    val bosses: List<BossDto>?
)

internal data class MobDto(val name: String?)

internal data class BossDto(
    val mob: String?,
    val spawnChance: Double?,
    val spawnLocations: List<SpawnLocationDto>?,
    val escorts: List<EscortDto>?
)

internal data class SpawnLocationDto(val name: String?, val chance: Double?)

internal data class EscortDto(val mob: String?, val amount: List<EscortAmountDto>?)

internal data class EscortAmountDto(val count: Int?, val chance: Double?)
