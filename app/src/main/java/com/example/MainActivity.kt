package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.duo.ui.DuoApp
import com.example.duo.viewmodel.DuoViewModel

class MainActivity : ComponentActivity() {

    private lateinit var duoViewModel: DuoViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        duoViewModel = ViewModelProvider(this)[DuoViewModel::class.java]

        setContent {
            DuoApp(
                viewModel = duoViewModel,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    override fun onPause() {
        super.onPause()
        if (::duoViewModel.isInitialized) {
            duoViewModel.saveSessionState()
        }
    }

    override fun onStop() {
        super.onStop()
        if (::duoViewModel.isInitialized) {
            duoViewModel.saveSessionState()
        }
    }
}
