package com.example.optimus

import SousStructure

data class Structure(
    var id: String = "",
    val nom: String = "",
    val adresse: String = "",
    val telephone: String = "",
    val categorie: String = "",
    val horaire: String = "",
    val description: String = "",
    val status: String = "ouvert",
    val password: String = "",
    val logoUrl: String = "",
    val role: String = "structure",
    val vues: Int = 0,
    val derniere_maj: String = "",
    val creatorId: String = "" // ID de l'utilisateur qui a créé la structure
)

