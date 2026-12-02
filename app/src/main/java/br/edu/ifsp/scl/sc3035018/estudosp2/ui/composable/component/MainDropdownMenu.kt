package br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun MainDropdownMenu(
    showOnlyRead: Boolean,
    onToggleShowOnlyRead: () -> Unit,
    onNavigate: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = !expanded }) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options"
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("New Book") },
                onClick = {
                    onNavigate()
                    expanded = false
                }
            )
            DropdownMenuItem(
                text = { Text("Show only read books") },
                trailingIcon = {
                    if (showOnlyRead) Icon(Icons.Default.Check, contentDescription = "Selected")
                },
                onClick = {
                    onToggleShowOnlyRead()
                    expanded = false
                }
            )
        }
    }
}