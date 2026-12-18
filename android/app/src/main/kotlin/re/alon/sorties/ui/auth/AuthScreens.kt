package re.alon.sorties.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import re.alon.sorties.BuildConfig
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ReunionCommune

private enum class AuthScreenTab { LOGIN, REGISTER, RESET_PASSWORD }

@Composable
fun FirebaseUnconfiguredScreen() {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Configuration Firebase requise",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Ajoutez le fichier google-services.json du projet Firebase dans app/ pour activer l'authentification et Cloud Firestore.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AuthGatewayScreen(
    uiState: AuthUiState,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onGoogleToken: (String) -> Unit,
    onResetPassword: (String) -> Unit,
    onClearMessages: () -> Unit
) {
    var activeTab by remember { mutableStateOf(AuthScreenTab.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Alon",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Sorties, rencontres et souvenirs à La Réunion",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == AuthScreenTab.LOGIN,
                    onClick = {
                        activeTab = AuthScreenTab.LOGIN
                        localError = null
                        onClearMessages()
                    },
                    label = { Text("Connexion") }
                )
                FilterChip(
                    selected = activeTab == AuthScreenTab.REGISTER,
                    onClick = {
                        activeTab = AuthScreenTab.REGISTER
                        localError = null
                        onClearMessages()
                    },
                    label = { Text("Inscription") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Adresse email") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (activeTab != AuthScreenTab.RESET_PASSWORD) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Mot de passe") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (activeTab == AuthScreenTab.REGISTER) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirmer le mot de passe") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val errorText = localError ?: uiState.errorMessage
            if (errorText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorText,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (uiState.infoMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = uiState.infoMessage,
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    localError = null
                    when (activeTab) {
                        AuthScreenTab.LOGIN -> onSignIn(email, password)
                        AuthScreenTab.REGISTER -> onSignUp(email, password, confirmPassword)
                        AuthScreenTab.RESET_PASSWORD -> onResetPassword(email)
                    }
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                } else {
                    Text(
                        when (activeTab) {
                            AuthScreenTab.LOGIN -> "Se connecter"
                            AuthScreenTab.REGISTER -> "Créer un compte"
                            AuthScreenTab.RESET_PASSWORD -> "Envoyer le lien"
                        }
                    )
                }
            }

            if (activeTab == AuthScreenTab.LOGIN) {
                TextButton(
                    onClick = { activeTab = AuthScreenTab.RESET_PASSWORD },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Mot de passe oublié ?")
                }
            } else if (activeTab == AuthScreenTab.RESET_PASSWORD) {
                TextButton(
                    onClick = { activeTab = AuthScreenTab.LOGIN },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Retour à la connexion")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = {
                    if (!FirebaseProvider.hasNativeGoogleServices) {
                        localError = "La connexion Google nécessite google-services.json et l'empreinte SHA-1 dans Firebase. Connectez-vous par email ci-dessus pour le moment."
                        return@OutlinedButton
                    }
                    val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
                    if (webClientId.isBlank()) {
                        localError = "Renseignez ALON_GOOGLE_WEB_CLIENT_ID pour activer la connexion Google."
                        return@OutlinedButton
                    }
                    scope.launch {
                        runCatching {
                            val credentialManager = CredentialManager.create(context)
                            val googleIdOption = GetGoogleIdOption.Builder()
                                .setFilterByAuthorizedAccounts(false)
                                .setServerClientId(webClientId)
                                .build()
                            val request = GetCredentialRequest.Builder()
                                .addCredentialOption(googleIdOption)
                                .build()
                            val result = credentialManager.getCredential(context, request)
                            val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                            onGoogleToken(googleCred.idToken)
                        }.onFailure { err ->
                            localError = err.localizedMessage ?: "Connexion Google annulée."
                        }
                    }
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continuer avec Google")
            }
        }
    }
}

@Composable
fun EmailVerificationScreen(
    email: String,
    uiState: AuthUiState,
    onRefreshStatus: () -> Unit,
    onResendEmail: () -> Unit,
    onSignOut: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.MarkEmailRead,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Vérifiez votre adresse email",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Un lien de confirmation a été envoyé à $email. Validez-le pour sécuriser votre compte et accéder aux sorties.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            uiState.errorMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            uiState.infoMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = it, color = MaterialTheme.colorScheme.secondary)
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRefreshStatus,
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("J'ai validé mon email")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onResendEmail,
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Renvoyer l'email")
            }
            TextButton(onClick = onSignOut) {
                Text("Changer de compte")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileOnboardingScreen(
    uiState: AuthUiState,
    onSubmitProfile: (
        displayName: String,
        username: String,
        commune: String,
        birthYear: Int,
        bio: String,
        interests: List<String>
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var selectedCommune by remember { mutableStateOf(ReunionCommune.SAINT_DENIS) }
    var communeMenuExpanded by remember { mutableStateOf(false) }
    var birthYearInput by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    val selectedInterests = remember { mutableStateListOf<String>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                text = "Finaliser votre profil",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Votre adresse email et votre position exacte ne sont jamais affichées publiquement.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Nom d'affichage") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().filter { ch -> ch in 'a'..'z' || ch in '0'..'9' || ch == '_' || ch == '.' } },
                label = { Text("Pseudonyme unique (ex : ti_dalon974)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            ExposedDropdownMenuBox(
                expanded = communeMenuExpanded,
                onExpandedChange = { communeMenuExpanded = !communeMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCommune.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Commune (La Réunion)") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = communeMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = communeMenuExpanded,
                    onDismissRequest = { communeMenuExpanded = false }
                ) {
                    ReunionCommune.entries.forEach { commune ->
                        DropdownMenuItem(
                            text = { Text("${commune.displayName} (${commune.sector})") },
                            onClick = {
                                selectedCommune = commune
                                communeMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = birthYearInput,
                onValueChange = { birthYearInput = it.filter { ch -> ch.isDigit() }.take(4) },
                label = { Text("Année de naissance (politique d'âge)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(300) },
                label = { Text("Biographie (optionnel)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Centres d'intérêt",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActivityCategory.entries.forEach { category ->
                    val chosen = selectedInterests.contains(category.labelFr)
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            if (chosen) {
                                selectedInterests.remove(category.labelFr)
                            } else if (selectedInterests.size < 15) {
                                selectedInterests.add(category.labelFr)
                            }
                        },
                        label = { Text(category.labelFr) }
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
            ) {
                Text(
                    text = "Protection des mineurs : les utilisateurs de moins de 18 ans bénéficient d'une visibilité restreinte par défaut. L'accès est réservé aux 13 ans et plus.",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }

            val err = validationError ?: uiState.errorMessage
            if (err != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = err, color = MaterialTheme.colorScheme.error)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val year = birthYearInput.toIntOrNull()
                    if (year == null || year !in 1900..2025) {
                        validationError = "Veuillez saisir une année de naissance valide."
                        return@Button
                    }
                    validationError = null
                    onSubmitProfile(
                        displayName,
                        username,
                        selectedCommune.displayName,
                        year,
                        bio,
                        selectedInterests.toList()
                    )
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Enregistrer mon profil")
            }

            TextButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Se déconnecter")
            }
        }
    }
}
