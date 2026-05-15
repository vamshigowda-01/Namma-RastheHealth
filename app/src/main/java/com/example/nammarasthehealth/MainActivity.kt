package com.example.nammarasthehealth

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.nammarasthehealth.data.DamageReportEntity
import com.example.nammarasthehealth.data.RoadEntity
import com.example.nammarasthehealth.data.RoadHealthDatabase
import com.example.nammarasthehealth.data.RoadHealthRepository
import com.example.nammarasthehealth.ui.theme.NammaRastheHealthTheme
import com.google.android.gms.location.LocationServices
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Configuration.getInstance().userAgentValue = packageName
            val database = remember { RoadHealthDatabase.getInstance(applicationContext) }
            val repository = remember { RoadHealthRepository(database.roadHealthDao()) }
            val viewModel: RoadHealthViewModel = viewModel(
                factory = RoadHealthViewModelFactory(repository)
            )

            NammaRastheHealthTheme(dynamicColor = false) {
                NammaRasteHealthApp(viewModel)
            }
        }
    }
}

@Composable
fun NammaRasteHealthApp(viewModel: RoadHealthViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "roads") {
        composable("roads") {
            val state by viewModel.dashboardState.collectAsState()
            RoadDirectoryScreen(
                state = state,
                onRoadClick = { navController.navigate("roads/${it.road.roadId}") },
                onSuccessMapClick = { navController.navigate("success") },
                onDamagedRoadsClick = { navController.navigate("damaged") }
            )
        }
        composable(
            route = "roads/{roadId}",
            arguments = listOf(navArgument("roadId") { type = NavType.LongType })
        ) { backStackEntry ->
            val roadId = backStackEntry.arguments?.getLong("roadId") ?: return@composable
            val roadDetails by remember(roadId) { viewModel.roadDetails(roadId) }.collectAsState()
            RoadDetailScreen(
                roadDetails = roadDetails,
                onBack = { navController.popBackStack() },
                onReportDamage = viewModel::reportDamage
            )
        }
        composable("success") {
            val state by viewModel.dashboardState.collectAsState()
            SuccessMapScreen(
                state = state,
                onBack = { navController.popBackStack() }
            )
        }
        composable("damaged") {
            val state by viewModel.dashboardState.collectAsState()
            DamagedRoadsScreen(
                state = state,
                onBack = { navController.popBackStack() },
                onReportCitizenRoadDamage = viewModel::reportCitizenRoadDamage
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadDirectoryScreen(
    state: DashboardUiState,
    onRoadClick: (RoadWithReports) -> Unit,
    onSuccessMapClick: () -> Unit,
    onDamagedRoadsClick: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Namma-Raste Health",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                actions = {
                    IconButton(onClick = onDamagedRoadsClick) {
                        Icon(Icons.Filled.ReportProblem, contentDescription = "Damaged roads")
                    }
                    IconButton(onClick = onSuccessMapClick) {
                        Icon(Icons.Filled.Assessment, contentDescription = "Success map")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DashboardStats(state)
            }
            item {
                Text(
                    "Road Directory",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(state.roads, key = { it.road.roadId }) { road ->
                RoadCard(roadWithReports = road, onClick = { onRoadClick(road) })
            }
        }
    }
}

@Composable
fun DashboardStats(state: DashboardUiState) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard("Total roads", state.totalRoads.toString(), Modifier.weight(1f))
        StatCard("Avg health", "${state.averageHealth}", Modifier.weight(1f))
        StatCard("Damaged", state.damagedRoads.toString(), Modifier.weight(1f))
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RoadCard(roadWithReports: RoadWithReports, onClick: () -> Unit) {
    val road = roadWithReports.road
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, statusColor(roadWithReports.status).copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(roadWithReports.status)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(road.roadName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(road.taluka, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AssistChip(onClick = {}, label = { Text(roadWithReports.status.label) })
            }
            Text("Contractor: ${road.contractorName}", style = MaterialTheme.typography.bodyMedium)
            Text("Warranty: ${warrantyStatus(road)}", style = MaterialTheme.typography.bodyMedium)
            HealthBar(road.healthScore)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoadDetailScreen(
    roadDetails: RoadWithReports?,
    onBack: () -> Unit,
    onReportDamage: (Long, String, Double, Double, String, String?) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Road Details", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (roadDetails == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Loading road details")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { RoadDetailHeader(roadDetails, onReportDamage) }
            item { RoadMap(roads = listOf(roadDetails), reports = roadDetails.reports, modifier = Modifier.fillMaxWidth().height(260.dp)) }
            item { MaintenanceHistory(roadDetails.road) }
            item {
                Text("Damage Reports", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(roadDetails.reports, key = { it.reportId }) { report ->
                DamageReportCard(report)
            }
        }
    }
}

@Composable
fun RoadDetailHeader(
    roadWithReports: RoadWithReports,
    onReportDamage: (Long, String, Double, Double, String, String?) -> Unit
) {
    val road = roadWithReports.road
    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(road.roadName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(road.taluka, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HealthBar(road.healthScore)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                AssistChip(onClick = {}, label = { Text("${roadWithReports.reportCount} reports") })
                AssistChip(onClick = {}, label = { Text(roadWithReports.status.label) })
                AssistChip(onClick = {}, label = { Text(warrantyStatus(road)) })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("${road.contractorName}  ${road.contractorPhone}")
            }
            DamageReportAction(road = road, onReportDamage = onReportDamage)
        }
    }
}

@Composable
fun DamageReportAction(
    road: RoadEntity,
    onReportDamage: (Long, String, Double, Double, String, String?) -> Unit
) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var showDialog by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var selectedCondition by remember { mutableStateOf("Moderate damage") }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        capturedImageUri = pendingImageUri.takeIf { captured }
        if (!captured) {
            permissionMessage = "Photo capture was cancelled."
        } else {
            permissionMessage = null
        }
    }

    fun uploadCapturedReport() {
        val imageUri = capturedImageUri
        if (imageUri != null) {
            val fineLocationGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarseLocationGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (fineLocationGranted || coarseLocationGranted) {
                try {
                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                        val latitude = location?.latitude ?: road.midpoint().latitude
                        val longitude = location?.longitude ?: road.midpoint().longitude
                        onReportDamage(
                            road.roadId,
                            imageUri.toString(),
                            latitude,
                            longitude,
                            selectedCondition,
                            description
                        )
                        description = ""
                        selectedCondition = "Moderate damage"
                        capturedImageUri = null
                        pendingImageUri = null
                        showDialog = false
                        permissionMessage = null
                    }
                } catch (_: SecurityException) {
                    permissionMessage = "Location permission was revoked before the GPS report could be saved."
                }
            } else {
                permissionMessage = "Location permission is required to save a GPS damage report."
            }
        } else {
            permissionMessage = "Capture a live photo before uploading the report."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val cameraGranted = results[Manifest.permission.CAMERA] == true || hasPermission(context, Manifest.permission.CAMERA)
        val locationGranted = hasLocationPermission(context)
        if (cameraGranted && locationGranted) {
            val uri = createDamageImageUri(context)
            pendingImageUri = uri
            cameraLauncher.launch(uri)
        } else {
            permissionMessage = "Camera and location permissions are required for damage reporting."
        }
    }

    Button(onClick = { showDialog = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.AddAPhoto, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Report Damage")
    }

    permissionMessage?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Report Damage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Capture a live road photo, choose condition, then upload. GPS and timestamp are saved automatically.")
                    capturedImageUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Captured road condition photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    if (capturedImageUri == null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.CAMERA,
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    },
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.PhotoCamera,
                                        contentDescription = "Capture live photo",
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                                Text("Capture live road photo", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    ConditionSelector(
                        selectedCondition = selectedCondition,
                        onConditionSelected = { selectedCondition = it }
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Write about damage") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (capturedImageUri == null) "Capture Photo" else "Retake")
                    }
                    Button(onClick = { uploadCapturedReport() }) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Upload")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    capturedImageUri = null
                    pendingImageUri = null
                    showDialog = false
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ConditionSelector(
    selectedCondition: String,
    onConditionSelected: (String) -> Unit
) {
    val conditions = listOf("Good condition", "Minor damage", "Moderate damage", "Severe damage")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        conditions.forEach { condition ->
            FilterChip(
                selected = selectedCondition == condition,
                onClick = { onConditionSelected(condition) },
                label = { Text(condition) }
            )
        }
    }
}

@Composable
fun RoadMap(
    roads: List<RoadWithReports>,
    reports: List<DamageReportEntity>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val center = roads.firstOrNull()?.road?.midpoint() ?: GeoPoint(13.0, 77.5)

    AndroidView(
        modifier = modifier.clip(RoundedCornerShape(8.dp)),
        factory = {
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                minZoomLevel = 4.0
                maxZoomLevel = 20.0
                controller.setZoom(11.0)
                controller.setCenter(center)
            }
        },
        update = { mapView ->
            mapView.overlays.clear()
            mapView.controller.setCenter(center)

            roads.forEach { roadWithReports ->
                mapView.overlays.add(
                    Polyline().apply {
                        setPoints(listOf(roadWithReports.road.startPoint(), roadWithReports.road.endPoint()))
                        outlinePaint.color = statusColor(roadWithReports.status).toArgb()
                        outlinePaint.strokeWidth = 12f
                        title = roadWithReports.road.roadName
                        subDescription = roadWithReports.status.label
                    }
                )
            }

            reports.forEach { report ->
                mapView.overlays.add(
                    Marker(mapView).apply {
                        position = GeoPoint(report.latitude, report.longitude)
                        title = "Damage report"
                        snippet = formatTimestamp(report.timestamp)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    }
                )
            }

            mapView.invalidate()
        }
    )
}

@Composable
fun MaintenanceHistory(road: RoadEntity) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Maintenance History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("2026 pre-monsoon shoulder inspection by ${road.contractorName}")
            Text("2025 pothole patching and drain cleaning completed")
            Text("Warranty active for ${road.warrantyYears} years from contract handover")
        }
    }
}

@Composable
fun DamageReportCard(report: DamageReportEntity) {
    Card(shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (report.imagePath.startsWith("content://")) {
                AsyncImage(
                    model = report.imagePath,
                    contentDescription = "Damage report image",
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatTimestamp(report.timestamp), fontWeight = FontWeight.SemiBold)
                Text(report.condition, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text("GPS: ${"%.5f".format(report.latitude)}, ${"%.5f".format(report.longitude)}")
                Text(report.description ?: "No description")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DamagedRoadsScreen(
    state: DashboardUiState,
    onBack: () -> Unit,
    onReportCitizenRoadDamage: (String, String, String, Int, String, Double, Double, String, String?) -> Unit
) {
    val damageReports = remember(state.roads) {
        state.roads
            .flatMap { roadWithReports ->
                roadWithReports.reports.map { report -> roadWithReports to report }
            }
            .sortedByDescending { it.second.timestamp }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Damaged Roads") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    DamagedPageCaptureAction(
                        onReportCitizenRoadDamage = onReportCitizenRoadDamage
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.ReportProblem,
                            contentDescription = null,
                            tint = Color(0xFFC23B30)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Uploaded Damage Reports", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${damageReports.size} reports saved with photo, GPS, and timestamp",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (damageReports.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No damaged road uploads yet")
                    }
                }
            } else {
                items(
                    damageReports,
                    key = { "${it.first.road.roadId}-${it.second.reportId}-${it.second.timestamp}" }
                ) { (roadWithReports, report) ->
                    DamagedRoadReportCard(roadWithReports, report)
                }
            }
        }
    }
}

@Composable
fun DamagedRoadReportCard(
    roadWithReports: RoadWithReports,
    report: DamageReportEntity
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, statusColor(roadWithReports.status).copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(roadWithReports.status)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(roadWithReports.road.roadName, fontWeight = FontWeight.SemiBold)
                    Text(
                        roadWithReports.road.taluka,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AssistChip(onClick = {}, label = { Text("Health ${roadWithReports.road.healthScore}") })
            }

            if (report.imagePath.startsWith("content://")) {
                AsyncImage(
                    model = report.imagePath,
                    contentDescription = "Uploaded damaged road photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(report.condition) })
                AssistChip(onClick = {}, label = { Text(formatTimestamp(report.timestamp)) })
            }

            Text(
                report.description ?: "No damage description provided",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "GPS ${"%.5f".format(report.latitude)}, ${"%.5f".format(report.longitude)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DamagedPageCaptureAction(
    onReportCitizenRoadDamage: (String, String, String, Int, String, Double, Double, String, String?) -> Unit
) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var showDialog by remember { mutableStateOf(false) }
    var roadName by remember { mutableStateOf("") }
    var taluka by remember { mutableStateOf("") }
    var contractorName by remember { mutableStateOf("") }
    var warrantyYears by remember { mutableStateOf("") }
    var selectedCondition by remember { mutableStateOf("Moderate damage") }
    var description by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var capturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        capturedImageUri = pendingImageUri.takeIf { captured }
        message = if (captured) null else "Photo capture was cancelled."
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val cameraGranted = results[Manifest.permission.CAMERA] == true || hasPermission(context, Manifest.permission.CAMERA)
        val locationGranted = hasLocationPermission(context)
        if (cameraGranted && locationGranted) {
            val uri = createDamageImageUri(context)
            pendingImageUri = uri
            cameraLauncher.launch(uri)
        } else {
            message = "Camera and location permissions are required."
        }
    }

    fun upload() {
        val imageUri = capturedImageUri
        val warranty = warrantyYears.toIntOrNull() ?: 0
        if (roadName.isBlank() || taluka.isBlank()) {
            message = "Enter road name and taluka before uploading."
            return
        }
        if (imageUri == null) {
            message = "Capture a road photo before uploading."
            return
        }

        val fineLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocationGranted || coarseLocationGranted) {
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                    val latitude = location?.latitude ?: 13.0
                    val longitude = location?.longitude ?: 77.5
                    onReportCitizenRoadDamage(
                        roadName.trim(),
                        taluka.trim(),
                        contractorName.trim().ifBlank { "Pending assignment" },
                        warranty,
                        imageUri.toString(),
                        latitude,
                        longitude,
                        selectedCondition,
                        description
                    )
                    capturedImageUri = null
                    pendingImageUri = null
                    roadName = ""
                    taluka = ""
                    contractorName = ""
                    warrantyYears = ""
                    description = ""
                    selectedCondition = "Moderate damage"
                    showDialog = false
                    message = null
                }
            } catch (_: SecurityException) {
                message = "Location permission was revoked before upload."
            }
        } else {
            message = "Location permission is required to upload damage report."
        }
    }

    IconButton(onClick = { showDialog = true }) {
        Icon(Icons.Filled.PhotoCamera, contentDescription = "Capture damaged road photo")
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Upload Damaged Road") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    capturedImageUri?.let { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Captured damaged road photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (capturedImageUri == null) "Capture Road Photo" else "Retake Photo")
                    }
                    RoadDetailsInput(
                        roadName = roadName,
                        onRoadNameChange = { roadName = it },
                        taluka = taluka,
                        onTalukaChange = { taluka = it },
                        contractorName = contractorName,
                        onContractorNameChange = { contractorName = it },
                        warrantyYears = warrantyYears,
                        onWarrantyYearsChange = { warrantyYears = it.filter(Char::isDigit) }
                    )
                    ConditionSelector(
                        selectedCondition = selectedCondition,
                        onConditionSelected = { selectedCondition = it }
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Enter damage details") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    message?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { upload() }) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Photo")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        capturedImageUri = null
                        pendingImageUri = null
                        showDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun RoadDetailsInput(
    roadName: String,
    onRoadNameChange: (String) -> Unit,
    taluka: String,
    onTalukaChange: (String) -> Unit,
    contractorName: String,
    onContractorNameChange: (String) -> Unit,
    warrantyYears: String,
    onWarrantyYearsChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Enter road details", fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = roadName,
            onValueChange = onRoadNameChange,
            label = { Text("Road name") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = taluka,
            onValueChange = onTalukaChange,
            label = { Text("Taluka") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = contractorName,
            onValueChange = onContractorNameChange,
            label = { Text("Contractor name optional") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = warrantyYears,
            onValueChange = onWarrantyYearsChange,
            label = { Text("Warranty years optional") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuccessMapScreen(state: DashboardUiState, onBack: () -> Unit) {
    var showMap by remember { mutableStateOf(true) }
    var selectedTaluka by remember { mutableStateOf<String?>(null) }
    val filteredRoads = remember(state.roads, selectedTaluka) {
        state.successRoads.filter { selectedTaluka == null || it.road.taluka == selectedTaluka }
    }
    val filteredWorstRoads = remember(filteredRoads) {
        filteredRoads.sortedBy { it.road.healthScore }.take(3)
    }
    val filteredReports = filteredRoads.flatMap { it.reports }
    val filteredAverageHealth = filteredRoads
        .map { it.road.healthScore }
        .average()
        .takeIf { !it.isNaN() }
        ?.toInt() ?: 0

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Success Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DashboardStats(
                    state = DashboardUiState(filteredRoads)
                )
            }
            item {
                TalukaFilterRow(
                    talukas = state.talukas,
                    selectedTaluka = selectedTaluka,
                    onTalukaSelected = { selectedTaluka = it }
                )
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Map, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Show map", modifier = Modifier.weight(1f))
                    Switch(checked = showMap, onCheckedChange = { showMap = it })
                }
            }
            if (showMap) {
                item {
                    RoadMap(roads = filteredRoads, reports = filteredReports, modifier = Modifier.fillMaxWidth().height(300.dp))
                }
            }
            item {
                Text(
                    "Road Health Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Average health $filteredAverageHealth | ${filteredRoads.size} roads",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(filteredRoads, key = { it.road.roadId }) { road ->
                val isBest = road == filteredRoads.firstOrNull()
                val isWorst = filteredWorstRoads.any { it.road.roadId == road.road.roadId }
                Card(
                    shape = RoundedCornerShape(8.dp),
                    border = if (isWorst) BorderStroke(1.dp, Color(0xFFC23B30).copy(alpha = 0.45f)) else null,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(road.status)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(road.road.roadName, fontWeight = FontWeight.SemiBold)
                            Text("${road.road.taluka} | Health ${road.road.healthScore}")
                        }
                        if (isBest) {
                            FilterChip(selected = true, onClick = {}, label = { Text("Best") })
                        } else if (isWorst) {
                            FilterChip(selected = true, onClick = {}, label = { Text("Worst") })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalukaFilterRow(
    talukas: List<String>,
    selectedTaluka: String?,
    onTalukaSelected: (String?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selectedTaluka == null,
            onClick = { onTalukaSelected(null) },
            label = { Text("All talukas") }
        )
        talukas.forEach { taluka ->
            FilterChip(
                selected = selectedTaluka == taluka,
                onClick = { onTalukaSelected(taluka) },
                label = { Text(taluka) }
            )
        }
    }
}

@Composable
fun HealthBar(score: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            Text("Health score", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
            Text("$score / 100", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { score / 100f },
            modifier = Modifier.fillMaxWidth(),
            color = when {
                score >= 76 -> Color(0xFF1B8E4B)
                score >= 40 -> Color(0xFFD4A017)
                else -> Color(0xFFC23B30)
            }
        )
    }
}

@Composable
fun StatusDot(status: RoadStatus) {
    Surface(
        modifier = Modifier.size(14.dp),
        shape = CircleShape,
        color = statusColor(status),
        content = {}
    )
}

fun statusColor(status: RoadStatus): Color = when (status) {
    RoadStatus.Good -> Color(0xFF1B8E4B)
    RoadStatus.Moderate -> Color(0xFFD4A017)
    RoadStatus.Severe -> Color(0xFFC23B30)
}

fun RoadEntity.startPoint(): GeoPoint = GeoPoint(startLatitude, startLongitude)

fun RoadEntity.endPoint(): GeoPoint = GeoPoint(endLatitude, endLongitude)

fun RoadEntity.midpoint(): GeoPoint =
    GeoPoint((startLatitude + endLatitude) / 2.0, (startLongitude + endLongitude) / 2.0)

fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(timestamp))

fun warrantyStatus(road: RoadEntity): String =
    "Active, ${road.warrantyYears} years"

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

fun hasLocationPermission(context: Context): Boolean =
    hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)

fun createDamageImageUri(context: Context): Uri {
    val directory = File(context.cacheDir, "damage_images").apply { mkdirs() }
    val file = File(directory, "damage_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
