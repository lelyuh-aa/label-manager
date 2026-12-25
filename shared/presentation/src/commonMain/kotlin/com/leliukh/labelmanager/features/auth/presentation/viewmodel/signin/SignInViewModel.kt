package com.leliukh.labelmanager.features.auth.presentation.viewmodel.signin

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.core.network.domain.onFailure
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.features.auth.domain.interactor.AuthInteractor
import com.leliukh.labelmanager.features.auth.domain.validation.CredentialsRules
import com.leliukh.labelmanager.features.auth.presentation.models.AuthMessageVO
import com.leliukh.labelmanager.features.auth.presentation.models.EmailError
import com.leliukh.labelmanager.features.auth.presentation.models.toSignInMessage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val EMAIL_KEY = "email"

/**
 * Sign-in form.
 *
 * The email survives process death through [SavedStateHandle]; the password lives only in
 * memory and is cleared after a successful sign-in. The email is validated once the user
 * leaves the field, not on every keystroke.
 *
 * @param authInteractor signs the user in
 * @param savedStateHandle keeps the typed email
 */
public class SignInViewModel(
    private val authInteractor: AuthInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        SignInViewState(email = savedStateHandle[EMAIL_KEY] ?: "").withSubmitAvailability(),
    )
    private val events = Channel<SignInViewEvent>(Channel.BUFFERED)
    private var isEmailTouched = false

    public val viewState: StateFlow<SignInViewState> = mutableState.asStateFlow()

    public val uiEventsFlow: Flow<SignInViewEvent> = events.receiveAsFlow()

    /**
     * @param action what the user did
     */
    public fun handleUiAction(action: SignInViewAction) {
        when (action) {
            is SignInViewAction.EmailChanged -> onEmailChanged(action.email)

            is SignInViewAction.PasswordChanged -> updateState {
                copy(password = action.password, message = null)
            }

            SignInViewAction.EmailFocusLost -> {
                isEmailTouched = mutableState.value.email.isNotBlank()
                updateState { copy(emailError = emailError(email)) }
            }

            SignInViewAction.Submit -> submit()

            SignInViewAction.CreateAccountClicked -> events.trySend(SignInViewEvent.OpenSignUp)

            SignInViewAction.BackClicked -> events.trySend(SignInViewEvent.Close)
        }
    }

    private fun onEmailChanged(email: String) {
        savedStateHandle[EMAIL_KEY] = email
        // While typing, an error may only go away; a new one waits for the field to lose focus.
        if (mutableState.value.emailError == null) isEmailTouched = false
        updateState {
            copy(
                email = email,
                emailError = if (isEmailTouched) emailError(email) else null,
                message = null,
            )
        }
    }

    private fun submit() {
        val state = mutableState.value
        if (!state.isSubmitEnabled) return
        if (!CredentialsRules.isValidEmail(state.email)) {
            isEmailTouched = true
            updateState { copy(emailError = EmailError.Invalid) }
            return
        }
        updateState { copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            authInteractor.signIn(state.email, state.password)
                .onSuccess {
                    updateState { copy(password = "", isSubmitting = false) }
                    events.send(SignInViewEvent.OpenHome)
                }
                .onFailure { error ->
                    updateState { copy(isSubmitting = false, message = error.toSignInMessage()) }
                }
        }
    }

    private fun updateState(transform: SignInViewState.() -> SignInViewState) {
        mutableState.update { it.transform().withSubmitAvailability() }
    }

    private fun emailError(email: String): EmailError? = when {
        email.isBlank() -> null

        CredentialsRules.isValidEmail(email) -> null

        else -> EmailError.Invalid
    }
}

/**
 * @property email the typed email
 * @property password the typed password, never persisted
 * @property emailError error under the email field
 * @property message banner above the form after a failed attempt
 * @property isSubmitting whether a request is in flight
 * @property isSubmitEnabled whether the sign-in button reacts
 */
public data class SignInViewState(
    val email: String = "",
    val password: String = "",
    val emailError: EmailError? = null,
    val message: AuthMessageVO? = null,
    val isSubmitting: Boolean = false,
    val isSubmitEnabled: Boolean = false,
)

/** What the user does on the sign-in screen. */
public sealed interface SignInViewAction {

    /**
     * @property email the new text of the email field
     */
    public data class EmailChanged(val email: String) : SignInViewAction

    /**
     * @property password the new text of the password field
     */
    public data class PasswordChanged(val password: String) : SignInViewAction

    public data object EmailFocusLost : SignInViewAction

    public data object Submit : SignInViewAction

    public data object CreateAccountClicked : SignInViewAction

    public data object BackClicked : SignInViewAction
}

/** One-off results of the sign-in screen. */
public sealed interface SignInViewEvent {

    public data object OpenHome : SignInViewEvent

    public data object OpenSignUp : SignInViewEvent

    public data object Close : SignInViewEvent
}

private fun SignInViewState.withSubmitAvailability(): SignInViewState = copy(
    isSubmitEnabled = email.isNotBlank() && password.isNotEmpty() && !isSubmitting,
)
