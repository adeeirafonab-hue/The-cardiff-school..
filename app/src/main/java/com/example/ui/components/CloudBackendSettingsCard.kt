package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.cloud.AppsScriptCloudRepository
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.RoyalGold
import kotlinx.coroutines.launch

@Composable
fun CloudBackendSettingsCard(
    savedAppsScriptUrl: String,
    onSaveAppsScriptUrl: (String) -> Unit,
    onSyncNow: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlInput by remember(savedAppsScriptUrl) { mutableStateOf(savedAppsScriptUrl) }
    var isTesting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusSuccess by remember { mutableStateOf(false) }

    val isConnected = AppsScriptCloudRepository.isValidAppsScriptUrl(savedAppsScriptUrl)

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, if (isConnected) EmeraldVerified else RoyalGold),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cloud_backend_settings_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.CloudDone else Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = if (isConnected) EmeraldVerified else DeepNavy
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Online Cloud Backend (Google Sheets)", style = MaterialTheme.typography.titleMedium)
                }
                if (isConnected) {
                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldContainer) {
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVerified,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "Paste your deployed Google Apps Script Web App URL (script.google.com/macros/s/.../exec) to enable real-time multi-device Google Sheets sync across all portals without google-services.json or reinstalling the APK.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                label = { Text("Google Apps Script Web App URL") },
                placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_script_url_input")
            )

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusSuccess) EmeraldVerified else CrimsonAlert
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val trimmed = urlInput.trim()
                        isTesting = true
                        statusMessage = null
                        scope.launch {
                            val result = AppsScriptCloudRepository.testConnection(trimmed)
                            isTesting = false
                            result.fold(
                                onSuccess = { okMsg ->
                                    onSaveAppsScriptUrl(trimmed)
                                    statusSuccess = true
                                    statusMessage = "$okMsg • Real-time sync active."
                                    onSyncNow?.invoke()
                                },
                                onFailure = { err ->
                                    statusSuccess = false
                                    statusMessage = err.localizedMessage ?: "Unable to connect to Web App URL."
                                }
                            )
                        }
                    },
                    enabled = !isTesting && urlInput.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_test_apps_script_button")
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Save & Connect Live")
                    }
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("CardiffSchoolCodeGs", APPS_SCRIPT_SETUP_GUIDE))
                            statusSuccess = true
                            statusMessage = "Copied Google Sheets setup instructions (Code.gs is in google-apps-script/Code.gs)."
                        }.onFailure {
                            statusSuccess = false
                            statusMessage = "Copy failed on this device."
                        }
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy backend guide", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

private const val APPS_SCRIPT_SETUP_GUIDE = """
The Cardiff School — Google Sheets Cloud Backend Setup:
1. Open https://sheets.new and create a sheet named "The Cardiff School Database".
2. Click Extensions -> Apps Script, paste the file google-apps-script/Code.gs from this repository.
3. Click Deploy -> New deployment -> Web app (Execute as: Me, Who has access: Anyone).
4. Paste the Web App URL (https://script.google.com/macros/s/.../exec) into The Cardiff School app -> Online Cloud Backend.
"""
