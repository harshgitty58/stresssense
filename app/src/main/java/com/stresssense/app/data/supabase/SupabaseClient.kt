package com.stresssense.app.data.supabase

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage

val supabase = createSupabaseClient(
    supabaseUrl = "https://illirjtiwudwybtxvvbf.supabase.co",
    supabaseKey = "REDACTED_SUPABASE_TOKEN"
) {
    install(Postgrest)
    install(Realtime)
    install(Storage)
}
