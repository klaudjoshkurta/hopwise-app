package com.klaudjoshkurta.hopwise.ui.todo

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.common.components.AppButton
import com.klaudjoshkurta.hopwise.ui.common.components.DashedDivider
import com.klaudjoshkurta.hopwise.ui.common.components.EmptyState
import com.klaudjoshkurta.hopwise.ui.home.components.MarkerTodoRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeneralTodosScreen(
    onBack: () -> Unit,
    onAddTodo: () -> Unit,
    onAssignLocation: (todoId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GeneralTodosViewModel = hiltViewModel(),
) {
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val doneCount = todos.count { it.done }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.nav_todos),
                            modifier = Modifier.semantics { heading() },
                        )
                        if (todos.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.marker_todos_progress, doneCount, todos.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_left), contentDescription = stringResource(R.string.cd_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            if (todos.isNotEmpty()) {
                FloatingActionButton(
                    onClick = onAddTodo,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.navigationBarsPadding(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = stringResource(R.string.marker_todos_add),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    ) { padding ->
        if (todos.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize().padding(padding).navigationBarsPadding(),
            ) {
                EmptyState(
                    title = stringResource(R.string.marker_todos_empty_title),
                    message = stringResource(R.string.general_todos_empty_body),
                    icon = R.drawable.ic_list_todo,
                    action = {
                        AppButton(
                            text = stringResource(R.string.marker_todos_add_first),
                            onClick = onAddTodo,
                            icon = R.drawable.ic_plus,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp,
                ),
            ) {
                itemsIndexed(todos, key = { _, todo -> todo.id }) { index, todo ->
                    if (index > 0) DashedDivider()
                    MarkerTodoRow(
                        todo = todo,
                        onToggle = { viewModel.onToggleTodo(todo.id) },
                        onDelete = { viewModel.onDeleteTodo(todo.id) },
                        onAssignLocation = { onAssignLocation(todo.id) },
                    )
                }
            }
        }
    }
}
