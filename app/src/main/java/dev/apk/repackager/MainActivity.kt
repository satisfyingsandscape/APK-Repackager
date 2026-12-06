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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.apk.repackager.core.ApkInspector
import dev.apk.repackager.core.ApkMetadata
import dev.apk.repackager.core.ApkRepackager
import dev.apk.repackager.core.PackageIdGenerator
import dev.apk.repackager.core.RepackageRequest
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { RepackagerScreen() } } }
    }
}

private fun Throwable.toUserDiagnostic(): String {
    return generateSequence(this) { it.cause }
        .take(6)
        .joinToString(" → ") { error ->
            val message = error.message?.takeIf { it.isNotBlank() }
            if (message == null) error.javaClass.name else "${error.javaClass.name}: $message"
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
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf("Choose an APK to inspect it locally on this device.") }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri: Uri? ->
        val file = generatedFile
        if (uri != null && file != null) {
            busy = true
            status = "Saving the signed APK…"
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri, "wt").use { output ->
                            requireNotNull(output) { "Android could not open the selected destination." }
                            file.inputStream().use { input -> input.copyTo(output) }
                        }
                    }
                }
                status = if (result.isSuccess) {
                    "Done. The repackaged APK was saved. You can now install it from your file manager."
                } else {
                    result.exceptionOrNull()?.toUserDiagnostic() ?: "Could not save the output APK."
                }
                busy = false
            }
        } else if (uri == null) {
            status = "Export cancelled. The generated APK remains in temporary app storage until cleanup."
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            metadata?.cachedFile?.delete()
            metadata = null
            generatedFile?.delete()
            generatedFile = null
            status = "Inspecting APK…"
            scope.launch {
                val result = withContext(Dispatchers.IO) { ApkInspector.inspect(context, uri) }
                metadata = result.getOrNull()
                if (metadata != null) {
                    displayName = metadata!!.label
                    packageId = PackageIdGenerator.suggest(metadata!!.packageName)
                    status = "APK inspected. Choose a new app name and package ID."
                } else {
                    status = result.exceptionOrNull()?.toUserDiagnostic() ?: "Could not inspect this file."
                }
                busy = false
            }
        }
    }

    val canRepackage = metadata != null && displayName.isNotBlank() &&
        displayName.length <= 80 && PackageIdGenerator.isValid(packageId) &&
        packageId != metadata?.packageName && !busy

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("APK Repackager", style = MaterialTheme.typography.headlineMedium)
        Text("Create a separately installable APK variant — entirely on your device.")

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Select source APK", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                    },
                    enabled = !busy
                ) { Text("Choose APK") }
                metadata?.let {
                    HorizontalDivider()
                    Text("File: ${it.fileName}")
                    Text("Original app: ${it.label}")
                    Text("Original package: ${it.packageName}")
                    Text("Version: ${it.versionName ?: "Unknown"}")
                    Text("Size: ${"%.1f".format(it.sizeBytes / 1024.0 / 1024.0)} MB")
                }
            }
        }

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. New app identity", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = displayName, onValueChange = { displayName = it },
                    label = { Text("Displayed app name") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, enabled = !busy
                )
                OutlinedTextField(
                    value = packageId, onValueChange = { packageId = it },
                    label = { Text("New package ID") }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, enabled = !busy,
                    isError = packageId.isNotBlank() && !PackageIdGenerator.isValid(packageId)
                )
                Text("The package ID must be unique and different from the original.", style = MaterialTheme.typography.bodySmall)
            }
        }

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3. Rebuild, sign and export", style = MaterialTheme.typography.titleMedium)
                Text("The app updates the APK binary manifest and resource table, then signs the result automatically on this device.")
                Button(
                    onClick = {
                        val source = metadata ?: return@Button
                        busy = true
                        status = "Rebuilding APK. This can take several minutes…"
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    ApkRepackager(context).repackage(
                                        RepackageRequest(source.cachedFile, source.packageName, packageId, displayName)
                                    )
                                }
                            }
                            val output = result.getOrNull()
                            generatedFile = output?.file
                            status = if (output != null) {
                                val badgeStatus = if (output.iconBadgeApplied) {
                                    "The original icon artwork and background were retained, with a clone badge added."
                                } else {
                                    "The original icon was kept, but the badge could not be added: ${output.iconBadgeWarning ?: "unsupported icon format"}"
                                }
                                "Rebuild and signature verification succeeded. $badgeStatus Choose where to save the APK."
                            } else {
                                result.exceptionOrNull()?.toUserDiagnostic() ?: "Repackaging failed."
                            }
                            busy = false
                            if (output != null) saveLauncher.launch("${packageId.substringAfterLast('.')}.apk")
                        }
                    },
                    enabled = canRepackage,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Repackage APK") }
            }
        }

        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(status, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Important: changing the package ID and signing certificate does not guarantee every app will work. Hard-coded package references, server-side checks, Play Integrity, licensing, or login callbacks may depend on the original identity. Split APK sets are not supported yet. Only modify APKs you own or are authorized to modify.",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "Your source APK is kept unchanged. APK contents are processed locally and are never uploaded.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
