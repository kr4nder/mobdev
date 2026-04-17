package io.github.mobdev

// модель контакта с расширенной информацией
data class Contact(
    val name: String?,
    val phones: List<String>,
    val emails: List<String>
)