package com.stresssense.app.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.stresssense.app.ui.theme.BackgroundDark
import com.stresssense.app.ui.theme.BorderColor
import com.stresssense.app.ui.theme.Surface2
import com.stresssense.app.ui.theme.TealPrimary
import com.stresssense.app.ui.theme.TextMuted
import com.stresssense.app.ui.theme.TextPrimary
import com.stresssense.app.ui.theme.StressSenseTheme
import com.stresssense.app.viewmodel.StressSenseViewModel
import com.stresssense.app.viewmodel.DawaTrackViewModel
import com.stresssense.app.utils.UsageStatsHelper

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

private enum class NavDest(val icon: ImageVector, val label: String) {
    DASHBOARD(Icons.Default.Home, "Home"),
    RECOVERY(Icons.Default.Healing, "Recovery"),
    DAWATRACK(Icons.Default.Medication, "DawaTrack"),
    ANALYTICS(Icons.Default.Analytics, "Analytics"),
    PROFILE(Icons.Default.Person, "Profile"),
}

// ... StressSenseApp stays the same down to BottomNavBar ...
@Composable
fun StressSenseApp(
    vm: StressSenseViewModel = viewModel(),
    dawaVm: DawaTrackViewModel = viewModel()
) {
    var current by remember { mutableStateOf(NavDest.DASHBOARD) }

    val dashboard by vm.dashboard.collectAsStateWithLifecycle()
    val analytics by vm.analytics.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val dawaTrack by dawaVm.dawaTrack.collectAsStateWithLifecycle()
    val insights by vm.insights.collectAsStateWithLifecycle()
    val aiAnalysis by vm.aiAnalysis.collectAsStateWithLifecycle()
    
    val context = LocalContext.current

    LaunchedEffect(context) {
        vm.attachContext(context)
        if (!UsageStatsHelper.hasUsageStatsPermission(context)) {
            UsageStatsHelper.requestUsageStatsPermission(context)
        } else {
            vm.refreshUsageDerivedVitals()
        }
    }

    Scaffold(
        containerColor = BackgroundDark,
        bottomBar = {
            BottomNavBar(
                current = current,
                onSelect = { current = it },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    fadeIn() togetherWith fadeOut()
                },
                label = "navTransition",
            ) { dest ->
                when (dest) {
                    NavDest.DASHBOARD -> DashboardScreen(
                        state = dashboard,
                        aiAnalysis = aiAnalysis,
                        onDownloadClick = {
                            val pdfUri = com.stresssense.app.ui.components.PdfGenerator.generateHealthReportPdf(context, dashboard)
                            if (pdfUri != null) {
                                try {
                                    val fileName = "StressSense_Report_${System.currentTimeMillis()}.pdf"
                                    val contentResolver = context.contentResolver
                                    val contentValues = android.content.ContentValues().apply {
                                        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                                        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                            put(android.provider.MediaStore.MediaColumns.RELATIVE_PATH, android.os.Environment.DIRECTORY_DOWNLOADS)
                                        }
                                    }
                                    
                                    val downloadsUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
                                    } else {
                                        android.provider.MediaStore.Files.getContentUri("external")
                                    }

                                    val uri = contentResolver.insert(downloadsUri, contentValues)
                                    if (uri != null) {
                                        contentResolver.openOutputStream(uri)?.use { outputStream ->
                                            context.contentResolver.openInputStream(pdfUri)?.use { inputStream ->
                                                inputStream.copyTo(outputStream)
                                            }
                                        }
                                        android.widget.Toast.makeText(context, "Report saved to Downloads", android.widget.Toast.LENGTH_LONG).show()
                                    }
                                } catch (e: Exception) {
                                    android.widget.Toast.makeText(context, "Download failed", android.widget.Toast.LENGTH_SHORT).show()
                                    e.printStackTrace()
                                }
                            }
                        },
                        onExerciseClick = { vm.takeBreak() },
                        onDismissEcg = { vm.dismissEcgPrompt() },
                        onFeedback = { correct -> vm.sendFeedback(correct) },
                        onRefreshUsage = { vm.refreshUsageDerivedVitals() },
                    )
                    NavDest.RECOVERY -> RecoveryScreen(
                        state = dashboard,
                        onTakeBreak = { vm.takeBreak() }
                    )
                    NavDest.DAWATRACK -> DawaTrackScreen(
                        state = dawaTrack,
                        onSearch = dawaVm::searchMedicines,
                        onGeneratePrescription = dawaVm::generatePrescription,
                        onClearPrescription = dawaVm::clearPrescription,
                        onSaveMedicine = { context, med -> dawaVm.saveMedicineWithReminders(context, med) },
                        onRemoveMedicine = { med -> dawaVm.removeSavedMedicine(med) },
                        onRefreshAlarms = { context -> dawaVm.refreshAlarms(context) },
                        onSavePrescription = { context, p, meds, uri -> dawaVm.saveFullPrescription(context, p, meds, uri) },
                        onInitPlaces = { context -> dawaVm.initPlaces(context) },
                        onSearchPlaces = { query -> dawaVm.searchPlaces(query) },
                        onResolvePlaceCoordinates = { placeId, callback ->
                            dawaVm.fetchPlaceCoordinates(placeId, callback)
                        },
                        onSaveCheckup = { context, appt -> dawaVm.saveCheckup(context, appt) }
                    )
                    NavDest.ANALYTICS -> AnalyticsScreen(
                        state = analytics,
                        insightsState = insights,
                        aiAnalysis = aiAnalysis,
                        onFilterSelect = vm::selectAnalyticsFilter,
                        onExportPdf = { vm.exportAnalyticsPdf(context) }
                    )
                    NavDest.PROFILE -> ProfileScreen(state = profile)
                }
            }
        }
    }
}

@Composable
private fun BottomNavBar(
    current: NavDest,
    onSelect: (NavDest) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface2)
            .border(
                width = 0.5.dp,
                color = BorderColor,
                shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp),
            )
            .navigationBarsPadding()
            .height(64.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavDest.entries.forEach { dest ->
            NavItem(
                dest = dest,
                selected = dest == current,
                onClick = { onSelect(dest) },
            )
        }
    }
}

@Composable
private fun NavItem(
    dest: NavDest,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val iconColor = if (selected) TealPrimary else TextMuted
    val labelColor = if (selected) TextPrimary else TextMuted

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(20.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) TealPrimary else BackgroundDark),
        )
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = dest.label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = labelColor,
                fontWeight = if (selected) FontWeight.W600 else FontWeight.W400,
                fontSize = 9.sp,
            ),
        )
    }
}
