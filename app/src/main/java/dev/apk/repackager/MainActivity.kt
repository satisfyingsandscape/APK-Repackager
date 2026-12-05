package dev.apk.repackager

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import dev.apk.repackager.core.ApkInspector
import dev.apk.repackager.core.ApkMetadata
import dev.apk.repackager.core.PackageIdGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { RepackagerScreen() } } }
    }
}

@Composable
private fun RepackagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var metadata by remember { mutableStateOf<ApkMetadata?>(null) }
    var displayName by remember { mutableStateOf("") }
    var packageId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Choose an APK to inspect it on this device.") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            status = "Inspecting APK…"
            scope.launch {
                val result = withContext(Dispatchers.IO) { ApkInspector.inspect(context, uri) }
                metadata = result.getOrNull()
                if (metadata != null) {
                    displayName = metadata!!.label
                    packageId = PackageIdGenerator.suggest(metadata!!.packageName)
                    status = "APK inspected. Rebuilding and signing are not available in this prototype yet."
                } else status = result.exceptionOrNull()?.message ?: "Could not inspect this file."
                busy = false
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("APK Repackager", style = MaterialTheme.typography.headlineMedium)
        Text("Offline APK inspection and repackaging workspace")
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Select source APK", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream")) }, enabled = !busy) { Text("Choose APK") }
                metadata?.let {
                    Text("File: ${it.fileName}")
                    Text("Original app: ${it.label}")
                    Text("Original package: ${it.packageName}")
                    Text("Version: ${it.versionName ?: "Unknown"}")
                    Text("Size: ${it.sizeBytes / 1024 / 1024} MB")
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. New app identity", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Displayed app name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(packageId, { packageId = it }, label = { Text("New package ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("Use a unique reverse-domain package ID.", style = MaterialTheme.typography.bodySmall)
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. Repackage", style = MaterialTheme.typography.titleMedium)
                Text("Rebuilding and signing are not implemented yet. This action is disabled to avoid producing an invalid APK.")
                Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("Repackage APK — coming later") }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(status)
        Text("No APK is uploaded. Inspection happens locally. Only use APKs you are authorized to modify.", style = MaterialTheme.typography.bodySmall)
    }
}
