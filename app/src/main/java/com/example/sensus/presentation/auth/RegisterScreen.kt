package com.example.sensus.presentation.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensus.R
import com.example.sensus.presentation.common.ComposeUiModel
import com.example.sensus.presentation.common.SecureScreenEffect
import com.example.sensus.theme.SensusPurple
import com.example.sensus.theme.SensusRed
import com.example.sensus.theme.SensusTextMuted
import com.example.sensus.theme.SensusTextSecondary
import com.example.sensus.theme.SensusVioletInk
import com.example.sensus.theme.sensusOutlinedTextFieldColors

private const val MAX_NAME_LENGTH = 50
private const val MAX_EMAIL_LENGTH = 60
private const val MAX_PASSWORD_LENGTH = 30

@ComposeUiModel
private data class RegisterFormProps(
    val form: RegisterFormState,
    val errors: RegisterValidationErrors,
    val remoteError: String?,
    val isRegistering: Boolean,
    val isGuestLoading: Boolean
)

@ComposeUiModel
private data class RegisterFormCallbacks(
    val onFormChange: (RegisterFormState, RegisterValidationErrors) -> Unit,
    val onNavigateToTerms: () -> Unit,
    val onContinueAsGuest: () -> Unit,
    val onSubmit: () -> Unit
)

@ComposeUiModel
private data class RegisterFieldSpec(
    val value: String,
    val label: String,
    val icon: ImageVector,
    val error: String?,
    val keyboardOptions: KeyboardOptions,
    val visualTransformation: VisualTransformation = VisualTransformation.None,
    val trailingIcon: (@Composable () -> Unit)? = null,
    val hint: String? = null
)

@ComposeUiModel
private data class RegisterPasswordFieldSpec(
    val value: String,
    val label: String,
    val error: String?,
    val isVisible: Boolean,
    val imeAction: ImeAction,
    val hint: String? = null
)

@ComposeUiModel
data class RegisterCallbacks(
    val onRegisterSuccess: () -> Unit = {},
    val onNavigateToLogin: () -> Unit = {},
    val onNavigateToTerms: (RegistrationDraft) -> Unit = {},
    val onContinueAsGuest: () -> Unit = {}
)

@Composable
fun RegisterScreen(modifier: Modifier = Modifier, initialDraft: RegistrationDraft? = null, callbacks: RegisterCallbacks) {
    SecureScreenEffect()
    val viewModel: RegisterViewModel = hiltViewModel()
    val guestViewModel: LoginViewModel = hiltViewModel()
    val state by viewModel.viewState.collectAsState()
    val guestState by guestViewModel.viewState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var form by remember(initialDraft) { mutableStateOf(initialDraft.toFormState()) }
    var errors by remember { mutableStateOf(RegisterValidationErrors()) }

    LaunchedEffect(Unit) {
        viewModel.viewEffect.collect { effect ->
            when (effect) {
                is RegisterViewEffect.NavigateToHome -> callbacks.onRegisterSuccess()
                is RegisterViewEffect.ShowToast -> Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
    LaunchedEffect(guestViewModel) {
        guestViewModel.viewEffect.collect { effect ->
            if (effect == LoginViewEffect.NavigateToHomeAsGuest) callbacks.onContinueAsGuest()
        }
    }
    BackHandler { callbacks.onNavigateToLogin() }

    AuthAccessScreenLayout(modifier, header = { RegisterHeader(callbacks.onNavigateToLogin) }) {
        AuthAccessSelector(isRegister = true, onSwitch = callbacks.onNavigateToLogin)
        AuthDataFrame {
            RegisterFormFields(
                uiState = RegisterFormProps(form, errors, guestState.errorMessage ?: state.errorMessage, state.isLoading, guestState.isGuestLoading),
                callbacks = RegisterFormCallbacks(
                    onFormChange = { updated, cleared ->
                        form = updated
                        errors = cleared
                    },
                    onNavigateToTerms = { callbacks.onNavigateToTerms(form.toDraft()) },
                    onContinueAsGuest = { guestViewModel.dispatchIntent(LoginViewIntent.StartGuestSession) },
                    onSubmit = {
                        guestViewModel.dispatchIntent(LoginViewIntent.DismissError)
                        val result = validateRegistrationForm(form)
                        errors = result
                        if (!result.hasErrors) submitRegistration(viewModel, form)
                    }
                )
            )
        }
    }
}

@Composable
private fun RegisterHeader(onNavigateToLogin: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        AuthAccessBrand(showBackSpace = true)
        IconButton(onClick = onNavigateToLogin, modifier = Modifier.align(Alignment.TopStart)) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.auth_back),
                tint = SensusVioletInk
            )
        }
    }
}

@Composable
private fun RegisterFormFields(uiState: RegisterFormProps, callbacks: RegisterFormCallbacks) {
    val form = uiState.form
    val errors = uiState.errors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AuthFormTitle(stringResource(R.string.auth_register_title))
        Text(
            stringResource(R.string.auth_register_description),
            color = SensusTextSecondary,
            style = MaterialTheme.typography.bodyMedium
        )
        val visibleGeneralError = uiState.remoteError ?: errors.generalError
        if (!visibleGeneralError.isNullOrBlank()) {
            Text(text = visibleGeneralError, color = SensusRed, style = MaterialTheme.typography.labelMedium)
        }
        RegisterIdentityFields(form = form, errors = errors, onFormChange = callbacks.onFormChange)
        RegisterSecurityFields(form = form, errors = errors, onFormChange = callbacks.onFormChange)
        TermsCheckboxRow(
            checked = form.acceptTerms,
            onCheckedChange = { checked -> callbacks.onFormChange(form.copy(acceptTerms = checked), errors.copy(generalError = null)) },
            onNavigateToTerms = callbacks.onNavigateToTerms
        )
        val busy = uiState.isRegistering || uiState.isGuestLoading
        RegisterSubmitButton(enabled = !busy, onSubmit = callbacks.onSubmit)
        AuthGuestButton(uiState.isGuestLoading, !busy, callbacks.onContinueAsGuest)
    }
}

@Composable
private fun RegisterIdentityFields(
    form: RegisterFormState,
    errors: RegisterValidationErrors,
    onFormChange: (RegisterFormState, RegisterValidationErrors) -> Unit
) {
    RegisterValidatedField(
        spec = RegisterFieldSpec(form.name, "Nombre Completo", Icons.Default.Person, errors.nameError, KeyboardOptions(imeAction = ImeAction.Next)),
        onValueChange = { input ->
            if (input.length <= MAX_NAME_LENGTH && input.all { it.isLetter() || it.isWhitespace() }) {
                onFormChange(form.copy(name = input), errors.copy(nameError = null))
            }
        }
    )
    RegisterValidatedField(
        spec = RegisterFieldSpec(
            value = form.email,
            label = "Correo Electrónico",
            icon = Icons.Default.Email,
            error = errors.emailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        ),
        onValueChange = { input ->
            if (input.length <= MAX_EMAIL_LENGTH && !input.contains(" ")) {
                onFormChange(form.copy(email = input), errors.copy(emailError = null))
            }
        }
    )
}

@Composable
private fun RegisterSecurityFields(
    form: RegisterFormState,
    errors: RegisterValidationErrors,
    onFormChange: (RegisterFormState, RegisterValidationErrors) -> Unit
) {
    RegisterValidatedField(
        spec = RegisterFieldSpec(
            value = form.phone,
            label = "Teléfono Celular (10 dígitos)",
            icon = Icons.Default.Phone,
            error = errors.phoneError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next)
        ),
        onValueChange = { input ->
            val digits = input.filter(Char::isDigit)
            if (digits.length <= PHONE_DIGIT_LENGTH) {
                onFormChange(form.copy(phone = digits), errors.copy(phoneError = null))
            }
        }
    )
    RegisterPasswordField(
        spec = RegisterPasswordFieldSpec(
            value = form.password,
            label = stringResource(R.string.login_password),
            error = errors.passwordError,
            isVisible = form.isPasswordVisible,
            imeAction = ImeAction.Next,
            hint = stringResource(R.string.auth_password_requirements)
        ),
        onValueChange = { input ->
            if (input.length <= MAX_PASSWORD_LENGTH) {
                onFormChange(form.copy(password = input), errors.copy(passwordError = null, confirmPasswordError = null))
            }
        },
        onToggleVisibility = { onFormChange(form.copy(isPasswordVisible = !form.isPasswordVisible), errors) }
    )
    RegisterPasswordField(
        spec = RegisterPasswordFieldSpec(
            value = form.confirmPassword,
            label = "Confirmar contraseña",
            error = errors.confirmPasswordError,
            isVisible = form.isConfirmPasswordVisible,
            imeAction = ImeAction.Done
        ),
        onValueChange = { input ->
            if (input.length <= MAX_PASSWORD_LENGTH) {
                onFormChange(form.copy(confirmPassword = input), errors.copy(confirmPasswordError = null))
            }
        },
        onToggleVisibility = { onFormChange(form.copy(isConfirmPasswordVisible = !form.isConfirmPasswordVisible), errors) }
    )
}

@Composable
private fun RegisterPasswordField(spec: RegisterPasswordFieldSpec, onValueChange: (String) -> Unit, onToggleVisibility: () -> Unit) {
    RegisterValidatedField(
        spec = RegisterFieldSpec(
            value = spec.value,
            label = spec.label,
            icon = Icons.Default.Lock,
            error = spec.error,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = spec.imeAction),
            visualTransformation = if (spec.isVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (spec.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = if (spec.isVisible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = SensusTextMuted
                    )
                }
            },
            hint = spec.hint
        ),
        onValueChange = onValueChange
    )
}

@Composable
private fun RegisterValidatedField(spec: RegisterFieldSpec, onValueChange: (String) -> Unit) {
    Column {
        OutlinedTextField(
            value = spec.value,
            onValueChange = onValueChange,
            label = { Text(spec.label) },
            isError = spec.error != null,
            leadingIcon = { Icon(spec.icon, contentDescription = null, tint = SensusVioletInk) },
            trailingIcon = spec.trailingIcon,
            visualTransformation = spec.visualTransformation,
            singleLine = true,
            keyboardOptions = spec.keyboardOptions,
            shape = RoundedCornerShape(14.dp),
            colors = sensusOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        (spec.error ?: spec.hint)?.let { message ->
            Text(
                text = message,
                color = if (spec.error != null) SensusRed else SensusTextSecondary,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp)
            )
        }
    }
}

@Composable
private fun TermsCheckboxRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, onNavigateToTerms: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange, colors = CheckboxDefaults.colors(checkedColor = SensusVioletInk))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Acepto los ", style = MaterialTheme.typography.labelMedium, color = SensusTextSecondary)
        Text(
            text = "Términos y Privacidad",
            style = MaterialTheme.typography.labelMedium,
            color = SensusVioletInk,
            modifier = Modifier.clickable(onClick = onNavigateToTerms)
        )
    }
}

@Composable
private fun RegisterSubmitButton(enabled: Boolean, onSubmit: () -> Unit) {
    Button(
        onClick = onSubmit,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = AuthActionPadding,
        colors = ButtonDefaults.buttonColors(containerColor = SensusPurple),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = "Crear Cuenta", style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

private fun submitRegistration(viewModel: RegisterViewModel, form: RegisterFormState) {
    viewModel.dispatchIntent(RegisterViewIntent.NameChanged(form.name.trim()))
    viewModel.dispatchIntent(RegisterViewIntent.EmailChanged(form.email.trim()))
    viewModel.dispatchIntent(RegisterViewIntent.PasswordChanged(form.password))
    viewModel.dispatchIntent(RegisterViewIntent.ConfirmPasswordChanged(form.confirmPassword))
    viewModel.dispatchIntent(RegisterViewIntent.SubmitRegister)
}
