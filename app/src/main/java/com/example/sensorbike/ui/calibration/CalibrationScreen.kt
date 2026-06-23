package com.example.sensorbike.ui.calibration

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun CalibrationScreen(
    onCalibrationComplete: () -> Unit,
    viewModel: CalibrationViewModel = viewModel()
) {
    val pulseCount by viewModel.pulseCount.collectAsState()
    val isCalibrating by viewModel.isCalibrating.collectAsState()
    val calculatedRatio by viewModel.calculatedRatio.collectAsState()
    
    var step by remember { mutableStateOf(1) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (step) {
            1 -> {
                Text("Bem-vindo ao SensorBike", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                Text("Cada bicicleta é diferente. Vamos calibrar a sua.")
                Spacer(Modifier.height(8.dp))
                Text("Conecte o cabo na entrada de fone. Quando estiver pronto, dê 10 pedaladas completas.")
                Spacer(Modifier.height(32.dp))
                Button(onClick = { 
                    viewModel.startCalibration()
                    step = 2 
                }) {
                    Text("Calibrar Minha Bicicleta")
                }
            }
            2 -> {
                Text("Calibrando...", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                Text("Dê as 10 pedaladas agora.")
                Spacer(Modifier.height(32.dp))
                Text("Pulsos detectados: $pulseCount", style = MaterialTheme.typography.displayLarge)
                Spacer(Modifier.height(32.dp))
                Button(onClick = { 
                    viewModel.stopAndCalculate()
                    step = 3 
                }) {
                    Text("Finalizar 10 Pedaladas")
                }
            }
            3 -> {
                Text("Calibração Concluída", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                Text("Relacao_Transmissao calculada: $calculatedRatio")
                Spacer(Modifier.height(8.dp))
                Text("Isso significa que cada pedalada gera em média $calculatedRatio pulsos na roda.")
                Spacer(Modifier.height(32.dp))
                Button(onClick = {
                    viewModel.saveRatio()
                    onCalibrationComplete()
                }) {
                    Text("Salvar Configuração")
                }
            }
        }
    }
}