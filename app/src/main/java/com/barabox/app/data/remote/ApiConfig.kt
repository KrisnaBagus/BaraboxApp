package com.barabox.app.data.remote

/**
 * Centralized cloud backend configuration pointing directly to BaraBox's
 * hosted Supabase project (HTTPS + PostgreSQL + Auth + RLS).
 * Uses only the public publishable key (never service_role).
 */
object ApiConfig {
    const val SUPABASE_URL = "https://gqrjnehnuommpadbuwoo.supabase.co"
    const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_2ad_5VoeSUxFAiA8Qr8JdQ_EKaGpOl0"

    const val DEFAULT_HOST = SUPABASE_URL

    val supabaseAuthUrl: String
        get() = "$SUPABASE_URL/auth/v1"

    val supabaseRestUrl: String
        get() = "$SUPABASE_URL/rest/v1"

    val apiBaseUrl: String
        get() = "$SUPABASE_URL/rest/v1"

    val v1BaseUrl: String
        get() = "$SUPABASE_URL/rest/v1"
}
