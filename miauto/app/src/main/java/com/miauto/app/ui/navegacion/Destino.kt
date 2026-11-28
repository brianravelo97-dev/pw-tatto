package com.miauto.app.ui.navegacion

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.ui.graphics.vector.ImageVector
import com.miauto.app.R

enum class Destino(@StringRes val titulo: Int, val icono: ImageVector) {
    INICIO(R.string.nav_inicio, Icons.Rounded.Home),
    MAPAS(R.string.nav_mapas, Icons.Rounded.Map),
    MUSICA(R.string.nav_musica, Icons.Rounded.MusicNote),
    MENSAJES(R.string.nav_mensajes, Icons.Rounded.Sms),
    TELEFONO(R.string.nav_telefono, Icons.Rounded.Phone),
    AJUSTES(R.string.nav_ajustes, Icons.Rounded.Settings),
}

/** Secciones de la barra lateral (Ajustes va aparte, abajo). */
val DestinosPrincipales = listOf(Destino.INICIO, Destino.MAPAS, Destino.MUSICA, Destino.MENSAJES, Destino.TELEFONO)
