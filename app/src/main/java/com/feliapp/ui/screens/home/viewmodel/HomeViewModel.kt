package com.feliapp.ui.screens.home.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel() {

/*    var state by mutableStateOf(UiState())
        private set*/

    var searchBarVisible by mutableStateOf(IsSearchBarVisible())
        private set

//    private var data by mutableStateOf(Data())

    var query by mutableStateOf(Query())
        private set

/*
    data class UiState(
        val loading: Boolean = false,
        val clients: List<Client> = emptyList()
    )
*/

/*    data class Data(
        val dataList: List<Client> = emptyList()
    )*/

    data class IsSearchBarVisible(
        val value: Boolean = false
    )

    data class Query(
        val value: TextFieldValue = TextFieldValue()
    )

/*    init {
        viewModelScope.launch {
            state = UiState(loading = true)
            data = Data(dataList = repository.fetchClients())
            state = if (data.dataList.isNotEmpty()) {
                UiState(
                    loading = false,
                    clients = data.dataList
                )
            } else {
                UiState(loading = true)
            }

        }
    }*/

    fun saveQuery(valueQuery: TextFieldValue) {
        query = Query(value = valueQuery)
    }

    fun onCleanQuery() {
        query = Query()
        filterList(query.value)
    }

    fun isQueryEmpty(): Boolean {
        return query.value == TextFieldValue()
    }

    fun onSaveSearchBarVisibility(value: Boolean) {
//        searchBarVisible = IsSearchBarVisible(value = value)
    }

/*    fun saveClientId(key: String) {
        viewModelScope.launch { repository.saveClientId(key) } // probar sin scope
    }*/

    fun filterList(query: TextFieldValue) { //probar sin scope
/*        viewModelScope.launch {
            if (query.text.isNotEmpty()) {
                state = UiState(loading = true)
                val listAux = data.dataList
                    .filter { it.name.lowercase().contains(query.text.lowercase()) }
                state = UiState(
                    loading = false,
                    clients = listAux
                )
            } else {
                state = UiState(
                    loading = false,
                    clients = data.dataList
                )
            }
        }*/
    }

    fun getCompleteList() { //probar sin scope
/*        viewModelScope.launch {
            state = UiState(loading = true)
            state = UiState(
                loading = false,
                clients = data.dataList
            )*/
        }
    }
