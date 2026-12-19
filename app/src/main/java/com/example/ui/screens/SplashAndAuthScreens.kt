package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.i18n.ZenithStrings
import com.example.ui.theme.ZenithPrimaryBright
import com.example.ui.theme.ZenithPrimaryDeep

@Composable
fun SplashScreen(s: ZenithStrings) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(ZenithPrimaryDeep, Color(0xFF062E28), Color(0xFF0B141A)))),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Image(
        painter = painterResource(R.drawable.zenith_icon_source),
        contentDescription = s.appName,
        modifier = Modifier.size(104.dp).clip(RoundedCornerShape(28.dp)),
      )
      Text(s.appName, style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
      Text(s.tagline, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
      Spacer(Modifier.height(12.dp))
      CircularProgressIndicator(color = ZenithPrimaryBright, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    }
  }
}

@Composable
fun AuthScreen(
  s: ZenithStrings,
  isArabic: Boolean,
  defaultServerUrl: String,
  isLoading: Boolean,
  errorMessage: String?,
  onToggleLanguage: () -> Unit,
  onLogin: (serverUrl: String, email: String, password: String) -> Unit,
  onRegister: (serverUrl: String, email: String, password: String, displayName: String, username: String) -> Unit,
  onContinueLocal: () -> Unit,
  onClearError: () -> Unit,
) {
  var isRegisterMode by remember { mutableStateOf(false) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var displayName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var serverUrl by remember(defaultServerUrl) { mutableStateOf(defaultServerUrl) }
  var showServerConfig by remember { mutableStateOf(false) }
  var showPassword by remember { mutableStateOf(false) }
  var showForgotDialog by remember { mutableStateOf(false) }

  Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(
          onClick = onToggleLanguage,
          modifier = Modifier.testTag("auth_lang_toggle"),
        ) {
          Icon(Icons.Filled.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isArabic) "English" else "العربية")
        }
      }

      Spacer(Modifier.height(10.dp))
      Image(
        painter = painterResource(R.drawable.zenith_icon_source),
        contentDescription = s.appName,
        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp)),
      )
      Spacer(Modifier.height(14.dp))
      Text(s.appName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
      Text(
        s.tagline,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(24.dp))

      // Segmented mode toggle
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = !isRegisterMode,
          onClick = { isRegisterMode = false; onClearError() },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
          label = { Text(s.signIn) },
        )
        SegmentedButton(
          selected = isRegisterMode,
          onClick = { isRegisterMode = true; onClearError() },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
          label = { Text(s.register) },
        )
      }

      Spacer(Modifier.height(18.dp))

      AnimatedVisibility(visible = isRegisterMode) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text(s.fullName) },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(s.username) },
            leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(2.dp))
        }
      }

      OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        label = { Text(s.email) },
        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
      )
      Spacer(Modifier.height(12.dp))

      OutlinedTextField(
        value = password,
        onValueChange = { password = it },
        label = { Text(s.password) },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { showPassword = !showPassword }) {
            Icon(if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = "Toggle password")
          }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
      )

      if (!isRegisterMode) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
          TextButton(onClick = { showForgotDialog = true }) { Text(s.forgotPassword) }
        }
      }

      // Server URL expandable config
      TextButton(onClick = { showServerConfig = !showServerConfig }) {
        Icon(Icons.Filled.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(s.serverConnection)
      }
      AnimatedVisibility(visible = showServerConfig) {
        OutlinedTextField(
          value = serverUrl,
          onValueChange = { serverUrl = it },
          label = { Text("API URL (Termux / Cloud)") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        )
      }

      if (!errorMessage.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Text(
            errorMessage,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Spacer(Modifier.height(10.dp))
      Button(
        onClick = {
          if (isRegisterMode) onRegister(serverUrl, email, password, displayName, username)
          else onLogin(serverUrl, email, password)
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_submit_button"),
      ) {
        if (isLoading) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        else Text(if (isRegisterMode) s.register else s.signIn, style = MaterialTheme.typography.labelLarge)
      }

      Spacer(Modifier.height(12.dp))
      OutlinedButton(
        onClick = onContinueLocal,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_local_mode_button"),
      ) {
        Icon(Icons.Filled.OfflineBolt, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(s.continueOffline)
      }
      Spacer(Modifier.height(18.dp))
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = CircleShape,
      ) {
        Text(
          if (isArabic) "Android Native • Kotlin • Supabase Auth • Room" else "Android Native • Kotlin • Supabase Auth • Room",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }
  }

  if (showForgotDialog) {
    AlertDialog(
      onDismissRequest = { showForgotDialog = false },
      title = { Text(s.forgotPassword) },
      text = {
        Text(
          if (isArabic) "عند ربط مشروع Supabase، يُرسل رابط استعادة كلمة المرور تلقائيًا إلى بريدك الإلكتروني المسجّل عبر Supabase Auth."
          else "When connected to Supabase, password recovery emails are dispatched automatically via Supabase Auth."
        )
      },
      confirmButton = {
        TextButton(onClick = { showForgotDialog = false }) { Text(if (isArabic) "حسنًا" else "OK") }
      },
    )
  }
}
