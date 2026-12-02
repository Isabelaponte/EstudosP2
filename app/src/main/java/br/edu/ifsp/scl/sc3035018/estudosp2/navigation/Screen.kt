package br.edu.ifsp.scl.sc3035018.estudosp2.navigation

sealed class Screen(val route: String) {
    data object BookList: Screen("book_list_screen")
    data object Book: Screen("book_screen")
}