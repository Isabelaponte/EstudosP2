package br.edu.ifsp.scl.sc3035018.estudosp2.model.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM book")
    fun getBooks(): Flow<List<Book>>
    @Query("SELECT * FROM book WHERE id = :id")
    suspend fun getBookById(id: Int): Book
    @Insert
    suspend fun addBook(book: Book)
    @Update
    suspend fun updateBook(book: Book)
    @Delete
    suspend fun removeBook(book: Book)
}