package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.QrCodeManager
import com.example.ui.components.QrCameraScanner
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldIgnition
import com.example.ui.theme.EmeraldOnPrimary
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun QrAnchorScreen(
    qrToken: String,
    onRegenerateQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRegenerateDialog by remember { mutableStateOf(false) }
    var showTestScanner by remember { mutableStateOf(false) }
    var testScanResult by remember { mutableStateOf<Boolean?>(null) }

    val qrBitmap = remember(qrToken) {
        if (qrToken.isNotBlank()) QrCodeManager.generateQrBitmap(qrToken, 560) else null
    }
    val fingerprint = remember(qrToken) {
        if (qrToken.isNotBlank()) QrCodeManager.tokenFingerprint(qrToken) else "--------"
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (showTestScanner) {
            QrCameraScanner(
                onQrDetected = { payload ->
                    val matched = QrCodeManager.verifyScannedPayload(payload, qrToken)
                    testScanResult = matched
                    showTestScanner = false
                },
                onClose = { showTestScanner = false },
                subtitle = "Test-scan your printed sheet to verify it matches Anchor $fingerprint"
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter)
                    .testTag("qr_anchor_list"),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "MORNING QR ANCHOR",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Print this unique code and place it away from your bed. Only this exact QR unlocks the alarm.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                if (testScanResult != null) {
                    item {
                        val ok = testScanResult == true
                        Surface(
                            color = if (ok) EmeraldContainer else CrimsonContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (ok) EmeraldIgnition else CrimsonAlert),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_test_scan_result")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) EmeraldIgnition else CrimsonAlert
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (ok) {
                                        "Test scan passed! This QR sheet will unlock your morning challenge."
                                    } else {
                                        "Wrong QR code detected. Print or export your current anchor sheet below."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                item {
                    Surface(
                        color = SurfaceDark,
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (qrBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .size(240.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .padding(14.dp)
                                ) {
                                    Image(
                                        bitmap = qrBitmap.asImageBitmap(),
                                        contentDescription = "Unique Wake Up Call Anchor QR Code",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("generated_qr_image")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, OutlineSubtle)
                            ) {
                                Text(
                                    text = "ANCHOR ID: $fingerprint",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldIgnition,
                                    modifier = Modifier
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .testTag("qr_fingerprint_text")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = "Recommended placement: bathroom mirror, kitchen counter, or entryway door.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                if (qrToken.isNotBlank()) {
                                    QrCodeManager.printQrSheet(context, qrToken)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldIgnition,
                                contentColor = EmeraldOnPrimary
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("print_qr_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("PRINT PDF", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                if (qrToken.isNotBlank()) {
                                    val intent = QrCodeManager.createShareQrIntent(context, qrToken)
                                    context.startActivity(
                                        android.content.Intent.createChooser(intent, "Export Wake Up Call QR Sheet")
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, OutlineSubtle),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("share_qr_button")
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SHARE PNG", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            testScanResult = null
                            showTestScanner = true
                        },
                        border = BorderStroke(1.dp, EmeraldIgnition.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("test_scan_qr_button")
                    ) {
                        Icon(
                            Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = EmeraldIgnition,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TEST SCAN PRINTED QR",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldIgnition
                        )
                    }
                }

                item {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Regenerate Anchor Token",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Invalidates previously printed sheets.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted
                                )
                            }
                            TextButton(
                                onClick = { showRegenerateDialog = true },
                                modifier = Modifier.testTag("regenerate_qr_button")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = AmberPulse,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Regenerate", color = AmberPulse)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRegenerateDialog) {
        AlertDialog(
            onDismissRequest = { showRegenerateDialog = false },
            containerColor = SurfaceElevated,
            title = {
                Text("Regenerate QR Anchor?", color = Color.White)
            },
            text = {
                Text(
                    "Your previous printed QR sheet will immediately stop unlocking Wake Up Call alarms. Make sure to print and place the new QR sheet before your next alarm.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRegenerateQr()
                        testScanResult = null
                        showRegenerateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPulse,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.testTag("confirm_regenerate_qr_button")
                ) {
                    Text("Regenerate")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegenerateDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
