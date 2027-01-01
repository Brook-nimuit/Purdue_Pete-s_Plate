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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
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
import com.brooknimuit.purduepetesplate.domain.MacroTargetCalculator
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun PurduePlateApp(repository: AppRepository) {
    var profile by remember { mutableStateOf<LocalProfileEntity?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val rememberDevice by repository.preferences.rememberDevice.collectAsState(false)
    val sessionActive by repository.preferences.sessionActive.collectAsState(false)

    LaunchedEffect(Unit) {
        profile = repository.profile()
        loaded = true
    }

    if (!loaded) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
        }
    } else if (profile == null || AuthPolicy.requiresLogin(rememberDevice, sessionActive)) {
        AccountScreen(
            profileExists = profile != null,
            onAuthenticate = { lastName, dobIso, remember ->
                val authenticated = repository.authenticate(lastName, dobIso)
                if (authenticated) {
                    repository.preferences.setRememberDevice(remember)
                    repository.preferences.setSessionActive(true)
                }
                authenticated
            },
            onCreate = { lastName, dobIso ->
                try {
                    profile = repository.createProfile(lastName, dobIso)
                    repository.preferences.setSessionActive(true)
                    true
                } catch (_: Exception) {
                    false
                }
            }
        )
    } else if (!AuthPolicy.profileComplete(profile)) {
        OnboardingScreen(
            profile = profile!!,
            onSave = { savedProfile ->
                profile = repository.saveProfile(savedProfile.copy(onboardingComplete = true))
            }
        )
    } else {
        HomeScreen(
            repository = repository,
            initialProfile = profile!!,
            onProfileSaved = { profile = it }
        )
    }
}

@Composable
private fun AccountScreen(
    profileExists: Boolean,
    onAuthenticate: suspend (String, String, Boolean) -> Boolean,
    onCreate: suspend (String, String) -> Boolean
) {
    val scope = rememberCoroutineScope()
    var creating by remember { mutableStateOf(false) }
    var lastName by remember { mutableStateOf("") }
    var dobIso by remember { mutableStateOf("") }
    var rememberDevice by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Text("PURDUE PETE'S PLATE", style = MaterialTheme.typography.labelLarge,
                color = PurdueGoldStrong, fontWeight = FontWeight.Black)
            Text(if (creating) "Create account" else "Welcome back",
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        item {
            OutlinedTextField(lastName, { lastName = it }, label = { Text("Last name") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(dobIso, { dobIso = it }, label = { Text("DOB (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
        }
        item {
            if (!creating) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(rememberDevice, { rememberDevice = it })
                    Text("Remember this device")
                }
            }
            Button(
                onClick = {
                    scope.launch {
                        error = ""
                        if (creating) {
                            if (!onCreate(lastName.trim(), dobIso.trim())) {
                                error = "Unable to create account"
                            }
                        } else if (!onAuthenticate(lastName.trim(), dobIso.trim(), rememberDevice)) {
                            error = "User not found"
                        }
                    }
                },
                enabled = lastName.trim().isNotBlank() &&
                    Regex("\\d{4}-\\d{2}-\\d{2}").matches(dobIso.trim()),
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (creating) "Create account" else "Login") }
            Button(
                onClick = {
                    creating = !creating
                    error = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (creating) "Back to Login" else "Create Account")
            }
            error.takeIf { it.isNotBlank() }?.let {
                Text(it, color = Color.Red)
            }
        }
    }
}

@Composable
private fun OnboardingScreen(
    profile: LocalProfileEntity,
    onSave: suspend (LocalProfileEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "PURDUE PETE'S PLATE",
                style = MaterialTheme.typography.labelLarge,
                color = PurdueGoldStrong,
                fontWeight = FontWeight.Black
            )
            Text(
                "Set up your profile",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Add your details once to personalize your daily macro targets.",
                color = Color.DarkGray
            )
        }
        item {
            ProfileEditor(
                profile = profile,
                onSave = { savedProfile ->
                    scope.launch { onSave(savedProfile) }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    repository: AppRepository,
    initialProfile: LocalProfileEntity,
    onProfileSaved: (LocalProfileEntity) -> Unit
) {
    var state by remember(initialProfile) {
        mutableStateOf(com.brooknimuit.purduepetesplate.data.HomeState(profile = initialProfile))
    }
    val logs by repository.logsToday.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val today = repository.purdueNow().toLocalDate().toString()
    var lastLoggedId by remember { mutableStateOf<String?>(null) }
    var destination by remember { mutableStateOf("Home") }
    val drawerState = androidx.compose.material3.rememberDrawerState(
        androidx.compose.material3.DrawerValue.Closed
    )

    LaunchedEffect(today) {
        state = state.copy(loading = true)
        state = repository.refreshMenu(today).copy(logs = logs)
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Text("Purdue Pete's Plate", modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleLarge)
                listOf(
                    "Home",
                    "Remaining Targets",
                    "Profile",
                    "Settings",
                    "Logged Meals",
                    "My Week"
                ).forEach { label ->
                    NavigationDrawerItem(
                        label = { Text(label) },
                        selected = destination == label,
                        onClick = {
                            destination = label
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(destination)
                            if (destination == "Home") {
                                Text(
                                    "C ${logs.sumOf { it.calories }.toInt()} • P ${logs.sumOf { it.protein }.toInt()}g",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) { Text("☰") }
                    }
                )
            }
        ) { padding ->
            if (state.loading) {
                Column(Modifier.fillMaxSize().padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    CircularProgressIndicator()
                }
            } else when (destination) {
                "Profile" -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    item {
                        ProfileEditor(state.profile) { profile ->
                            scope.launch {
                                val savedProfile = repository.saveProfile(profile)
                                state = state.copy(profile = savedProfile)
                                onProfileSaved(savedProfile)
                            }
                        }
                    }
                }
                "Settings" -> Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    Text("Settings", style = MaterialTheme.typography.headlineSmall)
                    val profile = state.profile
                    if (profile != null) {
                        IdentitySettingsEditor(profile) { updated ->
                            scope.launch {
                                val savedProfile = repository.saveProfile(updated)
                                state = state.copy(profile = savedProfile)
                                onProfileSaved(savedProfile)
                            }
                        }
                    }
                }
                "Logged Meals" -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { Text("TODAY'S LOG", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold) }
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
                }
                "My Week" -> Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                    Text("My Week", style = MaterialTheme.typography.headlineSmall)
                    Text("Weekly summaries are coming soon.")
                }
                "Remaining Targets" -> LazyColumn(
                    Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { Text("REMAINING TARGETS", style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold) }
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
                }
                else -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        if (repository.purdueNow().toLocalTime().let {
                                com.brooknimuit.purduepetesplate.data.AppRepository.activePeriodType(it)
                            } == "closed") {
                            Text("Closed", style = MaterialTheme.typography.headlineSmall,
                                color = Color.Red, fontWeight = FontWeight.Bold)
                        } else {
                            Text("RECOMMENDED", style = MaterialTheme.typography.labelLarge,
                                color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
                            Text("Tap a menu item to log one serving.", color = Color.DarkGray)
                        }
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
                        Text("Shared Supabase menu read uses only the publishable key.",
                            style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                    }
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

@OptIn(ExperimentalMaterial3Api::class)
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
    var goalMenuExpanded by remember { mutableStateOf(false) }

    fun updateGoal(newGoal: String) {
        goal = newGoal
        val targets = MacroTargetCalculator.calculate(
            weightLbs = weight.toDoubleOrNull() ?: source.weightLbs,
            heightIn = height.toDoubleOrNull() ?: source.heightIn,
            age = age.toIntOrNull() ?: source.age,
            goal = newGoal,
            activityFactor = source.activityFactor
        )
        calories = targets.calories.toString()
        protein = targets.protein.toString()
        carbs = targets.carbs.toString()
        fat = targets.fat.toString()
    }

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
            ExposedDropdownMenuBox(
                expanded = goalMenuExpanded,
                onExpandedChange = { goalMenuExpanded = it }
            ) {
                OutlinedTextField(
                    value = goal.replaceFirstChar { it.uppercase() },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Goal") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = goalMenuExpanded)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = goalMenuExpanded,
                    onDismissRequest = { goalMenuExpanded = false }
                ) {
                    listOf("cut", "bulk", "maintain").forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.replaceFirstChar { it.uppercase() }) },
                            onClick = {
                                updateGoal(option)
                                goalMenuExpanded = false
                            }
                        )
                    }
                }
            }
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

@Composable
private fun IdentitySettingsEditor(
    profile: LocalProfileEntity,
    onSave: (LocalProfileEntity) -> Unit
) {
    var lastName by remember(profile) { mutableStateOf(profile.lastName) }
    var dobIso by remember(profile) { mutableStateOf(profile.dobIso) }
    val valid = lastName.trim().isNotBlank() &&
        Regex("\\d{4}-\\d{2}-\\d{2}").matches(dobIso.trim())

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("ACCOUNT SETTINGS", style = MaterialTheme.typography.labelLarge,
                color = PurdueGoldStrong, fontWeight = FontWeight.Bold)
            OutlinedTextField(lastName, { lastName = it }, label = { Text("Last name") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(dobIso, { dobIso = it }, label = { Text("DOB (YYYY-MM-DD)") },
                modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(
                onClick = {
                    onSave(AuthPolicy.applyIdentitySettings(profile, lastName, dobIso))
                },
                enabled = valid
            ) { Text("Save settings") }
        }
    }
}
