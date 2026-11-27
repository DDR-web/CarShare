package com.example.ui

import com.example.data.Prenotazione

sealed class UiState {
    data object Loading : UiState()
    data class Success(val prenotazioni: List<Prenotazione>) : UiState()
    data class Error(val message: String) : UiState()
}
