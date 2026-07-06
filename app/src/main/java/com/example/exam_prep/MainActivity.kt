package com.example.exam_prep

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.exam_prep.data.Expense
import com.example.exam_prep.ui.ExpenseViewModel
import com.example.exam_prep.ui.theme.Exam_prepTheme
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createNotificationChannel(this)
        checkNotificationPermission()
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            Exam_prepTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: ExpenseViewModel by viewModels()
                    ExpenseTrackerApp(viewModel, onThemeToggle = { isDarkTheme = !isDarkTheme }, isDarkTheme = isDarkTheme)
                }
            }
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@Composable
fun ExpenseTrackerApp(viewModel: ExpenseViewModel, onThemeToggle: () -> Unit, isDarkTheme: Boolean) {
    val expenses by viewModel.allExpenses.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Upcoming") },
                    label = { Text("Upcoming") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab != 2) {
                FloatingActionButton(onClick = { showDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Expense")
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> HomeScreen(expenses, viewModel)
                1 -> UpcomingScreen(expenses)
                2 -> SettingsScreen(onThemeToggle, isDarkTheme)
            }
        }

        if (showDialog) {
            AddExpenseDialog(
                onDismiss = { showDialog = false },
                onConfirm = { name, desc, amount, category, recVal, recUnit, date, color, remEnabled, remDays ->
                    viewModel.addExpense(name, desc, amount, category, recVal, recUnit, date, color, remEnabled, remDays)
                    showDialog = false
                }
            )
        }
    }
}

@Composable
fun HomeScreen(expenses: List<Expense>, viewModel: ExpenseViewModel) {
    Column {
        SummaryHeader(expenses)
        if (expenses.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No expenses tracked yet.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(expenses) { expense ->
                    ExpenseItem(expense, onDelete = { viewModel.deleteExpense(expense) })
                }
            }
        }
    }
}

@Composable
fun SummaryHeader(expenses: List<Expense>) {
    var monthlyTotal = 0.0
    var weeklyTotal = 0.0
    var yearlyTotal = 0.0

    expenses.forEach { expense ->
        val amount = expense.amount
        when (expense.recurrenceUnit) {
            "Month" -> {
                monthlyTotal += amount / expense.recurrenceValue
                weeklyTotal += (amount / expense.recurrenceValue) / 4.33
                yearlyTotal += (amount / expense.recurrenceValue) * 12
            }
            "Week" -> {
                weeklyTotal += amount / expense.recurrenceValue
                monthlyTotal += (amount / expense.recurrenceValue) * 4.33
                yearlyTotal += (amount / expense.recurrenceValue) * 52
            }
            "Year" -> {
                yearlyTotal += amount / expense.recurrenceValue
                monthlyTotal += (amount / expense.recurrenceValue) / 12
                weeklyTotal += (amount / expense.recurrenceValue) / 52
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Monthly", style = MaterialTheme.typography.titleMedium)
        Text("$${String.format("%.2f", monthlyTotal)}", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SummaryItem("Weekly", "$${String.format("%.2f", weeklyTotal)}")
            SummaryItem("Yearly", "$${String.format("%.2f", yearlyTotal)}")
        }
    }
}

@Composable
fun SummaryItem(label: String, amount: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun UpcomingScreen(expenses: List<Expense>) {
    val groupedExpenses = expenses.groupBy {
        val cal = Calendar.getInstance()
        cal.timeInMillis = it.nextDueDate
        val month = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault())
        val year = cal.get(Calendar.YEAR)
        "$month $year"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        groupedExpenses.forEach { (monthYear, monthExpenses) ->
            item {
                val total = monthExpenses.sumOf { it.amount }
                Column {
                    Text(monthYear, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("$${String.format("%.2f", total)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            items(monthExpenses) { expense ->
                UpcomingItem(expense)
            }
        }
    }
}

@Composable
fun UpcomingItem(expense: Expense) {
    val daysLeft = ((expense.nextDueDate - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L)).coerceAtLeast(0)
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(expense.color))
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "in $daysLeft days",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            Text(
                text = "$${String.format("%.2f", expense.amount)}",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = expense.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = sdf.format(Date(expense.nextDueDate)),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(onThemeToggle: () -> Unit, isDarkTheme: Boolean) {
    LazyColumn(modifier = Modifier.padding(16.dp)) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
        }

        item { SectionHeader("General") }
        item { SettingToggle("Dark Mode", isDarkTheme, { onThemeToggle() }, Icons.Default.Build) }
        item { SettingItem("Default Tab", "Home", Icons.Default.List) }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { SectionHeader("Currency") }
        item { SettingItem("Default Currency", "US Dollar ($)", Icons.Default.Info) }
        item { SettingToggle("Show converted currency", true, {}, Icons.Default.Refresh) }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { SectionHeader("Security") }
        item { SettingToggle("Biometric Lock", false, {}, Icons.Default.Lock) }

        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { SectionHeader("Notifications") }
        item { SettingToggle("Upcoming payment reminder", true, {}, Icons.Default.Notifications) }
        item { SettingItem("Notification time", "09:00", Icons.Default.Notifications) }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SettingItem(title: String, subtitle: String, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
fun SettingToggle(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, icon: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun ExpenseItem(expense: Expense, onDelete: () -> Unit) {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(expense.color)))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = expense.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(text = "${expense.category} • Every ${expense.recurrenceValue} ${expense.recurrenceUnit}(s)", style = MaterialTheme.typography.bodySmall)
                Text(text = "Next: ${sdf.format(Date(expense.nextDueDate))}", style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$${String.format("%.2f", expense.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseDialog(onDismiss: () -> Unit, onConfirm: (String, String, Double, String, Int, String, Long, Int, Boolean, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Subscription") }
    var recurrenceValue by remember { mutableStateOf("1") }
    var recurrenceUnit by remember { mutableStateOf("Month") }
    var date by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedColor by remember { mutableIntStateOf(0xFF4CAF50.toInt()) }
    var reminderEnabled by remember { mutableStateOf(true) }
    var reminderDaysBefore by remember { mutableStateOf("0") }
    
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = date)
    var showDatePicker by remember { mutableStateOf(false) }

    val categories = listOf("Subscription", "Rent", "Insurance", "Utility", "Other")
    val units = listOf("Week", "Month", "Year")
    val colors = listOf(0xFF4CAF50, 0xFF2196F3, 0xFFF44336, 0xFFFF9800, 0xFF9C27B0, 0xFF795548)

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    date = datePickerState.selectedDateMillis ?: date
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Expense") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (Optional)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount") }, modifier = Modifier.fillMaxWidth())
                    
                    Text("Category", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, fontSize = 10.sp) }
                            )
                        }
                    }

                    Text("Recurrence", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(value = recurrenceValue, onValueChange = { recurrenceValue = it }, modifier = Modifier.width(80.dp), label = { Text("Qty") })
                        Spacer(modifier = Modifier.width(8.dp))
                        units.forEach { unit ->
                            FilterChip(
                                selected = recurrenceUnit == unit,
                                onClick = { recurrenceUnit = unit },
                                label = { Text(unit) },
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }
                    }

                    Text("Color", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        colors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(color.toInt()))
                                    .clickable { selectedColor = color.toInt() }
                                    .then(if (selectedColor == color.toInt()) Modifier.background(Color.White.copy(alpha = 0.5f), CircleShape) else Modifier)
                            )
                        }
                    }

                    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    TextButton(onClick = { showDatePicker = true }, modifier = Modifier.padding(top = 8.dp)) {
                        Text("First Payment Date: ${sdf.format(Date(date))}")
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                        Text("Enable Reminder")
                        if (reminderEnabled) {
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(value = reminderDaysBefore, onValueChange = { reminderDaysBefore = it }, label = { Text("Days before") }, modifier = Modifier.width(100.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toDoubleOrNull() ?: 0.0
                val recVal = recurrenceValue.toIntOrNull() ?: 1
                val remDays = reminderDaysBefore.toIntOrNull() ?: 0
                onConfirm(name, description, amt, category, recVal, recurrenceUnit, date, selectedColor, reminderEnabled, remDays)
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
