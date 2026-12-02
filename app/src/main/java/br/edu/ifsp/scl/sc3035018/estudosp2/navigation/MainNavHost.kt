package br.edu.ifsp.scl.sc3035018.estudosp2.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import br.edu.ifsp.scl.sc3035018.estudosp2.BookViewModel

@Composable
fun MainNavHost(
    navHostController: NavHostController,
    bookViewModel: BookViewModel,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navHostController,
        startDestination = Screen.BookList.route,
        modifier = modifier
    ) {
        composable(route = Screen.BookList.route) {
            BookListRoute(
                bookViewModel = bookViewModel,
                onNavigate = { navHostController.navigate(Screen.Book.route) }
            )
        }
        composable(route = Screen.Book.route) {
            BookRoute(bookViewModel) { navHostController.popBackStack() }
        }
    }
}
