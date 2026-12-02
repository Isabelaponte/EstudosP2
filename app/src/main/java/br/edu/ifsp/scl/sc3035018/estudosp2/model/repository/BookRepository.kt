package br.edu.ifsp.scl.sc3035018.estudosp2.model.repository

import android.content.Context
import androidx.room.Room
import br.edu.ifsp.scl.sc3035018.estudosp2.model.dao.BookDao
import br.edu.ifsp.scl.sc3035018.estudosp2.model.database.BookDatabase
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book

object BookRepository {
    private lateinit var applicationContext: Context
    fun init(applicationContext: Context) {
        this.applicationContext = applicationContext
    }

    private val bookDao: BookDao by lazy {
        Room.databaseBuilder(
            applicationContext,
            BookDatabase::class.java,
            "book_database"
        ).build().bookDao()
    }

    fun getBooks() = bookDao.getBooks()
    suspend fun getBookById(id: Int) = bookDao.getBookById(id)
    suspend fun addBook(book: Book) = bookDao.addBook(book)
    suspend fun updateBook(book: Book) = bookDao.updateBook(book)
    suspend fun removeBook(book: Book) = bookDao.removeBook(book)
}