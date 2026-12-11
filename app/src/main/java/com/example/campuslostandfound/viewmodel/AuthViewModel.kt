package com.example.campuslostandfound.viewmodel

import androidx.lifecycle.ViewModel
import com.example.campuslostandfound.data.UserRepository
import com.example.campuslostandfound.model.ActivityRecord
import com.example.campuslostandfound.model.ClaimRecord
import com.example.campuslostandfound.model.User
import kotlinx.coroutines.flow.StateFlow

class AuthViewModel : ViewModel() {
    private val repository = UserRepository()

    val currentUser: StateFlow<User?> = repository.currentUser
    val activityHistory: StateFlow<List<ActivityRecord>> = repository.activityHistory
    val claimHistory: StateFlow<List<ClaimRecord>> = repository.claimHistory

    fun login(studentId: String, pass: String): Boolean {
        return repository.login(studentId, pass)
    }

    fun register(firstName: String, lastName: String, studentId: String, pass: String, email: String): Boolean {
        return repository.register(firstName, lastName, studentId, pass, email)
    }

    fun logout() {
        repository.logout()
    }

    fun updateProfile(firstName: String, lastName: String, email: String, studentId: String, avatarUrl: String) {
        repository.updateProfile(firstName, lastName, email, studentId, avatarUrl)
    }

    fun changePassword(oldPass: String, newPass: String): Boolean {
        return repository.changePassword(oldPass, newPass)
    }

    fun resetPassword(email: String, newPass: String): Boolean {
        return repository.resetPassword(email, newPass)
    }

    suspend fun sendOtp(email: String, purpose: String): Boolean {
        return repository.sendOtp(email, purpose)
    }

    suspend fun verifyOtp(email: String, code: String, purpose: String): Boolean {
        return repository.verifyOtp(email, code, purpose)
    }

    fun deleteAccount(): Boolean {
        return repository.deleteAccount()
    }
}
