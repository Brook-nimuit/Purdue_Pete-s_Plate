package com.brooknimuit.purduepetesplate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.brooknimuit.purduepetesplate.data.AppRepository
import com.brooknimuit.purduepetesplate.data.LocalProfileEntity
import com.brooknimuit.purduepetesplate.data.MenuItemEntity
import com.brooknimuit.purduepetesplate.domain.AuthPolicy
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun PurduePlateApp(repository: AppRepository) {
    val rememberDevice by repository.preferences.rememberDevice.collectAsState(false)
    val sessionActive by repository.preferences.sessionActive.collectAsState(false)
    var showCreateProfile by mutableStateOf(false)
    var profile by remember { mutableStateOf<LocalProfileEntity?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        profile = repository.profile()
    }

    if (AuthPolicy.requiresLogin(rememberDevice, sessionActive)) {
        LoginScreen(
            profileExists = profile != null,
            rememberDevice = rememberDevice,
            onRememberChange = { scope.launch { repository.preferences.setRememberDevice(it) } },
            onCreateProfile = { showCreateProfile = true },
            onLogin = { lastName, dob ->
                if (repository.authenticate(lastName, dob)) {
                    repository.preferences.setSessionActive(true)
                    true
                } else false
            }
        )
        if (showCreateProfile) {
            CreateProfileDialog(
                onDismiss = { showCreateProfile = false },
                onCreate = { lastName, dob ->
                    val created = repository.createProfile(lastName, dob)
                    profile = created
                    showCreateProfile = false
                }
            )
        }
    } else {
        HomeScreen(
            repository = repository,
            onLogout = {
                scope.launch { repository.preferences.clearSession() }
            }
        )
    }
}

@Composable
private fun LoginScreen(
    profileExists: Boolean,
    rememberDevice: Boolean,
    onRememberChange: (Boolean) -> Unit,
    onCreateProfile: () -> Unit,
    onLogin: suspend (String, String) -> Boolean
) {
    var lastName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("PURDUE PETE'S PLATE", style = MaterialTheme.typography.labelLarge,
            color = PurdueGoldStrong, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text("Device login", style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("MVP testing only. This is not production identity authentication.",
            color = Color.DarkGray)
        Spacer(Modifier.height(24.dp))
        if (!profileExists) {
            Text(
                "Create a local test profile before logging in.",
                color = Color.DarkGray
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(lastName, { lastName = it }, label = { Text("Last name") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(dob, { dob = it }, label = { Text("DOB (YYYY-MM-DD)") },
            modifier = Modifier.fillMaxWidth(), singleLine = true)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(rememberDevice, onRememberChange)
            Text("Remember my device")
        }
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                scope.launch {
                    error = if (onLogin(lastName, dob)) "" else "No matching local profile."
                }
            },
            enabled = profileExists &&
                lastName.trim().isNotEmpty() &&
                Regex("\\d{4}-\\d{2}-\\d{2}").matches(dob.trim()),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Log in") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onCreateProfile, modifier = Modifier.fillMaxWidth()) {
            Text(if (profileExists) "Replace local test profile" else "Create local test profile")
        }
    }
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onCreate: suspend (String, String) -> Unit
) {
    var lastName by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create local test profile") },
        text = {
            Column {
                OutlinedTextField(lastName, { lastName = it }, label = { Text("Last name") })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(dob, { dob = it }, label = { Text("DOB (YYYY-MM-DD)") })
                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
                Text("Stored only on this device. Replace with real auth before release.",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                enabled = lastName.isNotBlank() && Regex("\\d{4}-\\d{2}-\\d{2}").matches(dob),
                onClick = {
                    scope.launch {
                        try {
                            onCreate(lastName.trim(), dob.trim())
                        } catch (exception: Exception) {
                            error = "Could not save profile: ${exception.message}"
                        }
                    }
                }
            ) { Text("Create") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(repository: AppRepository, onLogout: () -> Unit) {
    var state by remember { mutableStateOf(com.brooknimuit.purduepetesplate.data.HomeState()) }
    val logs by repository.logsToday.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val today = LocalDate.now(AppRepository.PURDUE_ZONE).toString()

    LaunchedEffect(today) {
        state = state.copy(loading = true)
        state = repository.refreshMenu(today).copy(logs = logs)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Purdue Pete's Plate") },
                actions = { Button(onClick = onLogout) { Text("Log out") } }
            )
        }
    ) { padding ->
        if (state.loading) {
            Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("ACTIVE MEAL", style = MaterialTheme.typography.labelLarge,
                        color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
                    Text(state.period?.periodType?.replaceFirstChar { it.uppercase() } ?: "Closed",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold)
                    state.message.takeIf { it.isNotEmpty() }?.let { Text(it) }
                }
                item {
                    val profile = state.profile
                    val calories = logs.sumOf { it.calories }
                    val protein = logs.sumOf { it.protein }
                    val carbs = logs.sumOf { it.carbs }
                    val fat = logs.sumOf { it.fat }
                    MacroCard("Calories", calories, profile?.targetCalories ?: 2200.0)
                    MacroCard("Protein", protein, profile?.targetProtein ?: 140.0)
                    MacroCard("Carbs", carbs, profile?.targetCarbs ?: 250.0)
                    MacroCard("Fat", fat, profile?.targetFat ?: 70.0)
                }
                item {
                    Text("RECOMMENDED", style = MaterialTheme.typography.labelLarge,
                        color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
                    Text("Tap a menu item to log one serving.", color = Color.DarkGray)
                }
                items(state.items.take(6)) { item ->
                    MenuItemCard(item) {
                        scope.launch { repository.logItem(item) }
                    }
                }
                item {
                    Divider(Modifier.padding(vertical = 8.dp))
                    Text("TODAY'S LOG", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold)
                }
                items(logs) { log ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(log.itemName, fontWeight = FontWeight.Bold)
                                Text("${log.calories.toInt()} cal • ${log.protein.toInt()}g protein")
                            }
                            Button(onClick = { scope.launch { repository.deleteLog(log.id) } }) {
                                Text("Remove")
                            }
                        }
                    }
                }
                item {
                    Text("Shared Supabase menu read uses only the publishable key.",
                        style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
            }
        }
    }
}

@Composable
private fun MacroCard(label: String, used: Double, target: Double) {
    val remaining = (target - used).coerceAtLeast(0.0)
    val progress = (used / target).coerceIn(0.0, 1.0).toFloat()
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F5EF))) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, fontWeight = FontWeight.Bold)
                Text("${remaining.toInt()} remaining")
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MenuItemCard(item: MenuItemEntity, onLog: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Bold)
                Text("${item.calories.toInt()} cal • P ${item.protein.toInt()}g • C ${item.carbs.toInt()}g • F ${item.fat.toInt()}g")
            }
            Button(onClick = onLog) { Text("Log") }
        }
    }
}
