package com.example.data

data class Prenotazione(
    val id: String,
    val data: String,
    val oraInizio: String,
    val oraFine: String,
    val conducente: String,
    val note: String = "",
    val createdByUid: String = ""
)
