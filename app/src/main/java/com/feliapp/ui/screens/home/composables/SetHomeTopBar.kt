package com.feliapp.ui.screens.home.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.feliapp.R
import com.feliapp.ui.screens.home.common.MainTopAppBar
import com.feliapp.ui.screens.home.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetHomeTopBar(
    isSearchBarVisible: HomeViewModel.IsSearchBarVisible,
    query: HomeViewModel.Query,
    vm: HomeViewModel,
    focusRequester: FocusRequester,
    scrollBehavior: TopAppBarScrollBehavior
) {
    Box(
        modifier = Modifier.height(105.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = isSearchBarVisible.value,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
        ) {
            SearchbarTopBar(
                query = query.value,
                onQueryChange = { newQuery ->
                    vm.saveQuery(newQuery)
                    vm.filterList(newQuery)
                },
                onCleanQuery = { vm.onCleanQuery() },
                onClose = {
                    vm.onSaveSearchBarVisibility(false)
                    vm.onCleanQuery()
                    vm.getCompleteList()
                },
                focusRequester = focusRequester
            )
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
        }
        AnimatedVisibility(
            visible = !isSearchBarVisible.value,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
        ) {
            MainTopAppBar(
                title = stringResource(id = R.string.app_name) + " - " + stringResource(
                    id = R.string.TitleHomeScreen
                ),
                scrollBehavior = scrollBehavior,
                onSearchIconClick = {
                    vm.onSaveSearchBarVisibility(vm.isQueryEmpty())
                },
            )
        }
    }
}