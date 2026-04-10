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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private enum class NavDest(val icon: String, val label: String) {
    DASHBOARD("⬤", "Home"),
    RECOVERY("🏆", "Recovery"),
    DAWATRACK("💊", "DawaTrack"),
    ANALYTICS("▦", "Analytics"),
    PROFILE("◉", "Profile"),
}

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
                        onShareClick = {
                            val report = vm.generateHealthReport()
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, report)
                                type = "text/plain"
                            }
                            val shareIntent = Intent.createChooser(sendIntent, "Share Health Report")
                            context.startActivity(shareIntent)
                        },
                        onExerciseClick = { vm.takeBreak() },
                        onDismissEcg = { vm.dismissEcgPrompt() },
                        onFeedback = { correct -> vm.sendFeedback(correct) },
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
                        onSaveCheckup = { context, appt -> dawaVm.saveCheckup(context, appt) }
                    )
                    NavDest.ANALYTICS -> AnalyticsScreen(
                        state = analytics,
                        insightsState = insights,
                        onFilterSelect = vm::selectAnalyticsFilter,
                    )
                    NavDest.PROFILE -> ProfileScreen(
                        state = profile,
                        onApprovePrescriptions = dawaVm::approvePrescription
                    )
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
        Text(
            text = dest.icon,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = iconColor,
                fontSize = 14.sp,
            ),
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
