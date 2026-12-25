package com.leliukh.labelmanager.features.auth.presentation.viewmodel.signup

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leliukh.labelmanager.core.network.domain.onFailure
import com.leliukh.labelmanager.core.network.domain.onSuccess
import com.leliukh.labelmanager.features.auth.domain.interactor.AuthInteractor
import com.leliukh.labelmanager.features.auth.domain.validation.CredentialsRules
import com.leliukh.labelmanager.features.auth.presentation.models.AuthMessageVO
import com.leliukh.labelmanager.features.auth.presentation.models.EmailError
import com.leliukh.labelmanager.features.auth.presentation.models.isEmailTaken
import com.leliukh.labelmanager.features.auth.presentation.models.toSignUpMessage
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
 * Account creation form.
 *
 * The password is typed twice and checked against the rules as the user types. Both
 * passwords live only in memory and are cleared once the account exists; the email survives
 * process death through [SavedStateHandle]. Field errors appear once the user leaves a field,
 * and disappear as soon as the value becomes valid.
 *
 * @param authInteractor creates the account
 * @param savedStateHandle keeps the typed email
 */
public class SignUpViewModel(
    private val authInteractor: AuthInteractor,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private var isEmailTouched = false
    private var isRepeatTouched = false
    private var takenEmail: String? = null
    private val mutableState = MutableStateFlow(
        recompute(SignUpViewState(email = savedStateHandle[EMAIL_KEY] ?: "")),
    )
    private val events = Channel<SignUpViewEvent>(Channel.BUFFERED)

    public val viewState: StateFlow<SignUpViewState> = mutableState.asStateFlow()

    public val uiEventsFlow: Flow<SignUpViewEvent> = events.receiveAsFlow()

    /**
     * @param action what the user did
     */
    public fun handleUiAction(action: SignUpViewAction) {
        when (action) {
            is SignUpViewAction.EmailChanged -> {
                savedStateHandle[EMAIL_KEY] = action.email
                // While typing, an error may only go away; a new one waits for the field to lose focus.
                if (mutableState.value.emailError == null) isEmailTouched = false
                updateState { copy(email = action.email, message = null) }
            }

            is SignUpViewAction.PasswordChanged ->
                updateState { copy(password = action.password, message = null) }

            is SignUpViewAction.RepeatPasswordChanged -> {
                if (!mutableState.value.isPasswordMismatch) isRepeatTouched = false
                updateState { copy(repeatPassword = action.password, message = null) }
            }

            SignUpViewAction.EmailFocusLost -> {
                isEmailTouched = mutableState.value.email.isNotBlank()
                updateState { this }
            }

            SignUpViewAction.RepeatPasswordFocusLost -> {
                isRepeatTouched = mutableState.value.repeatPassword.isNotEmpty()
                updateState { this }
            }

            SignUpViewAction.Submit -> submit()

            SignUpViewAction.SignInClicked -> events.trySend(SignUpViewEvent.OpenSignIn)

            SignUpViewAction.BackClicked -> events.trySend(SignUpViewEvent.Close)
        }
    }

    private fun submit() {
        val state = mutableState.value
        if (!state.isSubmitEnabled) return
        updateState { copy(isSubmitting = true, message = null) }
        viewModelScope.launch {
            authInteractor.signUp(state.email, state.password)
                .onSuccess {
                    updateState { copy(password = "", repeatPassword = "", isSubmitting = false) }
                    events.send(SignUpViewEvent.OpenLabelReady)
                }
                .onFailure { error ->
                    if (error.isEmailTaken) {
                        takenEmail = state.email.trim()
                        isEmailTouched = true
                        updateState { copy(isSubmitting = false) }
                    } else {
                        updateState {
                            copy(isSubmitting = false, message = error.toSignUpMessage())
                        }
                    }
                }
        }
    }

    private fun updateState(transform: SignUpViewState.() -> SignUpViewState) {
        mutableState.update { recompute(it.transform()) }
    }

    private fun recompute(state: SignUpViewState): SignUpViewState {
        val checks = CredentialsRules.checkNewPassword(state.password)
        val isEmailValid = CredentialsRules.isValidEmail(state.email)
        val isEmailTaken = takenEmail != null && takenEmail == state.email.trim()
        val passwordsMatch = state.repeatPassword == state.password
        // A repeat that is still a beginning of the password may just be unfinished.
        val repeatMayMatch = state.repeatPassword.length < state.password.length &&
            state.password.startsWith(state.repeatPassword)
        return state.copy(
            emailError = when {
                isEmailTaken -> EmailError.Taken

                isEmailTouched && !isEmailValid -> EmailError.Invalid

                else -> null
            },
            isPasswordMismatch = !passwordsMatch &&
                state.repeatPassword.isNotEmpty() &&
                (isRepeatTouched || !repeatMayMatch),
            passwordRules = listOf(
                PasswordRuleVO(PasswordRule.MinLength, checks.hasMinLength),
                PasswordRuleVO(PasswordRule.Letter, checks.hasLetter),
                PasswordRuleVO(PasswordRule.Digit, checks.hasDigit),
            ),
            isSubmitEnabled = isEmailValid &&
                !isEmailTaken &&
                checks.isValid &&
                passwordsMatch &&
                !state.isSubmitting,
        )
    }
}

/**
 * @property email the typed email
 * @property password the typed password, never persisted
 * @property repeatPassword the password typed again, never persisted
 * @property emailError error under the email field
 * @property isPasswordMismatch whether the repeat field shows that the passwords differ
 * @property passwordRules the password requirements and whether each is met
 * @property message banner above the form after a failed attempt
 * @property isSubmitting whether a request is in flight
 * @property isSubmitEnabled whether the create button reacts
 */
public data class SignUpViewState(
    val email: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val emailError: EmailError? = null,
    val isPasswordMismatch: Boolean = false,
    val passwordRules: List<PasswordRuleVO> = emptyList(),
    val message: AuthMessageVO? = null,
    val isSubmitting: Boolean = false,
    val isSubmitEnabled: Boolean = false,
)

/**
 * One password requirement.
 *
 * @property rule what is required
 * @property isMet whether the current password meets it
 */
public data class PasswordRuleVO(
    val rule: PasswordRule,
    val isMet: Boolean,
)

/** A requirement for a new password, see `CredentialsRules.checkNewPassword`. */
public enum class PasswordRule {

    /** The minimum length. */
    MinLength,

    /** At least one letter. */
    Letter,

    /** At least one digit. */
    Digit,
}

/** What the user does on the sign-up screen. */
public sealed interface SignUpViewAction {

    /**
     * @property email the new text of the email field
     */
    public data class EmailChanged(val email: String) : SignUpViewAction

    /**
     * @property password the new text of the password field
     */
    public data class PasswordChanged(val password: String) : SignUpViewAction

    /**
     * @property password the new text of the repeat field
     */
    public data class RepeatPasswordChanged(val password: String) : SignUpViewAction

    public data object EmailFocusLost : SignUpViewAction

    public data object RepeatPasswordFocusLost : SignUpViewAction

    public data object Submit : SignUpViewAction

    public data object SignInClicked : SignUpViewAction

    public data object BackClicked : SignUpViewAction
}

/** One-off results of the sign-up screen. */
public sealed interface SignUpViewEvent {

    public data object OpenLabelReady : SignUpViewEvent

    public data object OpenSignIn : SignUpViewEvent

    public data object Close : SignUpViewEvent
}
