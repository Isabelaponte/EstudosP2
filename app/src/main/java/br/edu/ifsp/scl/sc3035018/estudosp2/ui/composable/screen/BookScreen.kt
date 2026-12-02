package br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book
import br.edu.ifsp.scl.sc3035018.estudosp2.model.Operation

@Composable
fun BookScreen(
    book: Book,
    operation: Operation,
    modifier: Modifier,
    onSaveAndQuit: (Book) -> Unit
) {
    var currentBook by rememberSaveable() { mutableStateOf(book) }
    var showYearError by rememberSaveable() { mutableStateOf(false) }
    val isFieldEnabled = operation == Operation.NEW_OR_EDIT

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = currentBook.title,
            label = { Text(text = "Title") },
            onValueChange = { currentBook = currentBook.copy(title = it) },
            enabled = isFieldEnabled,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = currentBook.author,
            label = { Text(text = "Author") },
            onValueChange = { currentBook = currentBook.copy(author = it) },
            enabled = isFieldEnabled,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = if (currentBook.year == 0) "" else currentBook.year.toString(),
            label = { Text(text = "Year") },
            onValueChange = { value ->
                if (value.length <= 4 && value.all { it in '0' .. '9' }) {
                    currentBook = currentBook.copy(year = value.toIntOrNull() ?: 0)
                    showYearError = false
                } else {
                    showYearError = true
                }
            },
            isError = showYearError,
            supportingText = { if (showYearError) Text("Ta errado paizao")},
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            enabled = isFieldEnabled,
            modifier = Modifier.fillMaxWidth()
        )
        Switch(
            checked = currentBook.read,
            onCheckedChange = { currentBook = currentBook.copy(read = it)},
            enabled = isFieldEnabled,
        )

        if (isFieldEnabled) {
            Button(
                onClick = { onSaveAndQuit(currentBook) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Save and Quit")
            }
        }
    }
}