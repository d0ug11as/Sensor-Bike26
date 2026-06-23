package com.example.sensorbike.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel()
) {
    val speed by viewModel.speed.collectAsState()
    val cadence by viewModel.cadence.collectAsState()
    val isBleStarted by viewModel.isBleStarted.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "SensorBike Dashboard",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MetricCard(label = "Velocidade", value = "%.1f".format(speed), unit = "km/h")
            Spacer(Modifier.height(24.dp))
            MetricCard(label = "Cadência", value = "%.0f".format(cadence), unit = "RPM")
        }

        Button(
            onClick = { viewModel.toggleBle() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isBleStarted) Color.Red else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(if (isBleStarted) "Parar Bluetooth" else "Conectar ao Computador (Iniciar BLE)")
        }
    }
}

@Composable
fun MetricCard(label: String, value: String, unit: String) {
    Card(
        modifier = Modifier.fillMaxWidth().height(140.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(unit, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 12.dp))
            }
        }
    }
}