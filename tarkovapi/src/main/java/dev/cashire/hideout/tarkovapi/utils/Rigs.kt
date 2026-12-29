package dev.cashire.hideout.tarkovapi.utils

import android.content.Context
import dev.cashire.hideout.tarkovapi.R
import dev.cashire.hideout.tarkovapi.models.Map
import dev.cashire.hideout.tarkovapi.models.MapInteractive
import dev.cashire.hideout.tarkovapi.models.Rig
import dev.cashire.hideout.tarkovapi.room.models.Quest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.json.JSONObject
import java.lang.reflect.Type

class Rigs(context: Context) {

    var rigs: MutableList<Rig> = mutableListOf()

    init {
        loadMaps(context)
    }

    private fun loadMaps(context: Context) {
        if (rigs.isNullOrEmpty()) {
            val groupListType: Type = object : TypeToken<ArrayList<Rig?>?>() {}.type
            rigs = Gson().fromJson(context.resources.openRawResource(R.raw.rig_images).bufferedReader().use { it.readText() }, groupListType)
        }
    }

    fun getRig(id: String?): Rig? = rigs.find { it.id == id }
}