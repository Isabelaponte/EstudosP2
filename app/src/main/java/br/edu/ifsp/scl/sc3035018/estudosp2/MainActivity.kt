package br.edu.ifsp.scl.sc3035018.estudosp2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.edu.ifsp.scl.sc3035018.estudosp2.model.Operation
import br.edu.ifsp.scl.sc3035018.estudosp2.model.entity.Book
import br.edu.ifsp.scl.sc3035018.estudosp2.navigation.MainNavHost
import br.edu.ifsp.scl.sc3035018.estudosp2.navigation.Screen
import br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.component.MainTopAppBar
import br.edu.ifsp.scl.sc3035018.estudosp2.ui.theme.EstudosP2Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val navHostController = rememberNavController()

            val bookViewModel: BookViewModel by viewModels()
            val showOnlyRead by bookViewModel.showOnlyRead.collectAsStateWithLifecycle()

            val navBackStackEntry by navHostController.currentBackStackEntryAsState()
            val showActions = navBackStackEntry?.destination?.route == Screen.BookList.route

            EstudosP2Theme {
                Scaffold(
                    topBar = {
                        MainTopAppBar(
                            showActions = showActions,
                            showOnlyRead = showOnlyRead,
                            onToggleShowOnlyRead = bookViewModel::toggleShowOnlyRead
                        ) {
                            bookViewModel.updateCurrentBookAndOperation(book = Book(), operation = Operation.NEW_OR_EDIT)
                            navHostController.navigate(Screen.Book.route)
                        }
                    },
                ) { innerPadding ->
                    MainNavHost(
                        navHostController = navHostController,
                        bookViewModel = bookViewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}