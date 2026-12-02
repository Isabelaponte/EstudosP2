package br.edu.ifsp.scl.sc3035018.estudosp2.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.edu.ifsp.scl.sc3035018.estudosp2.BookViewModel
import br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.screen.BookScreen

@Composable
fun BookRoute(
    bookViewModel: BookViewModel,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit
) {
    val book by bookViewModel.currentBook.collectAsStateWithLifecycle()
    val operation by bookViewModel.currentOperation.collectAsStateWithLifecycle()

    BookScreen(
        book = book,
        operation = operation,
        modifier = modifier,
        onSaveAndQuit = { book ->
            bookViewModel.saveBook(book)
            onNavigateBack()
        }
    )
}