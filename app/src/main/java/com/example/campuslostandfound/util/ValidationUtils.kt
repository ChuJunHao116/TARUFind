package com.example.campuslostandfound.util

object ValidationUtils {
    private val studentIdRegex = Regex("^\\d{7}$") // Exactly 7 digits
    private val phoneRegex = Regex("^1[0-9]{8,9}$")
    private val studentEmailRegex = Regex("^[A-Za-z0-9._%+-]+@student\\.tarc\\.edu\\.my$")

    fun isValidStudentId(studentId: String): Boolean {
        return studentIdRegex.matches(studentId.trim())
    }

    fun isValidName(name: String): Boolean {
        return name.trim().length in 2..50 && name.trim().all { it.isLetter() || it.isWhitespace() }
    }

    fun isValidEmail(email: String): Boolean {
        return email.isNotBlank() && studentEmailRegex.matches(email.trim().lowercase())
    }

    fun isValidPhone(phone: String): Boolean {
        return phone.isBlank() || (phone.trim().all { it.isDigit() } && phoneRegex.matches(phone.trim()))
    }

    fun isValidPassword(password: String): Boolean {
        return password.length >= 6 && password.any { it.isLetter() } && password.any { it.isDigit() }
    }

    fun sanitizeSearchQuery(query: String): String {
        return query.take(50).replace(Regex("[,()%*]"), " ").trim()
    }
}
