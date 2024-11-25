package com.feliapp.ui.screens.home.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.hilt.navigation.compose.hiltViewModel
import com.feliapp.ui.screens.home.common.Fab
import com.feliapp.ui.screens.home.viewmodel.HomeViewModel
import com.feliapp.ui.theme.Screen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: HomeViewModel = hiltViewModel()) {
    Screen {
        val query = vm.query
        val isSearchBarVisible = vm.searchBarVisible
        val focusRequester = remember { FocusRequester() }
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        val scope = rememberCoroutineScope()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        Scaffold(
            topBar = {
                SetHomeTopBar(
                    isSearchBarVisible = isSearchBarVisible,
                    query = query,
                    vm = vm,
                    focusRequester = focusRequester,
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = { Fab(onClick = { scope.launch { sheetState.show() } }) },
            floatingActionButtonPosition = FabPosition.End,
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "Hola Feli App")
            }
        }
    }
}