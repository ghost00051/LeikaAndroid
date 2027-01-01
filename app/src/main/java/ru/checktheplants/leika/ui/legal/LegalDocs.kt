package ru.checktheplants.leika.ui.legal

data class LegalDoc(
    val id: String,
    val title: String,
    val assetPath: String
)


object LegalDocs {
    val privacy = LegalDoc(
        id = "privacy",
        title = "Политика обработки персональных данных",
        assetPath = "legal/privacy_policy.pdf"
    )
    val consent = LegalDoc(
        id = "consent",
        title = "Согласие на обработку персональных данных",
        assetPath = "legal/personal_data_consent.pdf"
    )
    val terms = LegalDoc(
        id = "terms",
        title = "Пользовательское соглашение",
        assetPath = "legal/user_agreement.pdf"
    )

    fun byId(id: String): LegalDoc = when (id) {
        privacy.id -> privacy
        consent.id -> consent
        else -> terms
    }
}
