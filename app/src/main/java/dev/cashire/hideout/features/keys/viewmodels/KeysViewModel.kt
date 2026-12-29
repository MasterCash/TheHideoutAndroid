package dev.cashire.hideout.features.keys.viewmodels

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import dev.cashire.hideout.tarkovapi.UserSettingsModel
import dev.cashire.hideout.tarkovapi.room.models.Item
import dev.cashire.hideout.SearchViewModel
import dev.cashire.hideout.firebase.FSUser
import dev.cashire.hideout.firebase.User
import dev.cashire.hideout.utils.questsFirebase
import dev.cashire.hideout.utils.uid
import dev.cashire.hideout.utils.userFirestore

import dev.cashire.hideout.utils.userRefTracker
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.ktx.getValue
import com.google.firebase.firestore.FieldValue
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class KeysViewModel @Inject constructor() : SearchViewModel() {

    var sortBy = MutableLiveData(UserSettingsModel.keySort.value)

    fun setSort(int: Int) {
        sortBy.value = int
        viewModelScope.launch {
            UserSettingsModel.keySort.update(int)
        }
    }

    fun toggleKey(item: Item, fsUser: FSUser) {
        if (fsUser.hasKey(item)) {
            userFirestore()?.update("keys.${item.id}", FieldValue.delete())
        } else {
            userFirestore()?.update("keys.${item.id}", true)
        }
    }
}