package dev.cashire.hideout.features.ammunition.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dev.cashire.hideout.tarkovapi.repository.TarkovRepo
import dev.cashire.hideout.tarkovapi.room.models.Ammo
import dev.cashire.hideout.tarkovapi.room.models.Item
import dev.cashire.hideout.SearchViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AmmoViewModel @Inject constructor(
    private val repository: TarkovRepo
) : SearchViewModel() {

    private val _ammoDetails = MutableLiveData<Ammo?>(null)
    val ammoDetails = _ammoDetails

    fun getAmmo(id: String) {
        viewModelScope.launch {
            repository.getAmmoByID(id).collect {
                _ammoDetails.value = it
            }
        }
    }

    private val _selectedArmor = MutableLiveData<Item?>(null)
    val selectedArmor = _selectedArmor

    fun selectArmor(item: Item) {
        _selectedArmor.value = item
    }

}