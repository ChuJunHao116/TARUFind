package com.example.campuslostandfound.util

/** Each function returns the first error, in the same order as the fields on screen. */
object Validators {
    private fun name(v: String, label: String) = when {
        v.isBlank() -> "$label is required."
        !ValidationUtils.isValidName(v) -> "$label must be 2-50 letters."
        else -> null
    }
    private fun id(v: String) = when {
        v.isBlank() -> "Student ID is required."
        !ValidationUtils.isValidStudentId(v) -> "Student ID must be exactly 7 digits."
        else -> null
    }
    private fun email(v: String) = when {
        v.isBlank() -> "Email is required."
        !ValidationUtils.isValidEmail(v) -> "Email must end with @student.tarc.edu.my"
        else -> null
    }
    private fun password(v: String) = when {
        v.isBlank() -> "Password is required."
        !ValidationUtils.isValidPassword(v) -> "Password needs 6+ characters with letters and numbers."
        else -> null
    }
    fun login(studentId: String, pass: String) = id(studentId) ?: password(pass)
    fun profile(first: String, last: String, studentId: String, mail: String) =
        name(first, "First name") ?: name(last, "Last name") ?: id(studentId) ?: email(mail)
    fun register(first: String, last: String, studentId: String, mail: String, pass: String, confirm: String, otp: String) =
        profile(first, last, studentId, mail) ?: password(pass) ?: when {
            confirm.isBlank() -> "Please confirm your password."
            confirm != pass -> "Passwords do not match."
            otp.isBlank() -> "OTP code is required."
            !otp.trim().matches(Regex("\\d{6}")) -> "OTP must be 6 digits."
            else -> null
        }
    fun item(title: String, location: String, description: String, photos: Int) = when {
        title.isBlank() -> "Item name is required."
        title.trim().length > 100 -> "Item name must be 100 characters or less."
        location.isBlank() -> "Location is required."
        location.trim().length > 100 -> "Location must be 100 characters or less."
        description.trim().length > 500 -> "Description must be 500 characters or less."
        photos > 10 -> "You can attach up to 10 photos."
        else -> null
    }
}
