package com.mhealt.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.mhealt.app.data.repository.AuthRepositoryImpl
import com.mhealt.app.data.repository.UserProfileRepositoryImpl
import com.mhealt.app.domain.usecase.AuthenticateWithGoogleUseCase
import com.mhealt.app.domain.usecase.GetCurrentUserUseCase
import com.mhealt.app.domain.usecase.SignOutUseCase

/**
 * Construye AuthViewModel con sus casos de uso.
 * Android no sabe crear un ViewModel que recibe parámetros,
 * por eso esta fábrica le indica cómo armarlo.
 *
 * @since 0.6.0
 */
class AuthViewModelFactory : ViewModelProvider.Factory {

    /**
     * Crea un [AuthViewModel] con sus repositorios y casos de uso.
     *
     * @throws IllegalArgumentException si se pide otro tipo de ViewModel.
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
            val authRepository = AuthRepositoryImpl()
            val userProfileRepository = UserProfileRepositoryImpl()

            return AuthViewModel(
                authenticateWithGoogleUseCase = AuthenticateWithGoogleUseCase(
                    authRepository = authRepository,
                    userProfileRepository = userProfileRepository
                ),
                signOutUseCase = SignOutUseCase(authRepository),
                getCurrentUserUseCase = GetCurrentUserUseCase(authRepository)
            ) as T
        }

        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}

