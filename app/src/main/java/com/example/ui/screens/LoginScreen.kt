package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*

private data class DemoAccountPreset(
    val label: String,
    val name: String,
    val role: String,
    val mobile: String,
    val email: String,
    val password: String,
    val badgeColor: Color
)

private val SeededDemoPresets = listOf(
    DemoAccountPreset("Owner", "Rajesh Menon", "owner", "9876543210", "owner@infinityhvac.in", "owner123", Obsidian900),
    DemoAccountPreset("Tech 1", "Marcus Vance", "technician", "9876543211", "tech1@infinityhvac.in", "tech123", Azure700),
    DemoAccountPreset("Tech 2", "Elena Rostova", "technician", "9876543212", "tech2@infinityhvac.in", "tech123", Azure600),
    DemoAccountPreset("Sales", "Priya Kulkarni", "sales", "9876543213", "sales1@infinityhvac.in", "sales123", SolarRed)
)

@Composable
fun LoginScreen(
    loginError: String?,
    isOnline: Boolean,
    onClearError: () -> Unit,
    onSignIn: (identifier: String, password: String, role: String, isMobileMode: Boolean) -> Unit
) {
    // EXACT MANDATORY ORDER: Owner -> Technician -> Sales
    val roles = remember {
        listOf(
            Triple("owner", "Owner", Obsidian900),
            Triple("technician", "Technician", Azure700),
            Triple("sales", "Sales", SolarRed)
        )
    }

    var selectedRole by remember { mutableStateOf("owner") }
    var isMobileMode by remember { mutableStateOf(true) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val activeAccent = when (selectedRole) {
        "owner" -> Obsidian900
        "technician" -> Azure700
        "sales" -> SolarRed
        else -> Azure700
    }

    val scrollState = rememberScrollState()
    val scrollProgress = if (scrollState.maxValue > 0) {
        scrollState.value.toFloat() / scrollState.maxValue.toFloat()
    } else 0f

    InfinityWashBackground(
        scrollProgress = scrollProgress,
        dataDepth = 0.2f,
        showDraftingGrid = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ThermalAccentBar(height = 4.dp)
            OfflineBanner(visible = !isOnline)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 840.dp
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DesktopBrandShowcase(
                            modifier = Modifier
                                .weight(1.1f)
                                .verticalScroll(rememberScrollState())
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(scrollState),
                            contentAlignment = Alignment.Center
                        ) {
                            SignInCard(
                                roles = roles,
                                selectedRole = selectedRole,
                                onSelectRole = { selectedRole = it; onClearError() },
                                isMobileMode = isMobileMode,
                                onToggleMobileMode = { isMobileMode = it; onClearError() },
                                identifier = identifier,
                                onIdentifierChange = { identifier = it; onClearError() },
                                password = password,
                                onPasswordChange = { password = it; onClearError() },
                                showPassword = showPassword,
                                onToggleShowPassword = { showPassword = !showPassword },
                                activeAccent = activeAccent,
                                loginError = loginError,
                                onSubmit = { onSignIn(identifier, password, selectedRole, isMobileMode) },
                                onSelectPreset = { preset ->
                                    selectedRole = preset.role
                                    identifier = if (isMobileMode) preset.mobile else preset.email
                                    password = preset.password
                                    onClearError()
                                }
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        MobileBrandHeroCard(
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                        SignInCard(
                            modifier = Modifier.widthIn(max = 520.dp),
                            roles = roles,
                            selectedRole = selectedRole,
                            onSelectRole = { selectedRole = it; onClearError() },
                            isMobileMode = isMobileMode,
                            onToggleMobileMode = { isMobileMode = it; onClearError() },
                            identifier = identifier,
                            onIdentifierChange = { identifier = it; onClearError() },
                            password = password,
                            onPasswordChange = { password = it; onClearError() },
                            showPassword = showPassword,
                            onToggleShowPassword = { showPassword = !showPassword },
                            activeAccent = activeAccent,
                            loginError = loginError,
                            onSubmit = { onSignIn(identifier, password, selectedRole, isMobileMode) },
                            onSelectPreset = { preset ->
                                selectedRole = preset.role
                                identifier = if (isMobileMode) preset.mobile else preset.email
                                password = preset.password
                                onClearError()
                            }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileBrandHeroCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Slate200),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(CardWashLeft, Color.White, CardWashRight)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            InfinityEmblem(size = 80.dp)
            Spacer(modifier = Modifier.height(10.dp))
            InfinityWordmark(compact = false, centered = true)
            Spacer(modifier = Modifier.height(10.dp))
            ThermalAccentBar(
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(999.dp)),
                height = 3.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Field Service, Site Survey, Installation & Handover Operations",
                style = MaterialTheme.typography.bodySmall,
                color = Slate600
            )
        }
    }
}

@Composable
private fun DesktopBrandShowcase(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        InfinityEmblem(size = 136.dp)
        Spacer(modifier = Modifier.height(18.dp))
        InfinityWordmark(compact = false, centered = true)
        Spacer(modifier = Modifier.height(16.dp))
        ThermalAccentBar(
            modifier = Modifier
                .width(220.dp)
                .clip(RoundedCornerShape(999.dp)),
            height = 4.dp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Precision HVAC engineering operations platform unifying site surveys, multi-unit installation tracking, commissioning proof, and customer-signed handovers.",
            style = MaterialTheme.typography.bodyMedium,
            color = Slate600
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillarChip("Sales & Survey", "GPS, Drawings & Deals", SolarRed, Modifier.weight(1f))
            PillarChip("Field Execution", "Logs, Machines & Vacuum", Azure700, Modifier.weight(1f))
            PillarChip("Owner Control", "Full Audit & ZIP Export", Obsidian900, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PillarChip(title: String, desc: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, color = color)
            Spacer(modifier = Modifier.height(2.dp))
            Text(desc, style = MaterialTheme.typography.bodySmall, color = Slate500)
        }
    }
}

@Composable
private fun SignInCard(
    modifier: Modifier = Modifier,
    roles: List<Triple<String, String, Color>>,
    selectedRole: String,
    onSelectRole: (String) -> Unit,
    isMobileMode: Boolean,
    onToggleMobileMode: (Boolean) -> Unit,
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    showPassword: Boolean,
    onToggleShowPassword: () -> Unit,
    activeAccent: Color,
    loginError: String?,
    onSubmit: () -> Unit,
    onSelectPreset: (DemoAccountPreset) -> Unit
) {
    CrispWhiteCard(modifier = modifier, borderColor = Slate200) {
        Text(
            text = "Portal Sign In",
            style = MaterialTheme.typography.headlineSmall,
            color = Obsidian900
        )
        Text(
            text = "Select your role category and sign in with Mobile Number or Email ID",
            style = MaterialTheme.typography.bodySmall,
            color = Slate500
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Mandatory 3-Category Role Selector: Owner -> Technician -> Sales
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Slate100)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            roles.forEach { (roleKey, label, color) ->
                val active = selectedRole == roleKey
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (active) color else Color.Transparent)
                        .clickable { onSelectRole(roleKey) }
                        .testTag("role_tab_$roleKey"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) Color.White else Slate600,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Sign-In Method Toggle: Mobile Number vs Email ID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = isMobileMode,
                onClick = { onToggleMobileMode(true) },
                label = { Text("Mobile Number") },
                leadingIcon = {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_mobile_login")
            )
            FilterChip(
                selected = !isMobileMode,
                onClick = { onToggleMobileMode(false) },
                label = { Text("Email ID") },
                leadingIcon = {
                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("toggle_email_login")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = identifier,
            onValueChange = onIdentifierChange,
            label = { Text(if (isMobileMode) "Mobile Number (+91 or 10-digit)" else "Email ID") },
            placeholder = { Text(if (isMobileMode) "9876543210" else "owner@infinityhvac.in") },
            leadingIcon = {
                Icon(
                    imageVector = if (isMobileMode) Icons.Default.Call else Icons.Default.AlternateEmail,
                    contentDescription = null,
                    tint = activeAccent
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isMobileMode) KeyboardType.Phone else KeyboardType.Email
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_identifier_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text("Password") },
            leadingIcon = {
                Icon(Icons.Default.Lock, contentDescription = null, tint = activeAccent)
            },
            trailingIcon = {
                IconButton(onClick = onToggleShowPassword) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password"
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("login_password_input")
        )

        if (!loginError.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StatusDangerBg)
                    .border(1.dp, SolarRed.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Login error",
                    tint = SolarRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = loginError,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarRedDark
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("login_submit_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
        ) {
            Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Sign In as ${selectedRole.replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = Slate200)
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = Azure700, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Demo Accounts (One-Tap Quick Fill)",
                style = MaterialTheme.typography.labelLarge,
                color = Obsidian900
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SeededDemoPresets.forEach { preset ->
                Surface(
                    onClick = { onSelectPreset(preset) },
                    shape = RoundedCornerShape(12.dp),
                    color = Slate100.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, Slate200),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("demo_account_${preset.role}_${preset.mobile}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(preset.badgeColor)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Obsidian900,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${preset.mobile}  ·  ${preset.email}",
                                style = MonoTabularStyle,
                                color = Slate600,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = "Quick fill ${preset.name}",
                            tint = preset.badgeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
