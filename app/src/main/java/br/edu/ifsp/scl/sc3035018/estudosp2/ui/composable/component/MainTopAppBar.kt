package br.edu.ifsp.scl.sc3035018.estudosp2.ui.composable.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.edu.ifsp.scl.sc3035018.estudosp2.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTopAppBar(
    showActions: Boolean = true,
    showOnlyRead: Boolean = false,
    onToggleShowOnlyRead: () -> Unit,
    onNavigate: () -> Unit
) {
    TopAppBar(
        title = { Text(stringResource(R.string.app_name)) },
        modifier = Modifier.fillMaxWidth(),
        colors = topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        actions = {
            if (showActions) {
                MainDropdownMenu(
                    showOnlyRead = showOnlyRead,
                    onToggleShowOnlyRead = onToggleShowOnlyRead,
                    onNavigate = onNavigate
                )
            }
        },
    )
}
