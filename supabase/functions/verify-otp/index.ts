import { serve } from "https://deno.land/std@0.168.0/http/server.ts"
import { createClient } from "https://esm.sh/@supabase/supabase-js@2"

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
}

serve(async (req) => {
  if (req.method === 'OPTIONS') {
    return new Response('ok', { headers: corsHeaders })
  }

  try {
    const { email, code, purpose } = await req.json()
    if (!email || !code || !purpose) {
      return new Response(JSON.stringify({ error: 'Missing email, code or purpose' }), {
        status: 400,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    const supabaseAdmin = createClient(
      Deno.env.get('SUPABASE_URL') ?? '',
      Deno.env.get('SUPABASE_SERVICE_ROLE_KEY') ?? ''
    )

    // Query latest unverified and unexpired matching record
    const { data: otps, error: fetchError } = await supabaseAdmin
      .from('email_otps')
      .select('*')
      .eq('email', email)
      .eq('purpose', purpose)
      .eq('verified', false)
      .gt('expires_at', new Date().toISOString())
      .order('created_at', { ascending: false })
      .limit(1)

    if (fetchError) throw fetchError

    if (!otps || otps.length === 0) {
      return new Response(JSON.stringify({ success: false, error: 'Verification code has expired or was not requested.' }), {
        status: 400,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    const latestOtp = otps[0]

    if (latestOtp.code !== code.toString().trim()) {
      return new Response(JSON.stringify({ success: false, error: 'Invalid verification code.' }), {
        status: 400,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      })
    }

    // Mark as verified
    const { error: updateError } = await supabaseAdmin
      .from('email_otps')
      .update({ verified: true })
      .eq('id', latestOtp.id)

    if (updateError) throw updateError

    return new Response(JSON.stringify({ success: true, message: 'OTP verified successfully' }), {
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
    })
  } catch (error) {
    return new Response(JSON.stringify({ error: error.message }), {
      status: 400,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
    })
  }
})
