package com.example.campuslostandfound.data

import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import android.util.Log
import com.example.campuslostandfound.model.ActivityRecord
import com.example.campuslostandfound.model.ClaimRecord
import com.example.campuslostandfound.model.User
import io.github.jan.supabase.functions.functions
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object UserRepositoryInstance {
    private val scope = CoroutineScope(Dispatchers.IO)
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _activityHistory = MutableStateFlow<List<ActivityRecord>>(emptyList())
    val activityHistory: StateFlow<List<ActivityRecord>> = _activityHistory.asStateFlow()

    private val _claimHistory = MutableStateFlow<List<ClaimRecord>>(emptyList())
    val claimHistory: StateFlow<List<ClaimRecord>> = _claimHistory.asStateFlow()

    fun addActivity(title: String, type: String, date: String, status: String) {
        val newAct = ActivityRecord("act_${System.currentTimeMillis()}", title, type, date, status)
        _activityHistory.value = listOf(newAct) + _activityHistory.value
    }

    fun login(studentId: String, pass: String): Boolean {
        val trimmed = studentId.trim()
        val trimmedPass = pass.trim()
        var success = false
        runBlocking(Dispatchers.IO) {
            try {
                val users = SupabaseClient.client.from("student")
                    .select {
                        filter { eq("student_id", trimmed) }
                    }
                    .decodeList<User>()
                
                val found = users.find { it.password == pass || it.password == trimmedPass }
                if (found != null) {
                    _currentUser.value = found
                    success = true
                } else {
                    Log.w("UserRepository", "User $trimmed found = ${users.isNotEmpty()}, password match failed.")
                }
            } catch (e: Exception) {
                Log.e("UserRepository", "Login Supabase error: ${e.message}", e)
            }
        }
        return success
    }

    fun register(firstName: String, lastName: String, studentId: String, pass: String, email: String): Boolean {
        val trimmedStudentId = studentId.trim()
        if (trimmedStudentId.length != 7 || !trimmedStudentId.all { it.isDigit() }) {
            return false
        }
        if (firstName.isNotBlank() && lastName.isNotBlank() && trimmedStudentId.isNotBlank() && pass.isNotBlank() && email.isNotBlank()) {
            var exists = false
            runBlocking(Dispatchers.IO) {
                try {
                    val existing = SupabaseClient.client.from("student")
                        .select {
                            filter { eq("student_id", trimmedStudentId) }
                        }
                        .decodeList<User>()
                    if (existing.isNotEmpty()) {
                        exists = true
                    }
                } catch (e: Exception) {
                    Log.e("UserRepository", "Check duplicate error: ${e.message}")
                }
            }

            if (exists) {
                return false
            }

            val newUser = User(
                studentId = trimmedStudentId,
                firstName = firstName.trim(),
                lastName = lastName.trim(),
                email = email.trim().lowercase(),
                password = pass
            )
            val saved = runBlocking(Dispatchers.IO) {
                try {
                    SupabaseClient.client.from("student").insert(newUser)
                    true
                } catch (e: Exception) {
                    Log.e("UserRepository", "Register error: ${e.message}")
                    false
                }
            }
            if (!saved) return false
            _currentUser.value = newUser
            return true
        }
        return false
    }

    fun logout() {
        _currentUser.value = null
    }

    fun updateProfile(firstName: String, lastName: String, email: String, studentId: String, avatarUrl: String) {
        _currentUser.value?.let { current ->
            val updated = current.copy(
                firstName = firstName,
                lastName = lastName,
                email = email,
                studentId = studentId,
                avatarUrl = avatarUrl
            )
            _currentUser.value = updated
            scope.launch {
                try {
                    SupabaseClient.client.from("student").update({
                        set("first_name", firstName)
                        set("last_name", lastName)
                        set("email", email)
                        set("avatar_url", avatarUrl)
                    }) {
                        filter { eq("student_id", current.studentId) }
                    }
                } catch (e: Exception) {
                    Log.e("UserRepository", "Update profile Supabase error: ${e.message}")
                }
            }
        }
    }

    fun changePassword(oldPass: String, newPass: String): Boolean {
        val current = _currentUser.value ?: return false
        if (current.password == oldPass && newPass.length >= 6) {
            val updated = current.copy(password = newPass)
            _currentUser.value = updated
            scope.launch {
                try {
                    SupabaseClient.client.from("student").update({
                        set("password", newPass)
                    }) {
                        filter { eq("student_id", current.studentId) }
                    }
                } catch (e: Exception) {
                    Log.e("UserRepository", "Change password error: ${e.message}")
                }
            }
            return true
        }
        return false
    }

    fun resetPassword(email: String, newPass: String): Boolean = runBlocking(Dispatchers.IO) {
        try {
            val ok = SupabaseClient.client.postgrest
                .rpc("reset_password", buildJsonObject { put("new_password", newPass) })
                .decodeAs<Boolean>()
            if (ok) _currentUser.value?.let { _currentUser.value = it.copy(password = newPass) }
            ok
        } catch (e: Exception) {
            Log.e("UserRepository", "Reset password error: ${e.message}")
            false
        }
    }

    suspend fun sendOtp(email: String, purpose: String): Boolean = try {
        SupabaseClient.client.auth.signInWith(OTP) { this.email = email.trim().lowercase() }
        true
    } catch (e: Exception) {
        Log.e("UserRepository", "Send OTP error ($purpose): ${e.message}")
        false
    }

    suspend fun verifyOtp(email: String, code: String, purpose: String): Boolean = try {
        SupabaseClient.client.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL, email = email.trim().lowercase(), token = code.trim())
        true
    } catch (e: Exception) {
        Log.e("UserRepository", "Verify OTP error ($purpose): ${e.message}")
        false
    }

    suspend fun duplicateError(id: String, email: String): String? = try {
        val table = SupabaseClient.client.from("student")
        when {
            table.select { filter { eq("student_id", id.trim()) } }.decodeList<User>().isNotEmpty() -> "Student ID is already registered."
            table.select { filter { eq("email", email.trim().lowercase()) } }.decodeList<User>().isNotEmpty() -> "Email is already registered."
            else -> null
        }
    } catch (e: Exception) {
        "Cannot reach the server. Please try again."
    }

    suspend fun restoreSession(id: String) {
        try {
            _currentUser.value = SupabaseClient.client.from("student")
                .select { filter { eq("student_id", id) } }.decodeList<User>().firstOrNull()
        } catch (e: Exception) {
            Log.e("UserRepository", "Restore error: ${e.message}")
        }
    }

    fun deleteAccount(): Boolean {
        _currentUser.value?.let { current ->
            scope.launch {
                try {
                    SupabaseClient.client.from("student").delete {
                        filter { eq("student_id", current.studentId) }
                    }
                } catch (e: Exception) {
                    Log.e("UserRepository", "Delete account error: ${e.message}")
                }
            }
        }
        _currentUser.value = null
        return true
    }
}

class UserRepository {
    val currentUser = UserRepositoryInstance.currentUser
    val activityHistory = UserRepositoryInstance.activityHistory
    val claimHistory = UserRepositoryInstance.claimHistory

    fun login(id: String, pass: String) = UserRepositoryInstance.login(id, pass)
    fun register(f: String, l: String, id: String, pass: String, email: String) = UserRepositoryInstance.register(f, l, id, pass, email)
    fun logout() = UserRepositoryInstance.logout()
    fun updateProfile(f: String, l: String, email: String, id: String, avatar: String) = UserRepositoryInstance.updateProfile(f, l, email, id, avatar)
    fun changePassword(old: String, new: String) = UserRepositoryInstance.changePassword(old, new)
    fun resetPassword(email: String, newPass: String) = UserRepositoryInstance.resetPassword(email, newPass)
    suspend fun sendOtp(email: String, purpose: String) = UserRepositoryInstance.sendOtp(email, purpose)
    suspend fun verifyOtp(email: String, code: String, purpose: String) = UserRepositoryInstance.verifyOtp(email, code, purpose)
    fun deleteAccount() = UserRepositoryInstance.deleteAccount()
}
