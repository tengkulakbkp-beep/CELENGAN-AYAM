
package com.celenganayam.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Blue = Color(0xFF1E56A0)
private val Orange = Color(0xFFF97316)
private val Bg = Color(0xFFF4F7FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CelenganApp(this) }
    }
}

data class Transaction(
    val type: String,
    val amount: Long,
    val date: String
)

class SavingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(
        "celengan_ayam_data_v1", Context.MODE_PRIVATE
    )

    var pin: String
        get() = prefs.getString("pin", "") ?: ""
        set(v) { prefs.edit().putString("pin", v).apply() }

    var name: String
        get() = prefs.getString("name", "Penabung") ?: "Penabung"
        set(v) { prefs.edit().putString("name", v).apply() }

    var targetTitle: String
        get() = prefs.getString("targetTitle", "Tabungan Impian") ?: "Tabungan Impian"
        set(v) { prefs.edit().putString("targetTitle", v).apply() }

    var target: Long
        get() = prefs.getLong("target", 1000000L)
        set(v) { prefs.edit().putLong("target", v).apply() }

    var balance: Long
        get() = prefs.getLong("balance", 0L)
        set(v) { prefs.edit().putLong("balance", v).apply() }

    fun history(): List<Transaction> {
        val array = JSONArray(prefs.getString("history", "[]"))
        return (0 until array.length()).map {
            val item = array.getJSONObject(it)
            Transaction(
                item.getString("type"),
                item.getLong("amount"),
                item.getString("date")
            )
        }
    }

    fun add(type: String, amount: Long) {
        val old = history()
        val array = JSONArray()
        array.put(JSONObject().apply {
            put("type", type)
            put("amount", amount)
            put("date", SimpleDateFormat(
                "dd MMM yyyy, HH:mm", Locale("id", "ID")
            ).format(Date()))
        })
        old.forEach {
            array.put(JSONObject().apply {
                put("type", it.type)
                put("amount", it.amount)
                put("date", it.date)
            })
        }
        prefs.edit().putString("history", array.toString()).apply()
    }
}

private fun rupiah(value: Long): String =
    "Rp " + NumberFormat.getNumberInstance(
        Locale("id", "ID")
    ).format(value)

@Composable
fun CelenganApp(context: Context) {
    val store = remember { SavingsStore(context) }
    var pin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var pinStep by remember { mutableStateOf("create") }
    var loggedIn by remember { mutableStateOf(false) }
    var profile by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(store.targetTitle) }
    var username by remember { mutableStateOf(store.name) }
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    fun update() { refresh++ }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Blue,
            secondary = Orange,
            background = Bg
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Bg
        ) {
            if (!loggedIn) {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.mipmap.ic_launcher),
                        contentDescription = "Logo CELENGAN AYAM",
                        modifier = Modifier.size(104.dp)
                    )
                    Text(
                        "CELENGAN AYAM",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        color = Blue
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (store.pin.isEmpty())
                            "Buat PIN 6 Digit"
                        else "Masukkan PIN 6 Digit"
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "● ".repeat(pin.length) +
                            "○ ".repeat(6 - pin.length),
                        fontSize = 24.sp,
                        color = Orange
                    )
                    if (message.isNotEmpty()) Text(
                        message, color = Color.Red
                    )
                    Spacer(Modifier.height(20.dp))
                    for (row in 0..2) {
                        Row(horizontalArrangement =
                            Arrangement.spacedBy(15.dp)) {
                            for (col in 1..3) {
                                val digit = row * 3 + col
                                KeyButton(digit.toString()) {
                                    if (pin.length < 6) {
                                        pin += digit.toString()
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                    Row(horizontalArrangement =
                        Arrangement.spacedBy(15.dp)) {
                        Spacer(Modifier.size(65.dp))
                        KeyButton("0") {
                            if (pin.length < 6) pin += "0"
                        }
                        KeyButton("⌫") {
                            pin = pin.dropLast(1)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = {
                        if (pin.length != 6) {
                            message = "PIN harus 6 digit"
                        } else if (store.pin.isEmpty()) {
                            if (pinStep == "create") {
                                firstPin = pin
                                pin = ""
                                pinStep = "confirm"
                                message = "Ulangi PIN baru"
                            } else if (pin == firstPin) {
                                store.pin = pin
                                loggedIn = true
                                message = ""
                            } else {
                                pin = ""
                                firstPin = ""
                                pinStep = "create"
                                message = "PIN tidak cocok"
                            }
                        } else if (pin == store.pin) {
                            loggedIn = true
                            message = ""
                        } else {
                            pin = ""
                            message = "PIN salah"
                        }
                    }) {
                        Text("Lanjutkan")
                    }
                }
            } else if (profile) {
                Column(Modifier.fillMaxSize().padding(20.dp)) {
                    TextButton(onClick = {
                        profile = false
                    }) { Text("← Kembali") }
                    Text("PENGATURAN PROFIL",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Blue)
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        username, { username = it },
                        label = { Text("Nama pengguna") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = {
                        if (username.isNotBlank()) {
                            store.name = username.trim()
                            update()
                        }
                    }) { Text("Simpan Nama") }
                    Spacer(Modifier.height(20.dp))
                    Text("Ganti PIN 6 Digit",
                        fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        oldPin, { oldPin = it },
                        label = { Text("PIN lama") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                    OutlinedTextField(
                        newPin, { newPin = it },
                        label = { Text("PIN baru") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        )
                    )
                    Button(onClick = {
                        if (oldPin == store.pin &&
                            newPin.matches(Regex("\\d{6}"))) {
                            store.pin = newPin
                            oldPin = ""
                            newPin = ""
                            message = "PIN berhasil diganti"
                        } else {
                            message = "PIN lama atau PIN baru salah"
                        }
                    }) { Text("Perbarui PIN") }
                    Text(message, color = Blue)
                    Spacer(Modifier.height(16.dp))
                    Text("RIWAYAT HARIAN",
                        fontWeight = FontWeight.Bold,
                        color = Blue)
                    LazyColumn(Modifier.weight(1f)) {
                        items(store.history()) { item ->
                            Card(
                                Modifier.fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(item.type.uppercase(),
                                        fontWeight = FontWeight.Bold)
                                    Text(item.date)
                                    Text(rupiah(item.amount))
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            loggedIn = false
                            profile = false
                            pin = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Red
                        )
                    ) { Text("Log Out") }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().padding(20.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.mipmap.ic_launcher),
                                contentDescription = "Logo CELENGAN AYAM",
                                modifier = Modifier.size(42.dp)
                            )
                            Column {
                                Text("CELENGAN AYAM",
                                    color = Blue,
                                    fontWeight = FontWeight.Bold)
                                Text("Halo, ${store.name}",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(onClick = {
                            profile = true
                        }) { Text("Profil") }
                    }
                    Spacer(Modifier.height(25.dp))
                    Card(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Column(Modifier.padding(20.dp)) {
                            Text("TARGET TABUNGAN",
                                color = Blue,
                                fontWeight = FontWeight.Bold)
                            Text(store.targetTitle,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold)
                            Text("Target: ${rupiah(store.target)}")
                            Spacer(Modifier.height(20.dp))
                            Text("SALDO TERKUMPUL")
                            Text(rupiah(store.balance),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (store.balance >= store.target)
                                    Color(0xFF16A34A) else Orange)
                            val progress =
                                (store.balance.toFloat() /
                                    store.target.coerceAtLeast(1))
                                    .coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                color = Orange
                            )
                            Text(
                                if (store.balance >= store.target)
                                    "Target tercapai!"
                                else "Kurang ${rupiah(store.target - store.balance)}"
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = {
                            dialog = "nabung"
                            amount = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("+ NABUNG (MIN. Rp5.000)") }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            dialog = "tarik"
                            amount = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Blue
                        )
                    ) { Text("- TARIK SALDO") }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { dialog = "libur" },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Red
                        )
                    ) { Text("LIBUR MENABUNG") }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            dialog = "target"
                            title = store.targetTitle
                            amount = store.target.toString()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("UBAH TARGET") }
                }
            }

            if (dialog.isNotEmpty()) {
                AlertDialog(
                    onDismissRequest = { dialog = "" },
                    title = {
                        Text(when (dialog) {
                            "nabung" -> "Nabung Hari Ini"
                            "tarik" -> "Tarik Saldo"
                            "libur" -> "Libur Menabung"
                            else -> "Atur Target Tabungan"
                        })
                    },
                    text = {
                        Column {
                            if (dialog == "target") {
                                OutlinedTextField(
                                    title, { title = it },
                                    label = { Text("Nama target") }
                                )
                            }
                            if (dialog != "libur") {
                                OutlinedTextField(
                                    amount, { amount = it },
                                    label = { Text("Nominal Rupiah") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number
                                    )
                                )
                            }
                            if (dialog == "tarik") {
                                Text("Saldo: ${rupiah(store.balance)}")
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val value = amount.toLongOrNull() ?: 0L
                            when (dialog) {
                                "nabung" -> {
                                    if (value >= 5000) {
                                        store.balance += value
                                        store.add("Nabung", value)
                                        update()
                                        dialog = ""
                                    } else message = "Minimal Rp5.000"
                                }
                                "tarik" -> {
                                    if (value > 0 &&
                                        value <= store.balance) {
                                        store.balance -= value
                                        store.add("Tarik Saldo", value)
                                        update()
                                        dialog = ""
                                    } else message =
                                        "Nominal penarikan tidak valid"
                                }
                                "libur" -> {
                                    store.add("Libur Menabung", 0)
                                    update()
                                    dialog = ""
                                }
                                "target" -> {
                                    if (title.isNotBlank() && value >= 5000) {
                                        store.targetTitle = title.trim()
                                        store.target = value
                                        update()
                                        dialog = ""
                                    } else message =
                                        "Target minimal Rp5.000"
                                }
                            }
                        }) { Text("Simpan") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            dialog = ""
                        }) { Text("Batal") }
                    }
                )
            }
        }
    }
}

@Composable
fun KeyButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(65.dp),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Blue
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(label, fontSize = 20.sp)
    }
}
