
package com.aks.sms

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AKSSMSApp()
        }
    }
}

@Composable
fun AKSSMSApp() {

    val context = LocalContext.current

    var message by remember { mutableStateOf("") }
    var numberText by remember { mutableStateOf("") }
    var delay by remember { mutableStateOf("10") }
    var consent by remember { mutableStateOf(false) }
    var current by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready") }

    val numbers = remember(numberText) {
        numberText.split(',', '\n', ';', ' ')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }

    val total = numbers.size
    val remaining = (total - current).coerceAtLeast(0)

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF20C9FF),
            secondary = Color(0xFFB66CFF),
            background = Color(0xFF07101F),
            surface = Color(0xFF14243D)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF07101F),
                            Color(0xFF172D50)
                        )
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {

            Text(
                "AKS SMS",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF36D1FF)
            )

            Text(
                "SMART SMS MARKETING",
                color = Color.LightGray,
                fontSize = 11.sp
            )

            Spacer(Modifier.height(20.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF14243D)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {

                Column(Modifier.padding(16.dp)) {

                    Text(
                        "WRITE MESSAGE",
                        color = Color(0xFF36D1FF),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        placeholder = {
                            Text("Type your SMS here...")
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        "ADD MOBILE NUMBERS",
                        color = Color(0xFF36D1FF),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = numberText,
                        onValueChange = { numberText = it },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4,
                        placeholder = {
                            Text("Paste numbers here...")
                        }
                    )

                    Text(
                        "$total unique numbers",
                        color = Color.LightGray
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = delay,
                        onValueChange = {
                            delay = it.filter { c -> c.isDigit() }
                        },
                        label = {
                            Text("Delay in seconds")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Row {
                        Checkbox(
                            checked = consent,
                            onCheckedChange = { consent = it }
                        )

                        Text(
                            "Recipients have agreed to receive my SMS",
                            color = Color.White,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {

                            when {

                                !consent ->
                                    status = "Confirm recipient permission first."

                                message.isBlank() ->
                                    status = "Please write a message."

                                numbers.isEmpty() ->
                                    status = "Please add numbers."

                                paused ->
                                    status = "Resume the queue first."

                                current >= total ->
                                    status = "All numbers processed."

                                else -> {

                                    val number = numbers[current]

                                    val intent = Intent(
                                        Intent.ACTION_SENDTO,
                                        Uri.parse("smsto:${Uri.encode(number)}")
                                    ).apply {
                                        putExtra("sms_body", message)
                                    }

                                    try {
                                        context.startActivity(intent)
                                        current++

                                        status =
                                            "SMS composer opened for $number. Press Send in your SMS app."

                                    } catch (e: Exception) {
                                        status = "SMS app not available."
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp),
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Text(
                            "▶ OPEN NEXT SMS",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            paused = !paused
                            status = if (paused) {
                                "Queue paused"
                            } else {
                                "Queue resumed"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (paused) "RESUME" else "PAUSE"
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            current = 0
                            paused = false
                            status = "Queue reset"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("RESET")
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF14243D)
                ),
                shape = RoundedCornerShape(20.dp)
            ) {

                Column(Modifier.padding(16.dp)) {

                    Text(
                        "LIVE STATUS",
                        color = Color(0xFF36D1FF),
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        status,
                        color = Color.White
                    )

                    Spacer(Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = {
                            if (total == 0) 0f
                            else current.toFloat() / total
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Text("Processed: $current", color = Color.White)
                    Text("Remaining: $remaining", color = Color.White)
                    Text("Total: $total", color = Color.White)

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Opened does not mean SMS delivered.",
                        color = Color(0xFFFFD27A),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "SIM INFORMATION",
                color = Color(0xFF36D1FF),
                fontWeight = FontWeight.Bold
            )

            Text(
                "Choose SIM 1 or SIM 2 in your phone's SMS app if available.",
                color = Color.LightGray
            )

            Spacer(Modifier.height(20.dp))

            Text(
                "AKS SMS • PROFESSIONAL EDITION",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}
