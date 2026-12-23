package com.appzx.manager.data

enum class AppCategory(
    val label: String,
    val shortLabel: String
) {
    USER(label = "Usuário", shortLabel = "Usuário"),
    BLOATWARE(label = "Bloatware", shortLabel = "Bloatware"),
    SYSTEM(label = "Sistema", shortLabel = "Sistema")
}

enum class SortOrder(val label: String) {
    NAME_ASC("Nome (A–Z)"),
    SIZE_DESC("Maior tamanho"),
    RECENT_DESC("Mais recentes")
}
