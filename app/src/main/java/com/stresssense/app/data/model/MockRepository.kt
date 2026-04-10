package com.stresssense.app.data.model

object MockRepository {

    val vitals = VitalsSnapshot(
        heartRate   = 98,
        hrv         = "Low",
        sleepHours  = 5.33f,
        screenTime  = 6.17f,
        spo2        = 96,
        stressScore = 78,
        stressLevel = StressLevel.HIGH,
    )

    val stressTrend = listOf(
        StressTrendPoint("12AM", 45f),
        StressTrendPoint("3AM",  60f),
        StressTrendPoint("6AM",  55f),
        StressTrendPoint("9AM",  70f),
        StressTrendPoint("12PM", 65f),
        StressTrendPoint("3PM",  80f),
        StressTrendPoint("6PM",  78f),
        StressTrendPoint("Now",  78f),
    )

    val heartRateTrend = listOf(72f, 75f, 88f, 98f, 92f, 85f, 96f, 98f)

    val hrvTrend = listOf(
        HrvTrendPoint("12AM", 55f),
        HrvTrendPoint("3AM",  48f),
        HrvTrendPoint("6AM",  52f),
        HrvTrendPoint("9AM",  38f),
        HrvTrendPoint("12PM", 42f),
        HrvTrendPoint("3PM",  30f),
        HrvTrendPoint("6PM",  28f),
        HrvTrendPoint("Now",  28f),
    )

    // Fake ECG waveform – 60 float points in [-1,1]
    val ecgWaveform = listOf(
        0f, 0.05f, 0.1f, 0.05f, 0f, -0.05f, 0.8f, 1.5f, -0.5f, 0.3f,
        0.2f, 0.1f, 0.05f, 0f, -0.02f, 0f, 0.05f, 0.1f, 0.05f, 0f,
        0f, 0.05f, 0.1f, 0.05f, 0f, -0.05f, 0.8f, 1.5f, -0.5f, 0.3f,
        0.2f, 0.1f, 0.05f, 0f, -0.02f, 0f, 0.05f, 0.1f, 0.05f, 0f,
        0f, 0.05f, 0.1f, 0.05f, 0f, -0.05f, 0.8f, 1.5f, -0.5f, 0.3f,
        0.2f, 0.1f, 0.05f, 0f, -0.02f, 0f, 0.05f, 0.1f, 0.05f, 0f,
    )

    val insights = listOf(
        AiInsight(1, "smartphone", "Late phone usage detected",
            "Screen activity past 1 AM raises cortisol and delays REM sleep by up to 45 min.",
            StressLevel.HIGH),
        AiInsight(2, "bedtime", "Irregular sleep pattern",
            "Your sleep window has shifted 2+ hours over the last 5 days, disrupting circadian rhythm.",
            StressLevel.HIGH),
        AiInsight(3, "favorite", "Elevated resting heart rate",
            "Your HR was 98 bpm at rest. Normal range is 60–80 bpm. Possible sympathetic overactivation.",
            StressLevel.MODERATE),
        AiInsight(4, "trending_down", "HRV below baseline",
            "HRV of 28 ms is 38% below your 7-day average (45 ms), indicating reduced recovery.",
            StressLevel.MODERATE),
        AiInsight(5, "air", "Breathing irregularity",
            "SpO₂ dipped to 94% during the 2–4 AM window. Consider a sleep position check.",
            StressLevel.LOW),
    )

    val alerts = listOf(
        StressAlert(1, "2:30 AM", "High stress detected",
            "Stress score spiked to 91 during sleep. Phone was active for 22 min before this.",
            listOf("Try 4-7-8 breathing", "Reduce screen time", "Sleep before midnight"),
            StressLevel.HIGH),
        StressAlert(2, "9:15 AM", "Elevated heart rate",
            "HR reached 104 bpm during a low-activity period. Possible anxiety spike.",
            listOf("Take a short walk", "Drink water", "Try box breathing"),
            StressLevel.MODERATE),
        StressAlert(3, "3:00 PM", "Moderate stress building",
            "Continuous screen time of 3h 40m with no break detected.",
            listOf("Take a 5-min break", "Step outside briefly"),
            StressLevel.MODERATE),
    )

    val sensors = listOf(
        SensorStatus("ECG Patch",    connected = true,  batteryPct = 82,  lastSync = "2 min ago"),
        SensorStatus("SpO₂ Ring",    connected = true,  batteryPct = 67,  lastSync = "2 min ago"),
        SensorStatus("Smart Watch",  connected = true,  batteryPct = 55,  lastSync = "5 min ago"),
        SensorStatus("Sleep Sensor", connected = false, batteryPct = null, lastSync = "12h ago"),
    )
}
