package br.edu.ifsp.scl.sc3035018.estudosp2.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.edu.ifsp.scl.sc3035018.estudosp2.BookViewModel
import br.edu.ifsp.scl.sc3035018.estudosp2.model.Operation
import br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.screen.BookListScreen

@Composable
fun BookListRoute(
    bookViewModel: BookViewModel,
    modifier: Modifier = Modifier,
    onNavigate: () -> Unit
) {
    val showOnlyRead by bookViewModel.showOnlyRead.collectAsStateWithLifecycle()
    val bookList by bookViewModel.bookList.collectAsStateWithLifecycle()

    BookListScreen(
        bookList = if (showOnlyRead) bookList.filter { it.read } else bookList,
        modifier = modifier,
        onViewBook = { book ->
            bookViewModel.updateCurrentBookAndOperation(
                book = book,
                operation = Operation.VIEW
            )
            onNavigate()
        },
        onEditBook = { book ->
            bookViewModel.updateCurrentBookAndOperation(
                book = book,
                operation = Operation.NEW_OR_EDIT
            )
            onNavigate()
        },
        onRemoveBook = { book ->
            bookViewModel.removeBook(book)
        }
    )
}