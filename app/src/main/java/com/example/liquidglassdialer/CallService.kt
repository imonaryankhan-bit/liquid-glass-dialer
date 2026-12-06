package com.example.liquidglassdialer

import android.telecom.Call
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ActiveCall {
    private val _call = MutableStateFlow<Call?>(null)
    val call = _call.asStateFlow()
    internal fun set(value: Call?) { _call.value = value }
}

class DialerInCallService : InCallService() {
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) { ActiveCall.set(call) }
    }
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        call.registerCallback(callback)
        ActiveCall.set(call)
    }
    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        ActiveCall.set(null)
        super.onCallRemoved(call)
    }
}
fun answerActiveCall(call: Call?) { call?.answer(VideoProfile.STATE_AUDIO_ONLY) }
fun endActiveCall(call: Call?) { call?.disconnect() }