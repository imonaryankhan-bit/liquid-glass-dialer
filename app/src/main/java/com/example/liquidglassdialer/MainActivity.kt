package com.example.liquidglassdialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { LiquidDialerApp() }
    }
}

private data class PhoneEntry(val title: String, val number: String)

@Composable
private fun LiquidDialerApp() {
    val context = LocalContext.current
    var dark by remember { mutableStateOf(true) }
    var number by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Keypad") }
    var contacts by remember { mutableStateOf(emptyList<PhoneEntry>()) }
    var recents by remember { mutableStateOf(emptyList<PhoneEntry>()) }
    val activeCall by ActiveCall.call.collectAsState()
    val roleManager = remember { context.getSystemService(RoleManager::class.java) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it[Manifest.permission.READ_CONTACTS] == true) contacts = loadContacts(context)
        if (it[Manifest.permission.READ_CALL_LOG] == true) recents = loadRecents(context)
    }
    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    fun askPermissions() {
        val permissions = arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG)
        val missing = permissions.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
        else { contacts = loadContacts(context); recents = loadRecents(context) }
    }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >=  Q_VERSION &&
            roleManager.isRoleAvailable(RoleManager.ROLE_DIALER) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) {
            roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        } else askPermissions()
    }

    val bg = if (dark) Color(0xFF080B14) else Color(0xFFE8EEF8)
    val fg = if (dark) Color(0xFFF5F7FF) else Color(0xFF111827)
    val muted = if (dark) Color(0xFF9CA9C4) else Color(0xFF64748B)
    val glass = if (dark) Color.White.copy(alpha = .10f) else Color.White.copy(alpha = .62f)

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (dark) listOf(Color(0xFF17233B), bg, Color(0xFF090B12)) else listOf(Color.White, bg, Color(0xFFDCE8FA))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("PHONE", color = muted, fontSize = 11.sp, letterSpacing = 3.sp)
                    Text("Liquid Glass", color = fg, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
                Surface(onClick = { dark = !dark }, shape = CircleShape, color = glass, border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .2f))) {
                    Row(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (dark) Icons.Default.LightMode else Icons.Default.DarkMode, null, tint = fg, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text(if (dark) "Light" else "Dark", color = fg)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(glass).border(1.dp, Color.White.copy(alpha = .18f), RoundedCornerShape(22.dp)).padding(5.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Keypad", "Recents", "Contacts").forEach { item ->
                    val selected = tab == item
                    Surface(onClick = {
                        tab = item
                        if (item == "Contacts") contacts = loadContacts(context)
                        if (item == "Recents") recents = loadRecents(context)
                    }, shape = RoundedCornerShape(16.dp), color = if (selected) Color(0xFF7897F7) else Color.Transparent) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(when(item) { "Keypad" -> Icons.Default.Keyboard; "Recents" -> Icons.Default.History; else -> Icons.Default.Contacts }, null, tint = if (selected) Color.White else muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp)); Text(item, color = if (selected) Color.White else muted, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            when (tab) {
                "Keypad" -> {
                    Text(if (number.isEmpty()) "Enter number" else number, color = fg, fontSize = 32.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center, maxLines = 1)
                    Spacer(Modifier.height(22.dp))
                    val keys = listOf("1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO", "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "")
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        keys.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                row.forEach { (digit, letters) ->
                                    Column(Modifier.size(78.dp).clip(CircleShape).background(glass).border(1.dp, Color.White.copy(alpha = .2f), CircleShape).clickable { number += digit }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                        Text(digit, color = fg, fontSize = 28.sp)
                                        if (letters.isNotEmpty()) Text(letters, color = muted, fontSize = 9.sp, letterSpacing = 2.sp)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(50.dp))
                        Surface(onClick = {
                            if (number.isNotBlank()) {
                                val uri = Uri.parse("tel:${Uri.encode(number)}")
                                val canCall = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                                context.startActivity(Intent(if (canCall) Intent.ACTION_CALL else Intent.ACTION_DIAL, uri))
                            }
                        }, shape = CircleShape, color = Color(0xFF27C982), shadowElevation = 10.dp) {
                            Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) { Icon(Icons.Default.Call, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
                        }
                        IconButton(onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }) { Icon(Icons.Default.Backspace, null, tint = muted) }
                    }
                }
                "Contacts" -> PhoneEntryList(contacts, fg, muted) { number = it; tab = "Keypad" }
                else -> PhoneEntryList(recents, fg, muted) { number = it; tab = "Keypad" }
            }
            Spacer(Modifier.weight(1f))
            Text("LIQUID GLASS • ANDROID", color = muted, fontSize = 9.sp, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 12.dp))
        }
        if (activeCall != null) {
            val call = activeCall!!
            val incoming = call.state == Call.STATE_RINGING
            AlertDialog(
                onDismissRequest = {},
                title = { Text(if (incoming) "Incoming call" else "Call") },
                text = { Text(call.details?.handle?.schemeSpecificPart ?: "Unknown number") },
                confirmButton = {
                    if (incoming) TextButton(onClick = { answerActiveCall(call) }) { Text("Answer") }
                },
                dismissButton = { TextButton(onClick = { endActiveCall(call) }) { Text("End call") } }
            )
        }
    }
}

private const val Q_VERSION = 29

@Composable
private fun PhoneEntryList(entries: List<PhoneEntry>, fg: Color, muted: Color, onSelect: (String) -> Unit) {
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.7f), contentAlignment = Alignment.Center) { Text("No entries to show", color = muted) }
    } else {
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.7f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(entries) { entry ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .09f)).border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(18.dp)).clickable { onSelect(entry.number) }.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.title, color = fg, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(entry.number, color = muted, fontSize = 12.sp)
                }
            }
        }
    }
}

private fun loadContacts(context: android.content.Context): List<PhoneEntry> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val out = mutableListOf<PhoneEntry>()
    context.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")?.use {
        while (it.moveToNext() && out.size < 300) out.add(PhoneEntry(it.getString(0) ?: "Unknown", it.getString(1) ?: ""))
    }
    return out
}

private fun loadRecents(context: android.content.Context): List<PhoneEntry> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return emptyList()
    val out = mutableListOf<PhoneEntry>()
    context.contentResolver.query(CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER), null, null, CallLog.Calls.DATE + " DESC")?.use {
        while (it.moveToNext() && out.size < 100) out.add(PhoneEntry(it.getString(0) ?: "Unknown", it.getString(1) ?: ""))
    }
    return out
}
