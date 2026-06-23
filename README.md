# SensorBike BLE 🚴‍♂️📱

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Bluetooth](https://img.shields.io/badge/Bluetooth_BLE-0082FC?style=for-the-badge&logo=bluetooth&logoColor=white)

O **SensorBike BLE** é um aplicativo Android nativo que transforma uma bicicleta ergométrica genérica em um Sensor Inteligente de Velocidade e Cadência (CSC). Ele permite que bicicletas convencionais se conectem a simuladores de ciclismo virtuais, como **Zwift** e **MyWhoosh**, sem a necessidade de comprar sensores de hardware caros.

## 💡 A Solução (O "Hack" Acústico)

Sensores magnéticos padrão de bicicletas ergométricas (Reed Switches) frequentemente sofrem com problemas de casamento de impedância ao serem conectados em smartphones, fazendo com que o hardware de áudio do celular bloqueie o sinal. 

Para contornar essa limitação de hardware, este projeto utiliza **Processamento Digital de Sinais (DSP)** via microfone. 
Uma pequena abraçadeira de nylon ("enforca-gato") é presa na estrutura da bicicleta. A cada pedalada, o pedal bate na abraçadeira, gerando um ruído. O microfone do celular capta esse pico de áudio e, através de um algoritmo de *Debounce* e limiar de amplitude (*Threshold*), converte a batida em métricas perfeitas de RPM e Velocidade.

## ✨ Funcionalidades

* **Detecção Acústica Precisa:** Filtro passa-baixas e *debounce* temporal para ignorar ruídos ambientes e contabilizar apenas as pedaladas reais.
* **GATT Server Integrado:** Transforma o celular em um periférico Bluetooth Low Energy (BLE) transmitindo o protocolo internacional *Cycling Speed and Cadence* (UUID `0x1816`).
* **Compensação de Roda Virtual:** Matemática embarcada para sincronizar a velocidade física do painel da bicicleta com a velocidade virtual lida pelo jogo (compensação de 1.335x).
* **Timeout Automático:** Zera instantaneamente a velocidade no jogo após 3 segundos sem detectar pedaladas.
* **Dashboard em Tempo Real:** Interface limpa construída em Jetpack Compose para monitorar KM/H e RPM.

## 🛠️ Tecnologias e Arquitetura

* **Linguagem:** Kotlin
* **UI:** Jetpack Compose
* **Áudio DSP:** `AudioRecord` para captura de PCM 16-bit a 44.1kHz.
* **Bluetooth:** API nativa `BluetoothLeAdvertiser` e `BluetoothGattServer`.

### Estrutura do Código
* `AudioCaptureService.kt`: Roda em background capturando o microfone e gerencia o timer de *timeout* (inatividade).
* `PeakDetector.kt`: Processa o buffer de áudio verificando a amplitude contra o *Threshold* de 15.000.
* `MetricsCalculator.kt`: Transforma os pulsos sonoros (Delta T) em cadência nativa e aplica o multiplicador de velocidade (0.25).
* `CscGattServer.kt`: Monta e envia os pacotes *Little Endian* de 11 Bytes seguindo a especificação rigorosa de Bluetooth do Zwift/MyWhoosh.

## 🚀 Como Usar e Configurar

### 1. Preparação da Bicicleta
1. Prenda uma abraçadeira de nylon de forma que o eixo do pedal bata nela uma vez a cada volta completa.
2. Posicione o smartphone no suporte da bicicleta, próximo à abraçadeira.

### 2. Conectando aos Jogos (MyWhoosh / Zwift)
**⚠️ ATENÇÃO:** Sensores BLE não podem ser pareados pelas configurações do Windows.
1. Abra o aplicativo **SensorBike** no seu smartphone.
2. Dê algumas pedaladas e clique no botão **Conectar ao Computador (Iniciar BLE)**. O aplicativo começará a operar como um "Farol" Bluetooth.
3. Abra o MyWhoosh ou Zwift no seu PC.
4. Na tela inicial de Pareamento de Dispositivos do jogo, clique em pesquisar **Sensor de Velocidade** ou **Cadência**.
5. O seu celular aparecerá na lista do jogo. Clique para conectar e comece a treinar!

## 🔧 Personalização para outras Bicicletas

Se você for fazer um *fork* deste projeto para usar em um modelo de bicicleta diferente, pode ser necessário ajustar duas variáveis principais:

**1. Sensibilidade do Microfone (`PeakDetector.kt`)**
```kotlin
// Aumente para ignorar ruídos (ficar mais "surdo") ou diminua para captar batidas mais fracas.
private val threshold: Int = 15000

**2. Compensação de Velocidade do Jogo (CscGattServer.kt)**

Kotlin
// Altere esse fator de acordo com a relação Roda x Jogo da sua bicicleta.
// Ex: (Velocidade do Painel Físico) / (Velocidade Lida no Jogo)
private val COMPENSACAO_JOGO = 1.335

👨‍💻 Autor
Dougllas Silva

Profissional de Tecnologia da Informação e Docente de TI.

Teresina, Piauí, Brasil.

Foco no ensino de programação estruturada, inovação maker e metodologias ativas.

📄 Licença
Este projeto está sob a licença MIT - veja o arquivo LICENSE para mais detalhes. Sinta-se livre para usar, modificar e distribuir!
