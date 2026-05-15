package br.com.brunomateus.robotbuilder

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import br.com.brunomateus.robotbuilder.coroutine.*
import br.com.brunomateus.robotbuilder.ui.theme.RobotBuilderTheme
import kotlinx.coroutines.*

enum class Status { PENDING, RUNNING, COMPLETED, CANCELLED, FAILED }

data class ConstructionTask(
    val id: String, 
    val label: String, 
    val status: Status = Status.PENDING,
    val progress: Float = 0f,
    val message: String = "Waiting..."
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RobotBuilderTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ConstructionDashboard(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun ConstructionDashboard(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var isBuilding by remember { mutableStateOf(false) }
    var jobFailedId by remember { mutableStateOf("") }
    val activeJobs = remember { mutableStateMapOf<String, Job>() }
    var selectedScenario by remember { mutableStateOf(ScenarioType.IDEAL) }
    var expanded by remember { mutableStateOf(false) }

    val initialTasks = remember {
        listOf(
            ConstructionTask("bricks", "Laying Bricks (Foundation)"),
            ConstructionTask("order_w", "Ordering Windows"),
            ConstructionTask("order_d", "Ordering Doors"),
            ConstructionTask("install_w", "Installing Windows"),
            ConstructionTask("install_d", "Installing Doors")
        )
    }

    var tasks by remember { mutableStateOf(initialTasks) }

    fun updateTask(id: String, status: Status, progress: Float = 0f, msg: String? = null) {
        tasks = tasks.map { 
            if (it.id == id) it.copy(status = status, progress = progress, message = msg ?: it.message) 
            else it 
        }
    }

    // Traduz o resultado da Coroutine para o Status da UI
    fun handleCompletion(id: String, e: Throwable?) {
        if (e == null) return // Sucesso é tratado manualmente nos cenários

        val (status, msg) = when (e) {
            is CancellationException -> {
                val cause = e.cause
                // Se o cancelamento foi provocado por erro em outra coroutine (Concorrência Estruturada)
                if (cause != null && cause !is CancellationException) {
                    Status.FAILED to "💥 Cancelled (Sibling failed)"
                } else {
                    Status.CANCELLED to "❌ Cancelled"
                }
            }
            else -> Status.FAILED to "💥 Error: ${e.message}"
        }
        updateTask(id, status, 0f, msg)
    }

    fun startConstruction() {
        isBuilding = true
        tasks = initialTasks
        activeJobs.clear()

        val update: UIUpdate = { id, status, progress, msg ->
            updateTask(id, status, progress, msg)
            Log.d("MainActivity", "$msg")
        }

        val check: ErrorCheck = { id ->
            if (jobFailedId == id) throw Exception("$id Error")
        }

        val onJobCreated: (String, Job) -> Unit = { id, job ->
            activeJobs[id] = job
            job.invokeOnCompletion { handleCompletion(id, it) }
        }

        val mainJob = scope.launch {
            try {
                supervisorScope {
                    when (selectedScenario) {
                        ScenarioType.SEQUENCE -> runAllInSequence(update, check, onJobCreated)
                        ScenarioType.PARALLEL_ORDERS -> runOrdersFirst(update, check, onJobCreated)
                        ScenarioType.IDEAL -> runIdealScenario(update, check, onJobCreated)
                    }
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Fluxo interrompido: ${e.message}")
            } finally {
                isBuilding = false
                jobFailedId = ""
            }
        }
        activeJobs["main"] = mainJob
    }

    Column(modifier = modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Robot Builder", style = MaterialTheme.typography.headlineMedium)
                Box {
                    TextButton(onClick = { expanded = true }, enabled = !isBuilding) {
                        Text(selectedScenario.title)
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ScenarioType.entries.forEach { scenario ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(scenario.title)
                                        Text(scenario.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                },
                                onClick = {
                                    selectedScenario = scenario
                                    tasks = initialTasks
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
            
            Button(onClick = { startConstruction() }, enabled = !isBuilding) {
                val hasStarted = tasks.any { it.status != Status.PENDING }
                Icon(if (hasStarted) Icons.Default.Refresh else Icons.Default.PlayArrow, null)
                Text(if (hasStarted) " Restart" else " Start")
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tasks) { task ->
                TaskRow(
                    task = task,
                    onCancel = { activeJobs[task.id]?.cancel() },
                    onFail = { jobFailedId = task.id }
                )
            }
        }
    }
}

@Composable
fun TaskRow(task: ConstructionTask, onCancel: () -> Unit, onFail: () -> Unit) {
    val color = when (task.status) {
        Status.PENDING -> Color.Gray
        Status.RUNNING -> MaterialTheme.colorScheme.primary
        Status.COMPLETED -> Color(0xFF4CAF50)
        Status.CANCELLED -> Color(0xFFFF9800)
        Status.FAILED -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when(task.status) { 
                        Status.COMPLETED -> Icons.Default.CheckCircle 
                        Status.FAILED -> Icons.Default.Warning 
                        Status.CANCELLED -> Icons.Default.Clear 
                        else -> Icons.Default.PlayArrow 
                    }, 
                    contentDescription = null, 
                    tint = color
                )
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(task.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = task.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = color.copy(alpha = 0.7f)
                    )
                }
                
                if (task.status == Status.RUNNING) {
                    Row {
                        IconButton(onClick = onCancel) { Icon(Icons.Default.Close, null, tint = Color.Gray) }
                        IconButton(onClick = onFail) { Icon(Icons.Default.Warning, null, tint = Color.Red) }
                    }
                }
            }
            
            if (task.status != Status.PENDING) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { task.progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = color,
                    trackColor = color.copy(alpha = 0.1f),
                )
            }
        }
    }
}
