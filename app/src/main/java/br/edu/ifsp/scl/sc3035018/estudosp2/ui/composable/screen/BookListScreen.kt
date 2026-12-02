package br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.screen

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book

@Composable
fun BookListScreen(
    bookList: List<Book>,
    modifier: Modifier = Modifier,
    onViewBook: (Book) -> Unit,
    onEditBook: (Book) -> Unit,
    onRemoveBook: (Book) -> Unit,
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(items = bookList, key = { it.id }) { book ->
            var expanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = { onViewBook(book) },
                        onLongClick = { expanded = true }
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(text = book.title)
                        Text(text = book.author)
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = true}
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        onClick = {
                            onEditBook(book)
                            expanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove") },
                        onClick = {
                            onRemoveBook(book)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}