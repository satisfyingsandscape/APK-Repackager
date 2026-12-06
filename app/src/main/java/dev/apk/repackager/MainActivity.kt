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
    var metadata by remember { mutableStateOf<List<ApkMetadata>>(emptyList()) }
    var displayName by remember { mutableStateOf("") }
    var packageId by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var status by remember { mutableStateOf("Choose an APK or a complete split APK set to inspect it locally on this device.") }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val file = generatedFile
        if (uri != null && file != null) {
            busy = true
            status = "Saving the rebuilt output…"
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
                    if (file.extension.equals("zip", true)) {
                        "Done. The split APK set was saved. Extract every APK and install them together with a split-APK installer."
                    } else {
                        "Done. The repackaged APK was saved. You can now install it from your file manager."
                    }
                } else {
                    result.exceptionOrNull()?.toUserDiagnostic() ?: "Could not save the output."
                }
                busy = false
            }
        } else if (uri == null) {
            status = "Export cancelled. The generated output remains in temporary app storage until cleanup."
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            busy = true
            metadata.forEach { it.cachedFile.delete() }
            metadata = emptyList()
            generatedFile?.delete()
            generatedFile = null
            status = if (uris.size == 1) "Inspecting APK…" else "Inspecting selected APKs and validating the split set…"
            scope.launch {
                val result = withContext(Dispatchers.IO) { ApkInspector.inspectMany(context, uris) }
                val inspected = result.getOrNull()
                metadata = inspected.orEmpty().sortedBy { if (it.splitName.isNullOrBlank()) 0 else 1 }
                if (metadata.isNotEmpty()) {
                    val base = metadata.first()
                    displayName = base.label
                    packageId = PackageIdGenerator.suggest(base.packageName)
                    status = if (metadata.size == 1) {
                        "APK inspected. Choose a new app name and package ID."
                    } else {
                        "Split APK set validated: one base APK and ${metadata.size - 1} split APK(s). Choose a new app name and package ID."
                    }
                } else {
                    status = result.exceptionOrNull()?.toUserDiagnostic() ?: "Could not inspect the selected APK files."
                }
                busy = false
            }
        }
    }

    val baseMetadata = metadata.firstOrNull { it.splitName.isNullOrBlank() }
    val canRepackage = baseMetadata != null && displayName.isNotBlank() &&
        displayName.length <= 80 && PackageIdGenerator.isValid(packageId) &&
        packageId != baseMetadata.packageName && !busy

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("APK Repackager", style = MaterialTheme.typography.headlineMedium)
        Text("Create a separately installable APK variant — entirely on your device.")

        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("1. Select source APKs", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = {
                        picker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                    },
                    enabled = !busy
                ) { Text("Choose APKs") }
                Text(
                    "For split apps, select the base APK and every matching configuration/feature split together.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (metadata.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Original app: ${baseMetadata?.label ?: "Unknown"}")
                    Text("Original package: ${baseMetadata?.packageName ?: "Unknown"}")
                    Text("Version: ${baseMetadata?.versionName ?: "Unknown"}")
                    Text("Selected files: ${metadata.size}")
                    metadata.forEach { item ->
                        val kind = item.splitName?.let { "Split: $it" } ?: "Base APK"
                        Text("$kind — ${item.fileName} (${"%.1f".format(item.sizeBytes / 1024.0 / 1024.0)} MB)")
                    }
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
                Text("The app updates the binary manifests and resource tables, adds the clone icon badge to the base APK, then signs every APK with the same local signing key.")
                Button(
                    onClick = {
                        val selected = metadata
                        val base = selected.firstOrNull { it.splitName.isNullOrBlank() } ?: return@Button
                        busy = true
                        status = "Rebuilding and signing ${selected.size} APK file(s). This can take several minutes…"
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    ApkRepackager(context).repackage(
                                        RepackageRequest(
                                            sourceApk = base.cachedFile,
                                            originalPackage = base.packageName,
                                            newPackage = packageId,
                                            displayName = displayName,
                                            sourceApks = selected.map { it.cachedFile }
                                        )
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
                                val outputStatus = if (output.isSplitSet) {
                                    "A signed split-set ZIP was created. Extract all APKs and install them together."
                                } else {
                                    "A signed APK was created."
                                }
                                "$outputStatus $badgeStatus Choose where to save the output."
                            } else {
                                result.exceptionOrNull()?.toUserDiagnostic() ?: "Repackaging failed."
                            }
                            busy = false
                            if (output != null) saveLauncher.launch(output.file.name)
                        }
                    },
                    enabled = canRepackage,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (metadata.size > 1) "Repackage split APK set" else "Repackage APK") }
            }
        }

        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(status, style = MaterialTheme.typography.bodyMedium)
        Text(
            "Important: changing the package ID and signing certificate does not guarantee every app will work. Hard-coded package references, server-side checks, Play Integrity, licensing, or login callbacks may depend on the original identity. Split APK sets are exported as a ZIP; install all extracted APKs together. Only modify APKs you own or are authorized to modify.",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "Your source APKs are kept unchanged. APK contents are processed locally and are never uploaded.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
