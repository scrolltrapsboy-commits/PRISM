package com.prism.companion.ui

import android.content.Intent
import android.net.Uri
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.prism.companion.designsystem.*
import com.prism.companion.navigation.Nav

@Composable
fun PhoneCallingScreen(nav: Nav) {
    val context = LocalContext.current
    val c = Prism.colors
    var number by remember { mutableStateOf("") }
    var selectedContact by remember { mutableStateOf("No contact selected") }
    var status by remember { mutableStateOf("Use the phone's Bluetooth settings to pair the watch's separate calling connection.") }

    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri: Uri? = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val name = cursor.getString(0).orEmpty()
                        val phone = cursor.getString(1).orEmpty()
                        selectedContact = name.ifBlank { "Selected contact" }
                        number = phone
                    }
                }
            }.onFailure { status = "Could not read the selected contact: ${it.message}" }
        }
    }

    PrismScreen("Phone & Calling", nav, subtitle = "Phone dialer · contacts · Bluetooth calling") {
        GlassCard {
            PText("Bluetooth calling connection", PrismType.TitleMd)
            PText("Ultima Prism uses a separate Classic Bluetooth Hands-Free (HFP) connection for call audio. The PRISM BLE data connection alone cannot carry microphone or speaker audio.", PrismType.BodyMd, c.onSurfaceVariant)
            PrismButton("Open Bluetooth settings", {
                runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
                    .onFailure { status = "Could not open Bluetooth settings." }
            }, icon = PIcon.Bluetooth)
            PText("In Bluetooth settings, pair the secondary device named ULTIMAPRISM_XXXX (the suffix may differ). Accept call-audio and contact-sharing prompts if Android displays them.", PrismType.LabelSm, c.onSurfaceVariant)
        }
        SectionLabel("Dial a number")
        GlassCard {
            PText(selectedContact, PrismType.LabelMd, c.onSurfaceVariant)
            PrismTextField(number, { number = it.filter { ch -> ch.isDigit() || ch == '+' || ch == '*' || ch == '#' }.take(24) }, "Enter phone number")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
                PrismButton("Choose contact", {
                    runCatching {
                        contactPicker.launch(Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI))
                    }.onFailure { status = "No contacts app is available." }
                }, Modifier.weight(1f), kind = ButtonKind.Secondary)
                PrismButton("Open dialer", {
                    if (number.isBlank()) status = "Enter a phone number or choose a contact first."
                    else runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}"))) }
                        .onFailure { status = "Could not open the phone dialer." }
                }, Modifier.weight(1f), icon = PIcon.Call, enabled = number.isNotBlank())
            }
            PrismButton("Open phone call history", {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, CallLog.Calls.CONTENT_URI)) }
                    .onFailure { status = "Your phone does not expose a call-history screen to other apps." }
            }, kind = ButtonKind.Secondary)
        }
        GlassCard {
            PText("Calling status", PrismType.TitleMd)
            PText(status, PrismType.BodyMd, c.onSurfaceVariant)
            PText("PRISM can open the phone dialer and guide HFP pairing. Watch-side dial pad, synced contacts, call history and two-way call audio require the watch's documented HFP/proprietary command integration; those operations are not reported as working until verified on the physical watch.", PrismType.LabelSm, c.onSurfaceVariant)
        }
    }
}
