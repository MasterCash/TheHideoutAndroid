package dev.cashire.hideout.tarkovapi.utils

import dev.cashire.hideout.tarkovapi.room.enums.ItemTypes
import org.json.JSONObject

//Determines item type from the raw item file
fun JSONObject.itemType(): ItemTypes {
    val props = getJSONObject("_props")
    if (
        !props.has("Name")
        || !props.has("ShortName")
        || getString("_name").equals("Ammo")
        || getString("_parent").isNullOrBlank()
        || getString("_parent") == "54009119af1c881c07000029"
        || getString("_parent") == "5661632d4bdc2d903d8b456b"
        || getString("_id") == "5996f6cb86f774678763a6ca"
        || getString("_id") == "5996f6d686f77467977ba6cc"
        || getString("_id") == "5996f6fc86f7745e585b4de3"
        || getString("_id") == "5943d9c186f7745a13413ac9"
    ) {
        return ItemTypes.NULL
    }

    return when {
        props.has("weapFireType") -> ItemTypes.WEAPON
        props.has("Caliber") && !props.getString("Name")
            .contains("Shrapnel", true) -> ItemTypes.AMMO
        props.has("Prefab") && props.getJSONObject("Prefab").getString("path")
            .contains("assets/content/items/mods") -> ItemTypes.MOD
        else -> {
            ItemTypes.NONE
        }
    }
}

fun JSONObject.getItemType(): ItemTypes {
    val props = getJSONObject("_props")
    return when {
        props.has("weapFireType") -> ItemTypes.WEAPON
        props.has("Prefab") && props.getJSONObject("Prefab").getString("path")
            .contains("assets/content/items/mods") -> ItemTypes.MOD
        props.has("Caliber") -> ItemTypes.AMMO
        this.getString("_parent").equals("5448e54d4bdc2dcc718b4568") -> ItemTypes.ARMOR
        this.getString("_parent").equals("5448e5284bdc2dcb718b4567") -> ItemTypes.RIG
        this.getString("_parent").equals("5448e53e4bdc2d60728b4567") -> ItemTypes.BACKPACK
        this.getString("_parent").equals("5a341c4686f77469e155819e") -> ItemTypes.FACECOVER
        this.getString("_parent").equals("5448e5724bdc2ddf718b4568") -> ItemTypes.GLASSES
        this.getString("_parent").equals("543be6564bdc2df4348b4568") -> ItemTypes.GRENADE
        this.getString("_parent").equals("5645bcb74bdc2ded0b8b4578") -> ItemTypes.HEADSET
        this.getString("_parent").equals("5a341c4086f77401f2541505") || this.getString("_parent")
            .equals("57bef4c42459772e8d35a53b") -> ItemTypes.HELMET
        this.getString("_parent").equals("5c99f98d86f7745c314214b3") || this.getString("_parent")
            .equals("5c164d2286f774194c5e69fa") -> ItemTypes.KEY
        this.getString("_parent").equals("5448f3a64bdc2d60728b456a") -> ItemTypes.STIM
        this.getString("_parent").equals("5448f39d4bdc2d0a728b4568") -> ItemTypes.MED
        this.getString("_parent").equals("5448f3ac4bdc2dce718b4569") -> ItemTypes.MED
        this.getString("_parent").equals("5448f3a14bdc2d27728b4569") -> ItemTypes.MED
        this.getString("_parent").equals("5448e8d04bdc2ddf718b4569") -> ItemTypes.FOOD
        this.getString("_parent").equals("5448e8d64bdc2dce718b4568") -> ItemTypes.FOOD
        this.getString("_parent").equals("5447e1d04bdc2dff2f8b4567") -> ItemTypes.MELEE
        else -> ItemTypes.NONE
    }
}