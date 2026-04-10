package com.stresssense.app.data.supabase

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime

val supabase = createSupabaseClient(
    supabaseUrl = "https://illirjtiwudwybtxvvbf.supabase.co/",
    supabaseKey = "REDACTED_SUPABASE_TOKEN"
) {
    install(Postgrest)
    install(Realtime)
}
