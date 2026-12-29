package dev.cashire.hideout.tarkovapi.api

import dev.cashire.hideout.tarkovapi.models.TarkovMap
import dev.cashire.hideout.tarkovapi.models.TraderReset
import dev.cashire.hideout.tarkovapi.room.enums.Traders
import dev.cashire.hideout.tarkovapi.room.models.Barter
import dev.cashire.hideout.tarkovapi.room.models.Craft
import dev.cashire.hideout.tarkovapi.room.models.Pricing
import dev.cashire.hideout.tarkovapi.room.models.Quest
import dev.cashire.hideout.tarkovapi.type.ItemType
import kotlin.math.roundToInt

private typealias Translations = Map<String, String>

private fun Translations.text(key: String?): String? = key?.let { this[it] ?: it }

/** Turns json.tarkov.dev responses into the models the app stores and shows. */
internal object TarkovDevMapper {

    private const val DEFAULT_FLEA_LEVEL = 15

    // region Prices

    fun pricing(items: ItemsDto, itemText: Translations, traders: Map<String, TraderDto>): Map<String, Pricing> {
        val fleaLevel = items.fleaMarket?.minPlayerLevel ?: DEFAULT_FLEA_LEVEL
        // Contained items never list their own contents, so build everything without contents first.
        val plain = items.items.orEmpty().mapValues { (_, item) -> item.toPricing(itemText, traders, fleaLevel) }
        return plain.mapValues { (id, pricing) ->
            pricing.copy(
                containsItem = items.items?.get(id)?.containsItems.orEmpty().mapNotNull { contained ->
                    val item = plain[contained.item] ?: return@mapNotNull null
                    val count = contained.wholeCount()
                    Pricing.Contains(quantity = count, count = count, item = item.toContainsItem())
                }
            )
        }
    }

    private fun ItemDto.toPricing(text: Translations, traders: Map<String, TraderDto>, fleaLevel: Int): Pricing {
        val itemTypes = types.orEmpty().map { ItemType.safeValueOf(it) }.filter { it != ItemType.UNKNOWN__ }
        val noFlea = ItemType.noFlea in itemTypes
        val flea = fleaPrice(fleaLevel).takeUnless { noFlea }
        return Pricing(
            id = id,
            name = text.text(name),
            shortName = text.text(shortName),
            iconLink = iconLink,
            imageLink = inspectImageLink,
            gridImageLink = gridImageLink,
            avg24hPrice = avg24hPrice,
            basePrice = basePrice ?: 0,
            lastLowPrice = lastLowPrice,
            changeLast48h = changeLast48h,
            low24hPrice = low24hPrice,
            high24hPrice = high24hPrice,
            updated = updated,
            types = itemTypes,
            width = width,
            height = height,
            sellFor = sellToTrader.orEmpty().mapNotNull { it.toBuySell(traders, isBuy = false) } + listOfNotNull(flea),
            buyFor = buyFromTrader.orEmpty().mapNotNull { it.toBuySell(traders, isBuy = true) } + listOfNotNull(flea),
            wikiLink = wikiLink,
            noFlea = noFlea,
            containsItem = emptyList()
        )
    }

    private fun ItemDto.fleaPrice(fleaLevel: Int): Pricing.BuySellPrice? {
        val price = avg24hPrice?.takeIf { it > 0 } ?: lastLowPrice?.takeIf { it > 0 } ?: return null
        return Pricing.BuySellPrice(
            source = "fleaMarket",
            price = price,
            requirements = listOf(
                Pricing.BuySellPrice.Requirement("playerLevel", maxOf(fleaLevel, minLevelForFlea ?: 0))
            ),
            currency = "RUB",
            priceRUB = price
        )
    }

    private fun TraderPriceDto.toBuySell(traders: Map<String, TraderDto>, isBuy: Boolean): Pricing.BuySellPrice? {
        val source = traders[trader]?.normalizedName ?: return null
        val requirements = if (isBuy) {
            listOfNotNull(
                Pricing.BuySellPrice.Requirement("loyaltyLevel", minTraderLevel ?: 1),
                taskUnlock?.let { Pricing.BuySellPrice.Requirement("questCompleted", null, questId = it) }
            )
        } else {
            emptyList()
        }
        return Pricing.BuySellPrice(source, price, requirements, currency, priceRUB)
    }

    private fun Pricing.toContainsItem() = Pricing.ContainsItem(
        id = id,
        name = name,
        shortName = shortName,
        iconLink = iconLink,
        imageLink = imageLink,
        gridImageLink = gridImageLink,
        avg24hPrice = avg24hPrice,
        basePrice = basePrice,
        lastLowPrice = lastLowPrice,
        changeLast48h = changeLast48h,
        low24hPrice = low24hPrice,
        high24hPrice = high24hPrice,
        updated = updated,
        types = types,
        width = width,
        height = height,
        sellFor = sellFor,
        buyFor = buyFor,
        wikiLink = wikiLink,
        noFlea = noFlea
    )

    // endregion

    // region Crafts and barters

    fun crafts(
        crafts: List<CraftDto>,
        stations: Map<String, StationDto>,
        stationText: Translations,
        items: Map<String, Pricing>
    ): List<Craft> = crafts.mapNotNull { craft ->
        val station = stationText.text(stations[craft.station]?.name) ?: return@mapNotNull null
        Craft(
            id = craft.id,
            duration = craft.duration,
            requiredItems = craft.requiredItems.toCraftItems(items) ?: return@mapNotNull null,
            rewardItems = rewards(craft.productItem, items) ?: return@mapNotNull null,
            source = "$station level ${craft.level ?: 1}"
        )
    }

    fun barters(
        barters: List<BarterDto>,
        traders: Map<String, TraderDto>,
        traderText: Translations,
        items: Map<String, Pricing>
    ): List<Barter> = barters.mapNotNull { barter ->
        val trader = traderText.text(traders[barter.trader]?.name) ?: return@mapNotNull null
        Barter(
            requiredItems = barter.requiredItems.toCraftItems(items) ?: return@mapNotNull null,
            rewardItems = rewards(barter.offeredItem, items) ?: return@mapNotNull null,
            source = "$trader LL${barter.minTraderLevel ?: 1}"
        )
    }

    private fun rewards(item: ItemCountDto?, items: Map<String, Pricing>): List<Craft.CraftItem>? =
        item?.let { listOf(it).toCraftItems(items) }

    /**
     * Null when the list names an unknown item, because its cost would then be wrong.
     * The list can be empty: the bitcoin farm needs no items.
     */
    private fun List<ItemCountDto>?.toCraftItems(items: Map<String, Pricing>): List<Craft.CraftItem>? =
        this?.map { required ->
            Craft.CraftItem(
                count = required.wholeCount(),
                item = items[required.item] ?: return null,
                attributes = required.attributes.orEmpty().map { (name, value) ->
                    Craft.CraftItem.Attributes(type = name, name = name, value = value?.toString())
                }
            )
        }

    /** Some counts are fractions, such as 0.66 of a fuel can. */
    private fun ItemCountDto.wholeCount(): Int = (count ?: 1.0).roundToInt().coerceAtLeast(1)

    // endregion

    // region Quests

    fun quests(
        tasks: TasksDto,
        taskText: Translations,
        traders: Map<String, TraderDto>,
        traderText: Translations,
        items: Map<String, Pricing>
    ): List<Quest> {
        val all = tasks.tasks.orEmpty()
        return all.values.map { task ->
            val trader = Quest.TraderFragment(traderText.text(traders[task.trader]?.name), task.trader)
            val faction = task.factionName?.takeUnless { it == "Any" }
            val requirements = task.completedTasksNeeded(all)
            Quest(
                id = task.id,
                title = taskText.text(task.name) + (faction?.let { " ($it)" } ?: ""),
                wikiLink = task.wikiLink,
                exp = task.experience,
                giver = trader,
                turnin = trader,
                unlocks = emptyList(),
                requirement = Quest.QuestRequirement(
                    level = task.minPlayerLevel ?: 0,
                    quests = requirements.map { listOf(it) },
                    kappa = task.kappaRequired
                ),
                objective = task.keyObjectives(items) +
                    task.objectivesWithoutDuplicates().map { it.toObjective(tasks, taskText, items) }
            )
        }
    }

    /**
     * The tasks that must be completed first. The app only tracks completed tasks, so when a task opens as soon as
     * another one is started (or failed), this uses what that other task needs instead.
     */
    private fun TaskDto.completedTasksNeeded(all: Map<String, TaskDto>, visited: Set<String> = emptySet()): List<String> {
        if (id in visited) return emptyList()
        return taskRequirements.orEmpty().flatMap { requirement ->
            val required = all[requirement.task] ?: return@flatMap emptyList()
            val status = requirement.status.orEmpty()
            if ("complete" in status && "active" !in status) {
                listOf(required.id)
            } else {
                required.completedTasksNeeded(all, visited + id)
            }
        }.distinct()
    }

    private fun TaskDto.keyObjectives(items: Map<String, Pricing>): List<Quest.QuestObjective> =
        neededKeys.orEmpty().flatMap { needed ->
            needed.keys.orEmpty().map { key ->
                Quest.QuestObjective(
                    id = "$id-key-$key",
                    type = "key",
                    target = listOf(key),
                    number = 1,
                    location = MapNumbers.ofObjective(listOfNotNull(needed.map)).toString(),
                    targetItem = items[key]
                )
            }
        }.distinctBy { it.id }

    /** Handing an item over is usually listed twice, once to find it and once to hand it over. Keep the hand over. */
    private fun TaskDto.objectivesWithoutDuplicates(): List<ObjectiveDto> {
        val handedOver = objectives.orEmpty().filter { it.type == "giveItem" }.map { it.items.orEmpty().toSet() }
        return objectives.orEmpty().filterNot { it.type == "findItem" && it.items.orEmpty().toSet() in handedOver }
    }

    private fun ObjectiveDto.toObjective(
        tasks: TasksDto,
        text: Translations,
        items: Map<String, Pricing>
    ): Quest.QuestObjective {
        val description = text.text(description).orEmpty()
        val onlyItem = this.items?.singleOrNull()
        val questItemName = text.text(tasks.questItems?.get(questItem)?.name)
        val appTrader = Traders.values().find { it.bsgID == trader }

        // The app shows and counts each of these types differently. "warning" shows the description by itself.
        val (appType, target) = when (type) {
            "shoot" -> "kill" to killTargets(text)
            "giveItem", "findItem" -> (if (foundInRaid == true) "find" else "collect") to listOfNotNull(onlyItem)
            "plantItem" -> "place" to listOfNotNull(onlyItem)
            "plantQuestItem" -> "place" to listOfNotNull(questItemName)
            "findQuestItem" -> "pickup" to listOfNotNull(questItemName)
            "mark" -> "mark" to listOfNotNull(markerItem ?: onlyItem)
            "visit" -> "locate" to listOf(description)
            "extract" -> "survive" to listOf(description)
            "buildWeapon" -> "build" to listOfNotNull(item)
            "skill" -> "skill" to listOfNotNull(skill)
            "traderLevel" -> "reputation" to listOfNotNull(appTrader?.int?.toString())
            else -> "warning" to listOf(description)
        }
        val known = target.isNotEmpty()
        val number = (if (type == "skill" || type == "traderLevel") level else count) ?: 1
        val showNumber = number > 1 && type != "traderLevel" && !Regex("\\b$number\\b").containsMatchIn(description)

        return Quest.QuestObjective(
            id = id,
            type = if (known) appType else "warning",
            target = if (known) target else listOf(description),
            number = number,
            location = MapNumbers.ofObjective(maps).toString(),
            targetItem = if (known) items[target.first()] else null,
            description = if (showNumber) "$description ($number)" else description
        )
    }

    private fun ObjectiveDto.killTargets(text: Translations): List<String> = targetNames.orEmpty().map {
        when (it) {
            "AnyPmc", "Bear", "Usec" -> "PMCs"
            "Savage", "Marksman", "assaultGroup" -> "Scavs"
            "Any" -> "Any target"
            else -> text.text(it) ?: it
        }
    }.distinct()

    // endregion

    // region Traders and maps

    fun traderResets(traders: Map<String, TraderDto>, traderText: Translations) = TraderReset(
        traders.values.map { TraderReset.TraderResetTime(traderText.text(it.name), it.resetTime, null) }
    )

    fun maps(maps: MapsDto, mapText: Translations): List<TarkovMap> {
        fun mobName(id: String?) = mapText.text(maps.mobs?.get(id)?.name) ?: id ?: "Unknown"
        return maps.maps.orEmpty().values.map { map ->
            TarkovMap(
                id = map.id,
                name = mapText.text(map.name) ?: "Unknown",
                number = MapNumbers.of(map.id),
                players = map.players.orEmpty(),
                raidDuration = map.raidDuration,
                bosses = map.bosses.orEmpty().map { boss ->
                    TarkovMap.Boss(
                        name = mobName(boss.mob).replace('\n', ' '),
                        spawnChance = boss.spawnChance ?: 0.0,
                        spawnLocations = boss.spawnLocations.orEmpty().map {
                            TarkovMap.SpawnLocation(mapText.text(it.name).orEmpty(), it.chance ?: 0.0)
                        },
                        escorts = boss.escorts.orEmpty().map { escort ->
                            TarkovMap.Escort(
                                mobName(escort.mob).replace('\n', ' '),
                                escort.amount.orEmpty().map { TarkovMap.Amount(it.count ?: 1, it.chance ?: 1.0) }
                            )
                        }
                    )
                }
            )
        }
    }

    // endregion
}
