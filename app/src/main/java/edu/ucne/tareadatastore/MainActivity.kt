package edu.ucne.tareadatastore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.ucne.tareadatastore.data.AppStatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppStatsScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AppStatsScreen(
    modifier: Modifier = Modifier,
    viewModel: MainActivityViewModel = hiltViewModel()
) {
    val uiState by viewModel.state.collectAsState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator()
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Contador de aperturas: ${uiState.openCount}",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Última vez: ${uiState.formattedLastOpenedDate}",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

data class MainActivityState(
    val openCount: Int = 0,
    val formattedLastOpenedDate: String = "",
    val isLoading: Boolean = true
)

sealed class MainActivityEvents {
    object RecordAppOpen : MainActivityEvents()
}

@HiltViewModel
class MainActivityViewModel @Inject constructor(
    private val repository: AppStatsRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MainActivityState())
    val state: StateFlow<MainActivityState> = _state.asStateFlow()

    init {
        observeStats()
    }

    private fun observeStats() {
        viewModelScope.launch {
            repository.appStatsFlow
                .collect { protoStats ->
                    _state.update {
                        it.copy(
                            openCount = protoStats.openCount,
                            formattedLastOpenedDate = formatTimestamp(protoStats.lastOpenedTimestamp),
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun processIntent(intent: MainActivityEvents) {
        when (intent) {
            is MainActivityEvents.RecordAppOpen -> {
                viewModelScope.launch {
                    repository.recordAppOpen(System.currentTimeMillis())
                }
            }
        }
    }

    private fun formatTimestamp(timestamp: Long): String {
        if (timestamp == 0L) return "Esta es la primera vez"
        val sdf = SimpleDateFormat("dd/MM/yyyy 'a las' HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}