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
import com.brooknimuit.purduepetesplate.data.MealLogEntity
import com.brooknimuit.purduepetesplate.domain.AuthPolicy
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun PurduePlateApp(repository: AppRepository) {
    val rememberDevice by repository.preferences.rememberDevice.collectAsState(false)
    val sessionActive by repository.preferences.sessionActive.collectAsState(false)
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
            onCreateProfile = { lastName, dob ->
                profile = repository.createProfile(lastName, dob)
            },
            onLogin = { lastName, dob ->
                if (repository.authenticate(lastName, dob)) {
                    repository.preferences.setSessionActive(true)
                    true
                } else false
            }
        )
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
    onCreateProfile: suspend (String, String) -> Unit,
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
        Button(
            onClick = {
                scope.launch {
                    try {
                        onCreateProfile(lastName.trim(), dob.trim())
                        error = ""
                    } catch (exception: Exception) {
                        error = "Could not save profile: ${exception.message}"
                    }
                }
            },
            enabled = lastName.trim().isNotEmpty() &&
                Regex("\\d{4}-\\d{2}-\\d{2}").matches(dob.trim()),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (profileExists) "Replace local test profile" else "Create local test profile")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(repository: AppRepository, onLogout: () -> Unit) {
    var state by remember { mutableStateOf(com.brooknimuit.purduepetesplate.data.HomeState()) }
    val logs by repository.logsToday.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val today = LocalDate.now(AppRepository.PURDUE_ZONE).toString()
    var lastLoggedId by remember { mutableStateOf<String?>(null) }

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
                    ProfileEditor(state.profile) { profile ->
                        scope.launch { state = state.copy(profile = repository.saveProfile(profile)) }
                    }
                }
                item {
                    Text("RECOMMENDED", style = MaterialTheme.typography.labelLarge,
                        color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
                    Text("Tap a menu item to log one serving.", color = Color.DarkGray)
                }
                items(recommendedItems(state.items, state.profile, logs)) { item ->
                    MenuItemCard(item) { servings ->
                        scope.launch {
                            repository.logItem(item, servings)
                            lastLoggedId = item.id
                        }
                    }
                }
                item {
                    Divider(Modifier.padding(vertical = 8.dp))
                    Text("TODAY'S LOG", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold)
                    lastLoggedId?.let {
                        Button(onClick = {
                            scope.launch {
                                logs.lastOrNull()?.let { log -> repository.deleteLog(log.id) }
                                lastLoggedId = null
                            }
                        }) { Text("Undo last log") }
                    }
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
private fun MenuItemCard(item: MenuItemEntity, onLog: (Double) -> Unit) {
    var servings by remember { mutableStateOf("1") }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, fontWeight = FontWeight.Bold)
                Text("${item.calories.toInt()} cal • P ${item.protein.toInt()}g • C ${item.carbs.toInt()}g • F ${item.fat.toInt()}g")
            }
            OutlinedTextField(
                servings,
                { servings = it },
                label = { Text("Servings") },
                modifier = Modifier.weight(0.55f),
                singleLine = true
            )
            Spacer(Modifier.padding(4.dp))
            Button(onClick = { onLog(servings.toDoubleOrNull() ?: 1.0) }) { Text("Log") }
        }
    }
}

private fun recommendedItems(
    items: List<MenuItemEntity>,
    profile: LocalProfileEntity?,
    logs: List<MealLogEntity>
): List<MenuItemEntity> {
    val remainingCalories = (profile?.targetCalories ?: 2200.0) -
        logs.sumOf { it.calories }
    val proteinRemaining = (profile?.targetProtein ?: 140.0) -
        logs.sumOf { it.protein }
    val goal = profile?.goal ?: "maintain"
    val proteinWeight = if (goal == "bulk") 1.4 else 1.2
    return items.sortedByDescending { item ->
        val calorieFit = 1.0 - kotlin.math.abs(item.calories - remainingCalories.coerceAtMost(700.0)) / 700.0
        calorieFit + item.protein / 10.0 * proteinWeight
    }.take(6)
}

@Composable
private fun ProfileEditor(profile: LocalProfileEntity?, onSave: (LocalProfileEntity) -> Unit) {
    val source = profile ?: LocalProfileEntity(lastName = "", dobIso = "")
    var weight by remember(source) { mutableStateOf(source.weightLbs.toString()) }
    var height by remember(source) { mutableStateOf(source.heightIn.toString()) }
    var age by remember(source) { mutableStateOf(source.age.toString()) }
    var goal by remember(source) { mutableStateOf(source.goal) }
    var meals by remember(source) { mutableStateOf(source.mealsPerDay.toString()) }
    var calories by remember(source) { mutableStateOf(source.targetCalories.toString()) }
    var protein by remember(source) { mutableStateOf(source.targetProtein.toString()) }
    var carbs by remember(source) { mutableStateOf(source.targetCarbs.toString()) }
    var fat by remember(source) { mutableStateOf(source.targetFat.toString()) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PROFILE & MACRO TARGETS", style = MaterialTheme.typography.labelLarge,
                color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(weight, { weight = it }, label = { Text("Weight lb") },
                    modifier = Modifier.weight(1f))
                OutlinedTextField(height, { height = it }, label = { Text("Height in") },
                    modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(age, { age = it }, label = { Text("Age") },
                    modifier = Modifier.weight(1f))
                OutlinedTextField(meals, { meals = it }, label = { Text("Meals/day") },
                    modifier = Modifier.weight(1f))
            }
            OutlinedTextField(goal, { goal = it }, label = { Text("Goal: cut/bulk/maintain") },
                modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(calories, { calories = it }, label = { Text("Calories") },
                    modifier = Modifier.weight(1f))
                OutlinedTextField(protein, { protein = it }, label = { Text("Protein g") },
                    modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(carbs, { carbs = it }, label = { Text("Carbs g") },
                    modifier = Modifier.weight(1f))
                OutlinedTextField(fat, { fat = it }, label = { Text("Fat g") },
                    modifier = Modifier.weight(1f))
            }
            Button(onClick = {
                onSave(source.copy(
                    weightLbs = weight.toDoubleOrNull() ?: source.weightLbs,
                    heightIn = height.toDoubleOrNull() ?: source.heightIn,
                    age = age.toIntOrNull() ?: source.age,
                    goal = goal.trim().lowercase().takeIf { it in setOf("cut", "bulk", "maintain") }
                        ?: "maintain",
                    mealsPerDay = (meals.toIntOrNull() ?: source.mealsPerDay).coerceIn(1, 10),
                    targetCalories = (calories.toDoubleOrNull() ?: source.targetCalories).coerceAtLeast(0.0),
                    targetProtein = (protein.toDoubleOrNull() ?: source.targetProtein).coerceAtLeast(0.0),
                    targetCarbs = (carbs.toDoubleOrNull() ?: source.targetCarbs).coerceAtLeast(0.0),
                    targetFat = (fat.toDoubleOrNull() ?: source.targetFat).coerceAtLeast(0.0)
                ))
            }) { Text("Save profile") }
        }
    }
}
