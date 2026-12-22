package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CaptainDashboardScreen(
                        onOpenAccessibilitySettings = {
                            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            startActivity(intent)
                        },
                        onOpenOverlaySettings = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:$packageName")
                                )
                                startActivity(intent)
                            }
                        },
                        onToggleFloatingService = { start ->
                            val intent = Intent(this, FloatingOverlayService::class.java)
                            if (start) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    startForegroundService(intent)
                                } else {
                                    startService(intent)
                                }
                            } else {
                                stopService(intent)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptainDashboardScreen(
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onToggleFloatingService: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { FilterPreferences(context) }

    var minFare by remember { mutableStateOf(prefs.getMinFare().toFloat()) }
    var maxPickup by remember { mutableStateOf(prefs.getMaxPickupKm().toFloat()) }
    var allowShare by remember { mutableStateOf(prefs.getAllowShareRide()) }
    var autoAcceptDelay by remember { mutableStateOf(prefs.getAutoAcceptDelayMs().toFloat()) }
    var wakeScreen by remember { mutableStateOf(prefs.getWakeScreenOnOrder()) }

    var isServiceRunning by remember { mutableStateOf(true) }
    var isFloatingActive by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.TwoWheeler,
                            contentDescription = null,
                            tint = Color(0xFFFFD700),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Rapido Auto-Accept",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Captain Edition v2.4",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Hero Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1B5E20), Color(0xFF2E7D32), Color(0xFF388E3C))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isServiceRunning) Color(0xFF69F0AE) else Color(0xFFFF5252))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isServiceRunning) "ASSISTANT ACTIVE" else "ASSISTANT STOPPED",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Switch(
                                checked = isServiceRunning,
                                onCheckedChange = {
                                    isServiceRunning = it
                                    RapidoAutoAcceptService.isServiceRunning = it
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF69F0AE),
                                    checkedTrackColor = Color(0xFF1B5E20)
                                ),
                                modifier = Modifier.testTag("master_switch")
                            )
                        }

                        Text(
                            text = "Instant Screen Wake & Auto-Accept Tapper is monitoring Rapido Captain app.",
                            color = Color(0xFFE8F5E9),
                            fontSize = 13.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenAccessibilitySettings,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.3f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("accessibility_btn")
                            ) {
                                Icon(Icons.Default.Accessibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Accessibility", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    isFloatingActive = !isFloatingActive
                                    onToggleFloatingService(isFloatingActive)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFloatingActive) Color(0xFFFF5252) else Color(0xFF00C853)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("floating_bubble_btn")
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isFloatingActive) "Hide Bubble" else "Show Bubble", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Permissions Check Card
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("System Permissions & Overlays", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "Required for waking up the screen from sleep and tapping the Accept button over the Rapido app.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenOverlaySettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_permission_btn")
                    ) {
                        Icon(Icons.Default.Window, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Grant Overlay Permission")
                    }
                }
            }

            // Filter Configuration Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FilterList, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ride Acceptance Filters", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    // Minimum Fare Slider
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Minimum Fare Threshold", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("₹${minFare.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = minFare,
                            onValueChange = {
                                minFare = it
                                prefs.setMinFare(it.toInt())
                            },
                            valueRange = 20f..200f,
                            steps = 35,
                            modifier = Modifier.testTag("min_fare_slider")
                        )
                        Text("Orders below ₹${minFare.toInt()} will be automatically ignored.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    // Max Pickup Distance
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Max Pickup Distance", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(String.format("%.1f km", maxPickup), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = maxPickup,
                            onValueChange = {
                                maxPickup = it
                                prefs.setMaxPickupKm(it.toDouble())
                            },
                            valueRange = 0.5f..5.0f,
                            steps = 9,
                            modifier = Modifier.testTag("max_pickup_slider")
                        )
                        Text("Orders with pickup further than ${String.format("%.1f km", maxPickup)} will be ignored.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                    // Allow Share Ride Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow Share / Pool Rides", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Accept multi-passenger share orders", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = allowShare,
                            onCheckedChange = {
                                allowShare = it
                                prefs.setAllowShareRide(it)
                            },
                            modifier = Modifier.testTag("share_ride_switch")
                        )
                    }

                    // Wake Screen on Order
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wake Screen & Dismiss Keyguard", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Turn on display instantly when order arrives in sleep mode", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = wakeScreen,
                            onCheckedChange = {
                                wakeScreen = it
                                prefs.setWakeScreenOnOrder(it)
                            },
                            modifier = Modifier.testTag("wake_screen_switch")
                        )
                    }

                    // Auto-Accept Tap Delay
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Auto-Accept Tap Delay", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${autoAcceptDelay.toInt()} ms", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = autoAcceptDelay,
                            onValueChange = {
                                autoAcceptDelay = it
                                prefs.setAutoAcceptDelayMs(it.toLong())
                            },
                            valueRange = 50f..1000f,
                            steps = 19,
                            modifier = Modifier.testTag("delay_slider")
                        )
                    }
                }
            }

            // Quick Guide Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Captain Instructions", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Text(
                        "1. Enable Accessibility Service for Rapido Auto-Accept.\n" +
                        "2. Set your minimum fare and maximum pickup distance.\n" +
                        "3. Keep this app running in background while online on Rapido Captain app.\n" +
                        "4. When a ride arrives (even with screen locked), the app instantly wakes up the screen and taps Accept.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
