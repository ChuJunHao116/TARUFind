package com.example.campuslostandfound.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseClient {
    val client = createSupabaseClient(
        supabaseUrl = "https://eydqvegnwareybbzilmm.supabase.co",
        supabaseKey = "sb_publishable_m1owxFKpwQS83-03CIA-JQ_gAC5k_D-"
    ) {
        install(Auth)
        install(Postgrest)
        install(Storage)
        install(Functions)
    }
}
