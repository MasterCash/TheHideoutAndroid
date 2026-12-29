package dev.cashire.hideout.features.weapons.builder.viewmodel

import androidx.lifecycle.MutableLiveData
import dev.cashire.hideout.tarkovapi.repository.ModsRepo
import dev.cashire.hideout.tarkovapi.repository.TarkovRepo
import dev.cashire.hideout.SearchViewModel
import dev.cashire.hideout.firebase.WeaponBuildFirestore
import dev.cashire.hideout.utils.uid
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.ktx.Firebase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class WeaponLoadoutViewModel @Inject constructor(
        private val tarkovRepo: TarkovRepo,
        private val modsRepo: ModsRepo
) : SearchViewModel() {

    private val _userLoadouts = MutableLiveData<List<WeaponBuildFirestore>?>(null)
    val userLoadouts = _userLoadouts

    init {
        Firebase.firestore.collection("loadouts").whereEqualTo("uid", uid()).addSnapshotListener { value, error ->
            val loadouts = ArrayList<WeaponBuildFirestore>()

            if (value != null) {
                for (doc in value) {
                    val loadout = doc?.toObject<WeaponBuildFirestore>()
                    loadout?.id = doc.id
                    loadout?.let {
                        loadouts.add(it)
                    }

                }
            }
            _userLoadouts.value = loadouts
        }
    }
}