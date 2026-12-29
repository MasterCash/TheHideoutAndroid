package dev.cashire.hideout.features.weapons.mods.viewmodel

import dev.cashire.hideout.tarkovapi.repository.ModsRepo
import dev.cashire.hideout.tarkovapi.repository.TarkovRepo
import dev.cashire.hideout.SearchViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ModPickerViewModel @Inject constructor(
        private val tarkovRepo: TarkovRepo,
        private val modsRepo: ModsRepo
) : SearchViewModel() {

}