package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.world303.ios27calculator.data.AppStore

@Composable
fun NoteEditorScreen(
    noteId: String,
    store: AppStore,
    palette: CalcPalette,
    onBack: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Text("Note editor")
    }
}
