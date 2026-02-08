package com.feliapp.ui.screens.stock.products

import android.util.Log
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
    isSearchBarVisible: HomeViewModel.IsSearchBarVisible,
    query: HomeViewModel.Query,
    vm: HomeViewModel,
    scrollBehavior: TopAppBarScrollBehavior
) {
    val focusRequester = remember { FocusRequester() }
    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract(),
        onResult = { result ->
            val resultCode = result.contents ?: "No hay resultado"
            Log.i("ScanCodeScreen", "resultCode: $resultCode")
            vm.saveQuery(TextFieldValue(resultCode))
            vm.search()
        }
    )
    Box(
//        modifier = Modifier.height(105.dp),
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
                    vm.search()
                },
                onCleanQuery = { vm.onCleanQuery() },
                onScanQuery = {
                    val scanOptions = ScanOptions().apply {
                        setBeepEnabled(true)
                        setCaptureActivity(CaptureActivityPortrait::class.java)
                        setOrientationLocked(false)
                    }
                    scanLauncher.launch(scanOptions)

                },
                onClose = {
                    vm.onSaveSearchBarVisibility(false)
                    vm.onCleanQuery()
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