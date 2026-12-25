package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.LocalAppStrings
import com.example.ui.theme.CrimsonBright
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PureWhite

enum class AuthMode { WELCOME, LOGIN, REGISTER }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthFlowScreen(
    isArabic: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onLogin: (email: String, password: String, onError: () -> Unit) -> Unit,
    onRegister: (
        owner: String,
        email: String,
        password: String,
        bizName: String,
        bizType: String,
        currency: String,
        onError: (String) -> Unit
    ) -> Unit,
    onExploreDemo: () -> Unit
) {
    val s = LocalAppStrings.current
    var mode by remember { mutableStateOf(AuthMode.WELCOME) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(NavyDeep, NavyPrimary, Color(0xFF10203A))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        when (mode) {
            AuthMode.WELCOME -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(CrimsonBright)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PILOTLIGHT",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = PureWhite
                            )
                        }
                        Surface(
                            onClick = { onToggleLanguage(!isArabic) },
                            shape = RoundedCornerShape(50),
                            color = PureWhite.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("auth_language_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Language, null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "EN" else "عربي",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_welcome_hero) else null
                    AsyncImage(
                        model = R.drawable.img_welcome_hero,
                        contentDescription = "PILOTLIGHT hero banner",
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(22.dp))
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = s.welcomeTitle,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = PureWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = s.tagline,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFCA5A5),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = s.welcomeSubtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PureWhite.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(34.dp))

                    Button(
                        onClick = { mode = AuthMode.REGISTER },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("welcome_get_started_button")
                    ) {
                        Icon(Icons.Outlined.RocketLaunch, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.getStarted, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onExploreDemo,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("welcome_demo_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.exploreDemo, style = MaterialTheme.typography.titleSmall)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TextButton(
                        onClick = { mode = AuthMode.LOGIN },
                        modifier = Modifier.testTag("welcome_login_link")
                    ) {
                        Text(s.alreadyHaveAccount, color = PureWhite.copy(alpha = 0.85f))
                    }
                }
            }

            AuthMode.LOGIN -> {
                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var error by remember { mutableStateOf<String?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = s.loginTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(s.tagline, style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(22.dp))

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; error = null },
                                label = { Text(s.email) },
                                leadingIcon = { Icon(Icons.Outlined.Email, null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("login_email_input")
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; error = null },
                                label = { Text(s.password) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("login_password_input")
                            )
                            error?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    if (email.isBlank() || password.isBlank()) {
                                        error = s.fillRequiredFields
                                    } else {
                                        onLogin(email, password) { error = s.invalidCredentials }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_submit_button")
                            ) {
                                Text(s.signIn)
                            }
                            TextButton(onClick = { mode = AuthMode.REGISTER }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(s.needAccount)
                            }
                            TextButton(onClick = { mode = AuthMode.WELCOME }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text(s.back)
                            }
                        }
                    }
                }
            }

            AuthMode.REGISTER -> {
                var ownerName by remember { mutableStateOf("") }
                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var bizName by remember { mutableStateOf("") }
                var bizType by remember { mutableStateOf(if (isArabic) "تجارة تجزئة" else "Retail Store") }
                val currencies = listOf("SAR", "EGP", "AED", "USD", "EUR", "KWD", "QAR", "JOD", "MAD")
                var selectedCurrency by remember { mutableStateOf("SAR") }
                var currExpanded by remember { mutableStateOf(false) }
                var error by remember { mutableStateOf<String?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Text(s.setupBusinessTitle, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(s.setupBusinessSubtitle, style = MaterialTheme.typography.bodyMedium, color = PureWhite.copy(alpha = 0.72f))
                    Spacer(modifier = Modifier.height(18.dp))

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = bizName,
                                onValueChange = { bizName = it; error = null },
                                label = { Text(s.businessName) },
                                leadingIcon = { Icon(Icons.Outlined.Storefront, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("register_business_name")
                            )
                            OutlinedTextField(
                                value = bizType,
                                onValueChange = { bizType = it },
                                label = { Text(s.businessType) },
                                leadingIcon = { Icon(Icons.Outlined.Business, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ExposedDropdownMenuBox(expanded = currExpanded, onExpandedChange = { currExpanded = it }) {
                                OutlinedTextField(
                                    value = selectedCurrency,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(s.currency) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(currExpanded) },
                                    modifier = Modifier.fillMaxWidth().menuAnchor()
                                )
                                ExposedDropdownMenu(expanded = currExpanded, onDismissRequest = { currExpanded = false }) {
                                    currencies.forEach { c ->
                                        DropdownMenuItem(text = { Text(c) }, onClick = { selectedCurrency = c; currExpanded = false })
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = ownerName,
                                onValueChange = { ownerName = it },
                                label = { Text(s.ownerName) },
                                leadingIcon = { Icon(Icons.Outlined.Person, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it; error = null },
                                label = { Text(s.email) },
                                leadingIcon = { Icon(Icons.Outlined.Email, null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it; error = null },
                                label = { Text(s.password) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            error?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    if (bizName.isBlank() || email.isBlank() || password.length < 4) {
                                        error = s.fillRequiredFields
                                    } else {
                                        onRegister(ownerName.ifBlank { bizName }, email, password, bizName, bizType, selectedCurrency) {
                                            error = it
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("register_submit_button")
                            ) {
                                Text(s.createAccount)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = { mode = AuthMode.WELCOME }) { Text(s.back) }
                                TextButton(onClick = { mode = AuthMode.LOGIN }) { Text(s.signIn) }
                            }
                        }
                    }
                }
            }
        }
    }
}
