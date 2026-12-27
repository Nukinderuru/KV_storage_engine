package nukinderuru

data class StudentRecordPatch(
    val lastName: String? = null,
    val firstName: String? = null,
    val birthYear: Int? = null,
    val city: String? = null,
    val coins: Int? = null
)
