package br.edu.ifsp.scl.sc3035018.estudosp2

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book.Companion.INVALID_BOOK_ID
import br.edu.ifsp.scl.sc3035018.estudosp2.model.Operation
import br.edu.ifsp.scl.sc3035018.estudosp2.model.repository.BookRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BookViewModel(application: Application) : AndroidViewModel(application) {
    private val _currentBook = MutableStateFlow(Book())
    val currentBook: StateFlow<Book> = _currentBook.asStateFlow()

    private val _bookList: MutableStateFlow<List<Book>> = MutableStateFlow(emptyList())
    val bookList: StateFlow<List<Book>> = _bookList.asStateFlow()

    private val _currentOperation = MutableStateFlow(Operation.NEW_OR_EDIT)
    val currentOperation: StateFlow<Operation> = _currentOperation.asStateFlow()

    private val _showOnlyRead = MutableStateFlow(false)
    val showOnlyRead: StateFlow<Boolean> = _showOnlyRead.asStateFlow()

    init {
        BookRepository.init(application.applicationContext)
        updateBookList()
    }

    private fun updateBookList() {
        viewModelScope.launch {
            BookRepository.getBooks().collect { books ->
                _bookList.value = books
            }
        }
    }

    fun toggleShowOnlyRead() {
        _showOnlyRead.update { !it }
    }

    fun saveBook(book: Book) {
        viewModelScope.launch {
            if (book.id == INVALID_BOOK_ID) {
                val nextId = (_bookList.value.maxOfOrNull { it.id } ?: 0) + 1
                val newBook = book.copy(id = nextId)
                BookRepository.addBook(newBook)
            } else {
                BookRepository.updateBook(book)
            }
        }
    }

    fun removeBook(book: Book) {
        viewModelScope.launch {
            BookRepository.removeBook(book)
        }
    }

    fun updateCurrentBookAndOperation(book: Book, operation: Operation) {
        _currentBook.value = book
        _currentOperation.value = operation
    }
}