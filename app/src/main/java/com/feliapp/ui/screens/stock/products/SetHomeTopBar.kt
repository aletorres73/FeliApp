package com.feliapp.ui.screens.stock.products

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import com.feliapp.CaptureActivityPortrait
import com.feliapp.R
import com.feliapp.ui.screens.common.MainTopAppBar
import com.feliapp.ui.viewmodel.HomeViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetHomeTopBar(
    state: HomeViewModel.UiState,
    vm: HomeViewModel,
    scrollBehavior: TopAppBarScrollBehavior,
    onMenuIconClick: (Any) -> Unit,
    onOpenNavigationSheet: (() -> Unit)? = null,
    onOpenRestockReport: () -> Unit = {}
) {
    val focusRequester = remember { FocusRequester() }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val code = result.contents ?: return@rememberLauncherForActivityResult
            vm.onQueryChange(TextFieldValue(code))
        }
    )

    Box(contentAlignment = Alignment.BottomCenter) {

        AnimatedVisibility(
            visible = state.searchVisible,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut()
        ) {
            SearchbarTopBar(
                query = state.query,
                onQueryChange = vm::onQueryChange,
                onCleanQuery = vm::cleanQuery,
                onScanQuery = {
                    val options = ScanOptions().apply {
                        setBeepEnabled(true)
                        setCaptureActivity(CaptureActivityPortrait::class.java)
                        setOrientationLocked(false)
                    }
                    scanLauncher.launch(options)
                },
                onClose = {
                    vm.showSearch(false)
                    vm.cleanQuery()
                },
                focusRequester = focusRequester
            )

            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
        }

        AnimatedVisibility(
            visible = !state.searchVisible,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut()
        ) {
            MainTopAppBar(
                title = stringResource(id = R.string.app_name) + " - " +
                        stringResource(id = R.string.TitleHomeScreen),
                scrollBehavior = scrollBehavior,
                unreadNotificationCount = state.unreadNotificationCount,
                onSearchIconClick = {
                    vm.showSearch(true)
                },
                onOpenNavigationSheet = onOpenNavigationSheet,
                onOpenRestockReport = onOpenRestockReport,
                onMenuIconClick = { nav -> onMenuIconClick(nav) }
            )
        }
    }
}
