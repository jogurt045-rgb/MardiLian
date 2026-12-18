package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.LocalGuestStore
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.CardPurple
import com.example.ui.theme.DeepPlumDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OutlinePurple
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextLavender
import com.example.ui.theme.TextWhite
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

enum class LegalDocType {
    TERMS_OF_USE,
    PRIVACY_POLICY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSigningIn by remember { mutableStateOf(false) }
    var agreedToTerms by rememberSaveable { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showEmailSheet by remember { mutableStateOf(false) }
    var activeLegalDoc by remember { mutableStateOf<LegalDocType?>(null) }

    fun launchGoogleAuth() {
        errorMessage = null
        isSigningIn = true
        val cm = CredentialManager.create(context)
        onGoogleSignInClicked(
            context = context,
            credentialManager = cm,
            onAuthSuccess = {
                isSigningIn = false
                LocalGuestStore.clearEmailCreatorSession(context)
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF5D3D95), Color(0xFF4F3382), Color(0xFF3E2668))
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Header matching photo: "Mardi Lian" + "The key to fun"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 36.dp, bottom = 16.dp)
            ) {
                Text(
                    text = "Mardi Lian",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 46.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "The key to fun",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom Auth Controls matching photo layout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ErrorCoral,
                        textAlign = TextAlign.Center
                    )
                }

                // Agreement row with Switch toggle (both label and switch toggle state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "I agree with terms of use and I read privacy policy",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable {
                                val next = !agreedToTerms
                                agreedToTerms = next
                                if (next) errorMessage = null
                            }
                            .padding(end = 10.dp, top = 6.dp, bottom = 6.dp)
                            .testTag("terms_agree_label")
                    )
                    Switch(
                        checked = agreedToTerms,
                        onCheckedChange = {
                            agreedToTerms = it
                            if (it) errorMessage = null
                        },
                        thumbContent = {
                            Icon(
                                imageVector = if (agreedToTerms) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                tint = if (agreedToTerms) Color(0xFF4F3382) else Color(0xFF281845),
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFFB59AF5),
                            checkedBorderColor = Color.Transparent,
                            uncheckedThumbColor = Color(0xFFE0D4FA),
                            uncheckedTrackColor = Color(0xFF281845),
                            uncheckedBorderColor = Color(0xFFA28BD9)
                        ),
                        modifier = Modifier.testTag("terms_agree_switch")
                    )
                }

                val buttonsAlpha = if (agreedToTerms) 1f else 0.72f

                // Primary Pill 1: Continue with Google + multi-color G icon
                Button(
                    onClick = {
                        if (!agreedToTerms) {
                            errorMessage = "Please agree with Terms of Use and Privacy Policy"
                        } else {
                            launchGoogleAuth()
                        }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(34.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF14111E)
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .alpha(buttonsAlpha)
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            color = CardPurple,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFF14111E)
                            )
                            GoogleGMark(modifier = Modifier.size(30.dp))
                        }
                    }
                }

                // Primary Pill 2: Continue with Email + envelope icon
                Button(
                    onClick = {
                        if (!agreedToTerms) {
                            errorMessage = "Please agree with Terms of Use and Privacy Policy"
                        } else {
                            errorMessage = null
                            showEmailSheet = true
                        }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(34.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF14111E)
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .alpha(buttonsAlpha)
                        .testTag("email_sign_in_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Continue with Email",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFF14111E)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = Color(0xFF14111E),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Secondary Narrower Pill 3: Continue in guest mode + user icon
                Button(
                    onClick = {
                        if (!agreedToTerms) {
                            errorMessage = "Please agree with Terms of Use and Privacy Policy"
                        } else {
                            LocalGuestStore.clearEmailCreatorSession(context)
                            onContinueAsGuest()
                        }
                    },
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF14111E)
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(52.dp)
                        .alpha(buttonsAlpha)
                        .testTag("guest_mode_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Continue in guest mode",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFF14111E)
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = Color(0xFF14111E),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Bottom Links: Terms of use | Privacy policy (48dp touch targets, visible & underlined)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terms of use",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { activeLegalDoc = LegalDocType.TERMS_OF_USE }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("terms_of_use_link")
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextLavender
                    )
                    Text(
                        text = "Privacy policy",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        ),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { activeLegalDoc = LegalDocType.PRIVACY_POLICY }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("privacy_policy_link")
                    )
                }
            }
        }
    }

    if (showEmailSheet) {
        EmailWorkspaceSheet(
            onDismiss = { showEmailSheet = false },
            onContinueWithEmail = { email, displayName ->
                LocalGuestStore.saveEmailCreatorSession(context, email, displayName)
                showEmailSheet = false
                onContinueAsGuest()
            },
            onSwitchToGoogle = {
                showEmailSheet = false
                launchGoogleAuth()
            }
        )
    }

    val currentDoc = activeLegalDoc
    if (currentDoc != null) {
        LegalDocumentDialog(
            docType = currentDoc,
            onDismiss = { activeLegalDoc = null }
        )
    }
}

@Composable
fun LegalDocumentDialog(
    docType: LegalDocType,
    onDismiss: () -> Unit
) {
    val isTerms = docType == LegalDocType.TERMS_OF_USE
    val title = if (isTerms) "Terms of Use" else "Privacy Policy"
    val body = if (isTerms) {
        """
        MardiLian Terms of Use

        1. Creative Platform & Ownership
        MardiLian provides a visual 2D (.mardibat), 3D, HTML5, and MardiPaint sprite studio for designing and playing interactive games. You retain full ownership of the original games, scripts, and artwork you create.

        2. Community Guidelines & AI Moderation
        All games, titles, descriptions, posts, comments, and chat messages published to the MardiLian Community pass through automated AI Safety Moderation. Content containing 18+/adult material, profanity, hate speech, harassment, or malicious scripts is prohibited and automatically blocked.

        3. Accounts, Guest & Email Workspace
        You may use MardiLian in Guest Mode, Local Email Creator Mode, or via Google Sign-In. Cloud publishing and real-time sync require a signed-in Google account.

        4. Klari AI Assistant
        When using the Klari assistant, free OpenCode models or your own custom API key/instructions generate game code snippets for your projects. You are responsible for reviewing generated content before publishing.
        """.trimIndent()
    } else {
        """
        MardiLian Privacy Policy

        1. Local & Cloud Data Storage
        • Guest & Email Mode: Your projects, .mardibat files, sprites drawn in MardiPaint, and optional local email/nickname are stored strictly on your device in private app storage.
        • Google Sign-In: When you sign in with Google, Firebase Authentication stores your user ID and display profile so your projects, likes, and community games sync securely with Cloud Firestore.

        2. Media & Sprite Permissions
        MardiLian uses Android's zero-permission Photo Picker only when you choose to import a custom image. Created MardiPaint costumes are saved as PNG files inside the app's private files directory.

        3. AI Safety & Assistant Requests
        • Publishing to Community sends game title, description, and script snippets to AI moderation solely to verify safety compliance.
        • Klari prompts are sent to the selected OpenCode endpoint only when you actively send a message.

        4. Your Control & Deletion
        You can delete individual projects, clear your local Email/Guest session, or sign out of your Google account at any time from Profile or Settings.
        """.trimIndent()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        titleContentColor = TextWhite,
        textContentColor = TextLavender,
        modifier = Modifier.testTag("legal_document_dialog"),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextLavender
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                modifier = Modifier.testTag("legal_document_close_button")
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val pad = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(pad, pad)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue right-bottom arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        // Blue horizontal bar
        val midY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.52f, midY),
            end = Offset(size.width * 0.94f, midY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailWorkspaceSheet(
    onDismiss: () -> Unit,
    onContinueWithEmail: (String, String) -> Unit,
    onSwitchToGoogle: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val saved = remember { LocalGuestStore.getEmailCreatorSession(context) }
    var email by remember { mutableStateOf(saved?.first ?: "") }
    var displayName by remember { mutableStateOf(saved?.second ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceElevated,
        contentColor = TextWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("email_auth_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Вход по Email",
                style = MaterialTheme.typography.headlineSmall,
                color = TextWhite
            )
            Text(
                text = "Введите ваш Email и имя автора для студии MardiLian, или войдите через Google для облачной синхронизации.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextLavender
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    validationError = null
                },
                label = { Text("Email") },
                placeholder = { Text("creator@example.com") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_auth_input")
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { if (it.length <= 40) displayName = it },
                label = { Text("Никнейм автора") },
                placeholder = { Text("Mardi Creator") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentCyan,
                    unfocusedBorderColor = OutlinePurple,
                    focusedTextColor = TextWhite,
                    unfocusedTextColor = TextWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("email_name_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral
                )
            }

            Button(
                onClick = {
                    val trimmed = email.trim()
                    if (!EMAIL_REGEX.matches(trimmed)) {
                        validationError = "Введите корректный Email"
                    } else {
                        onContinueWithEmail(trimmed, displayName.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CardPurple),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("email_submit_button")
            ) {
                Text("Продолжить с Email", style = MaterialTheme.typography.titleMedium)
            }

            TextButton(
                onClick = onSwitchToGoogle,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Войти через Google для облака", color = AccentCyan)
            }
        }
    }
}

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
