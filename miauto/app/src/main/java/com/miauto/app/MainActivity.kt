package com.miauto.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.miauto.app.services.VozService
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.miauto.app.ui.navegacion.MiAutoScaffold
import com.miauto.app.ui.theme.MiAutoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Mantener la pantalla encendida mientras MiAuto está abierta.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ocultarBarrasDelSistema()

        // El asistente «Waton» escucha mientras MiAuto está abierta (según Ajustes).
        val contenedor = (application as MiAutoApp).contenedor
        contenedor.appActiva = true
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                contenedor.preferencias.preferencias.map { it.escucharWaton }.distinctUntilChanged().collect { escuchar ->
                    if (escuchar) VozService.iniciar(this@MainActivity) else VozService.detener(this@MainActivity)
                }
            }
        }

        setContent {
            MiAutoTheme {
                MiAutoScaffold()
            }
        }
    }

    override fun onDestroy() {
        // Al cerrar MiAuto de verdad (no al girar ni al pasar a otra app) se apaga el micrófono.
        if (isFinishing) {
            (application as MiAutoApp).contenedor.appActiva = false
            VozService.detener(this)
        }
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) ocultarBarrasDelSistema()
    }

    /** Pantalla completa: las barras reaparecen al deslizar desde el borde. */
    private fun ocultarBarrasDelSistema() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
