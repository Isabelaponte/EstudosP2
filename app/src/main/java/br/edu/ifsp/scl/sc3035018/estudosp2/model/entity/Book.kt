package br.edu.ifsp.scl.sc3035018.estudosp2.model.entity

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "book")
data class Book(
    @PrimaryKey val id: Int = INVALID_BOOK_ID,
    @ColumnInfo(name = "title") val title: String = "",
    @ColumnInfo(name = "author") val author: String = "",
    @ColumnInfo(name = "year") val year: Int = 0,
    @ColumnInfo(name = "read") val read: Boolean = false
): Parcelable {
    companion object {
        const val INVALID_BOOK_ID = -1
    }
}