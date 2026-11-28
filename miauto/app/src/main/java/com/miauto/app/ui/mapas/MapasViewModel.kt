package com.miauto.app.ui.mapas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miauto.app.data.PreferenciasRepository
import com.miauto.app.data.modelo.Preferencias
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MapasViewModel(repo: PreferenciasRepository) : ViewModel() {
    val preferencias: StateFlow<Preferencias> = repo.preferencias
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Preferencias())
}
