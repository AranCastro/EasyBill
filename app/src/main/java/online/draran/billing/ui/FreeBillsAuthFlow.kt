package online.draran.billing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch

private enum class AuthPage { WELCOME, LOGIN, SIGN_UP, FORGOT }

@Composable
fun FreeBillsAuthFlow(onAuthenticated: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(AuthPage.WELCOME) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }
    var showPassword by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by rememberSaveable { mutableStateOf(false) }
    val auth = remember { FirebaseAuth.getInstance() }
    val scope = rememberCoroutineScope()

    fun runAuth(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            try {
                action()
                if (auth.currentUser != null) onAuthenticated()
            } catch (e: Exception) {
                message = authError(e)
            } finally {
                busy = false
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(online.draran.billing.R.drawable.ic_launcher_foreground),
                    contentDescription = "FreeBills app icon",
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "FreeBills",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(20.dp))
            when (page) {
                AuthPage.WELCOME -> {
                    Box(
                        Modifier.size(116.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(32.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(online.draran.billing.R.drawable.ic_launcher_foreground),
                            contentDescription = "FreeBills app icon",
                            modifier = Modifier.size(108.dp),
                        )
                    }
                    Text("FreeBills", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Simple Billing. Smarter Business.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Create GST invoices, manage customers, track payments and keep your business records organised.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(18.dp))
                    InfoPill("Made for Indian businesses")
                    InfoPill("GST invoices • PDF • UPI")
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = { message = null; page = AuthPage.SIGN_UP }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !busy) { Text("Get Started") }
                    TextButton(onClick = { message = null; page = AuthPage.LOGIN }) { Text("Already have an account?  Log In") }
                }
                AuthPage.SIGN_UP -> {
                    AuthHeader("Create your account", "Start managing your invoices and business in one place.")
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Full name or business name") }, singleLine = true)
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true)
                    PasswordField("Create password", password, { password = it }, showPassword) { showPassword = !showPassword }
                    PasswordField("Confirm password", confirm, { confirm = it }, showPassword) { showPassword = !showPassword }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(acceptedTerms, { acceptedTerms = it })
                        Text("I agree to the Terms of Service and Privacy Policy.", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            when {
                                name.isBlank() -> message = "Enter your name or business name."
                                !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> message = "Enter a valid email address."
                                password.length < 8 || password.none(Char::isDigit) -> message = "Password must be at least 8 characters and include a number."
                                password != confirm -> message = "Passwords do not match."
                                !acceptedTerms -> message = "Please accept the Terms and Privacy Policy."
                                else -> runAuth {
                                    auth.createUserWithEmailAndPassword(email.trim(), password).awaitAuth()
                                    auth.currentUser?.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build())?.awaitAuth()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !busy,
                    ) { AuthButtonLabel(if (busy) "Creating account…" else "Create Account", busy) }
                    TextButton(onClick = { page = AuthPage.LOGIN; message = null }) { Text("Already have an account? Log In") }
                }
                AuthPage.LOGIN -> {
                    AuthHeader("Welcome Back", "Log in to access your invoices and business data.")
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email address") }, singleLine = true)
                    PasswordField("Password", password, { password = it }, showPassword) { showPassword = !showPassword }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { page = AuthPage.FORGOT; message = null }) { Text("Forgot Password?") }
                    }
                    Button(
                        onClick = {
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() || password.isBlank()) {
                                message = "Enter a valid email address and password."
                            } else runAuth { auth.signInWithEmailAndPassword(email.trim(), password).awaitAuth() }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !busy,
                    ) { AuthButtonLabel(if (busy) "Signing in…" else "Log In", busy) }
                    TextButton(onClick = { page = AuthPage.SIGN_UP; message = null }) { Text("New to FreeBills? Create Account") }
                }
                AuthPage.FORGOT -> {
                    AuthHeader("Reset your password", "Enter your registered email address to receive a secure password reset link.")
                    OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Registered email address") }, singleLine = true)
                    Button(
                        onClick = {
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) message = "Enter a valid email address."
                            else runAuth { auth.sendPasswordResetEmail(email.trim()).awaitAuth(); message = "Password reset email sent. Check your inbox and spam folder." }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp), enabled = !busy,
                    ) { AuthButtonLabel(if (busy) "Sending…" else "Send Reset Link", busy) }
                    TextButton(onClick = { page = AuthPage.LOGIN; message = null }) { Text("Back to Login") }
                }
            }
            message?.let {
                Text(it, color = if (it.startsWith("Password reset email sent")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(20.dp))
            Text("FreeBills • GST billing made simple", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AuthHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InfoPill(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
        Text(text, Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun PasswordField(label: String, value: String, onValueChange: (String) -> Unit, visible: Boolean, onToggle: () -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = { TextButton(onClick = onToggle) { Text(if (visible) "Hide" else "Show") } },
    )
}

@Composable
private fun AuthButtonLabel(label: String, busy: Boolean) {
    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
    Text(label)
}

private suspend fun com.google.android.gms.tasks.Task<*>.awaitAuth() =
    kotlinx.coroutines.suspendCancellableCoroutine<Unit> { continuation ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) continuation.resumeWith(Result.success(Unit))
            else continuation.resumeWith(Result.failure(task.exception ?: IllegalStateException("Authentication failed")))
        }
    }

private fun authError(error: Exception): String {
    val code = (error as? com.google.firebase.FirebaseException)?.message.orEmpty()
    return when {
        code.contains("email address is already in use", true) -> "This email is already registered. Log in instead."
        code.contains("password is invalid", true) || code.contains("no user record", true) || code.contains("invalid credential", true) -> "Email or password is incorrect."
        code.contains("badly formatted", true) -> "Enter a valid email address."
        code.contains("network", true) -> "Network error. Check your internet connection and try again."
        code.contains("weak password", true) -> "Choose a stronger password."
        else -> error.localizedMessage ?: "Something went wrong. Please try again."
    }
}
