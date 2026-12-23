package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import org.json.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.regCloud() {
    val ph = prefs.getString("user_phone", "") ?: return
    if (ph.length != 10) return
    Thread {
        try {
            httpPut("$FB_URL/users/$ph.json", JSONObject().apply {
                put("name", prefs.getString("user_name", ""))
                put("phone", ph)
                put("pin", prefs.getString("user_pin", ""))
                put("sec", prefs.getString("user_sec", ""))
                put("shop", prefs.getString("user_shop", ""))
                put("lang", prefs.getString("lang", "hi"))
                put("lastSeen", SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date()))
            }.toString())
        } catch (_: Exception) {}
    }.start()
    checkDailyBonus()
    pullRewards()
    startAutoBackup()
}

fun MainActivity.startAutoBackup() {
    if (!isFeatOpen("backup")) return
    val last = prefs.getLong("last_cloud_ts", 0L)
    if (System.currentTimeMillis() - last >= 3600000L) syncCloud(false)
    val h = Handler(Looper.getMainLooper())
    h.postDelayed(object : Runnable {
        override fun run() {
            if ((prefs.getString("user_phone", "") ?: "").length == 10 && isFeatOpen("backup")) syncCloud(false)
            h.postDelayed(this, 3600000L)
        }
    }, 3600000L)
}

fun MainActivity.syncCloud(manual: Boolean = false) {
    val ph = prefs.getString("user_phone", "") ?: return
    if (ph.length != 10) return
    if (!isFeatOpen("backup")) { if (manual) toast("🔒 Cloud Backup के लिए 200 pts या VIP Voucher चाहिए!"); return }
    if (manual) toast("☁️ Cloud Backup हो रहा है...")
    Thread {
        var ok = false
        try {
            val items = getArr("items")
            val data = JSONObject().apply {
                put("pin", prefs.getString("user_pin", ""))
                put("sec", prefs.getString("user_sec", ""))
                put("items", items)
                put("payments", getArr("payments"))
                put("expenses", getArr("expenses"))
                put("karigars", getArr("karigars"))
                put("trash", getArr("trash"))
            }
            httpPut("$FB_URL/data/$ph.json", data.toString())
            val now = System.currentTimeMillis()
            val lbl = SimpleDateFormat("dd/MM hh:mm a", Locale.getDefault()).format(Date(now))
            prefs.edit().putLong("last_cloud_ts", now).putString("last_cloud_str", lbl).apply()
            ok = true
        } catch (_: Exception) {}
        if (manual) runOnUiThread {
            if (ok) toast("✅ Cloud Backup Saved! (${getArr("items").length()} items)")
            else toast("❌ Internet चेक करें, Backup नहीं हो पाया")
        }
    }.start()
}

fun MainActivity.recoverCloud(ph: String, pin: String, done: (Boolean) -> Unit) {
    Thread {
        var ok = true
        try {
            var txt = ""
            try {
                val c = (URL("$FB_URL/data/$ph.json").openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
                txt = c.inputStream.bufferedReader().readText(); c.disconnect()
            } catch (_: Exception) {}
            if (txt == "null" || !txt.trim().startsWith("{")) {
                try {
                    val c2 = (URL("$FB_URL/$ph.json").openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
                    val t2 = c2.inputStream.bufferedReader().readText(); c2.disconnect()
                    if (t2.trim().startsWith("{")) txt = t2
                } catch (_: Exception) {}
            }
            if (txt != "null" && txt.trim().startsWith("{")) {
                val o = JSONObject(txt)
                val savedPin = o.optString("pin", "")
                if (savedPin.isNotEmpty() && savedPin != pin) {
                    ok = false
                    runOnUiThread { toast("❌ Wrong PIN for this number!") }
                } else {
                    val ed = prefs.edit()
                    listOf("items", "payments", "expenses", "karigars", "trash").forEach {
                        if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString())
                    }
                    if (o.optString("sec", "").isNotEmpty()) ed.putString("user_sec", o.optString("sec"))
                    ed.apply()
                }
            }
        } catch (_: Exception) {}
        runOnUiThread { done(ok) }
    }.start()
}

fun MainActivity.resetPinCloud(ph: String, sec: String, newPin: String, done: (Boolean) -> Unit) {
    Thread {
        var ok = false
        try {
            val txt = httpGet("$FB_URL/data/$ph.json")
            if (txt != "null" && txt.trim().startsWith("{")) {
                val o = JSONObject(txt)
                val savedSec = o.optString("sec", "").trim()
                if (savedSec.isNotEmpty() && savedSec.equals(sec.trim(), ignoreCase = true)) {
                    o.put("pin", newPin)
                    httpPut("$FB_URL/data/$ph.json", o.toString())
                    try { httpPut("$FB_URL/users/$ph/pin.json", "\"$newPin\"") } catch (_: Exception) {}
                    ok = true
                }
            }
        } catch (_: Exception) {}
        runOnUiThread { done(ok) }
    }.start()
}

fun MainActivity.httpPut(u: String, b: String) {
    val c = (URL(u).openConnection() as HttpURLConnection).apply {
        requestMethod = "PUT"; setRequestProperty("Content-Type", "application/json"); doOutput = true; connectTimeout = 15000; readTimeout = 15000
    }
    c.outputStream.use { it.write(b.toByteArray()) }; c.responseCode; c.disconnect()
}

fun MainActivity.renderProfile() {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 24, 28, 24) }; sc.addView(box)
    box.addView(pillBtn("🎟️ Redeem VIP Voucher Code", if (isDark()) C_DARK else C_GREEN) { showRedeemVoucher() })
    if (isAdminVip()) box.addView(pillBtn("🔑 Create VIP Voucher (Tick-Mark)", C_DARK) { showCreateVoucher() })
    box.addView(cardBox(C_DARK).apply {
        val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val dp = prefs.getString("user_dp", "") ?: ""; if (dp.isNotEmpty()) r.addView(ImageView(context).apply { layoutParams = LinearLayout.LayoutParams(120, 120).apply { rightMargin = 20 }; scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(dp)?.let { setImageBitmap(it) } })
        val badge = if (isVipUser()) "⭐ VIP UNLOCKED" else "🏆 ${getPts()} pts | Daily +10"
        val bkTxt = if (isFeatOpen("backup")) "☁️ Auto Backup (1hr): ${prefs.getString("last_cloud_str", "Pending")}" else "🔒 Cloud Backup (200 pts)"
        r.addView(TextView(context).apply { text = "${prefs.getString("user_name", "")}\n📞 ${prefs.getString("user_phone", "")}\n🏪 ${prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" }}\n$badge\nApp v$APP_VER\n$bkTxt"; textSize = 14.5f; setTextColor(Color.WHITE) }); addView(r)
    })
    if (!isVipUser()) {
        box.addView(pillBtn("🔓 Feature Unlock Store (${getPts()} pts)", C_GREEN) { showUnlockStore() })
        box.addView(pillBtn("👥 Share App (+100 pts per friend)", C_DARK) { shareReferral() })
        if (!prefs.getBoolean("ref_claimed", false)) box.addView(pillBtn("🎁 Enter Friend Referral Code (+100 pts)", Color.DKGRAY) { showRefEnterDialog() })
    }
    box.addView(pillBtn(if (isFeatOpen("backup")) "☁️ Cloud Backup Now" else "🔒 Unlock Cloud Backup (200 pts)", if (isFeatOpen("backup")) C_GREEN else Color.DKGRAY) {
        if (isFeatOpen("backup")) syncCloud(true) else showUnlockStore()
    })
    box.addView(pillBtn("🌐 ${t("lang")}", C_DARK) { pickLang { buildUI() } })
    box.addView(pillBtn(if (isFeatOpen("dm")) "🌙 ${t("dm")}: ${if (isDark()) "ON" else "OFF"}" else "🔒 Dark Mode (100 pts)", Color.DKGRAY) {
        if (isFeatOpen("dm")) { prefs.edit().putBoolean("dark_mode", !isDark()).apply(); buildUI() } else showUnlockStore()
    })
    box.addView(pillBtn("🔒 ${t("lock")}: ${if (prefs.getBoolean("lock_on", false)) "ON" else "OFF"}", Color.DKGRAY) { prefs.edit().putBoolean("lock_on", !prefs.getBoolean("lock_on", false)).apply(); renderTab() })
    box.addView(pillBtn("🗑️ ${t("tr")} (${getArr("trash").length()})", Color.DKGRAY) { showTrash() })
    box.addView(pillBtn("💾 ${t("bk")}", C_DARK) { expL.launch("ZFH_Backup.json") })
    box.addView(pillBtn("📥 ${t("rs")}", C_DARK) { impL.launch(arrayOf("application/json", "*/*")) })
    box.addView(pillBtn("🔄 ${t("upd")}", C_GREEN) { checkUpdate(true) })
    box.addView(pillBtn("🚪 ${t("out")}", C_RED) { prefs.edit().remove("user_phone").apply(); showReg() })
    box.addView(TextView(this).apply { text = "Made by Mohammad Zubair Ansari"; textSize = 12f; setTextColor(Color.GRAY); gravity = Gravity.CENTER; setPadding(0, 24, 0, 12) })
    contentFrame.addView(sc)
}

fun MainActivity.showTrash() {
    val tr = getArr("trash"); if (tr.length() == 0) { toast("Trash empty"); return }
    val names = Array(tr.length()) { i -> val o = tr.getJSONObject(i); "${o.optString("model").ifEmpty { "Item" }} (₹${o.optInt("amount")})" }
    AlertDialog.Builder(this).setTitle("🗑️ Trash (Restore)").setItems(names) { _, w ->
        val items = getArr("items"); items.put(tr.getJSONObject(w)); tr.remove(w)
        prefs.edit().putString("items", items.toString()).putString("trash", tr.toString()).apply()
        toast("✅ Item Restored!"); renderTab()
    }.setNeutralButton("Empty Trash") { _, _ ->
        prefs.edit().putString("trash", "[]").apply(); toast("Trash cleared"); renderTab()
    }.setNegativeButton("Close", null).show()
}

fun MainActivity.startVoice(cb: (String) -> Unit) {
    voiceCb = cb
    try {
        vocL.launch(Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        })
    } catch (_: Exception) { toast("Voice not available") }
}

fun MainActivity.showZoom(phs: List<String>, start: Int = 0) {
    if (phs.isEmpty()) return
    var idx = start.coerceIn(0, phs.lastIndex)
    val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
    val iv = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setBackgroundColor(Color.BLACK) }
    val showCur = { b64ToBmp(phs[idx])?.let { iv.setImageBitmap(it) } }
    showCur()
    iv.setOnClickListener { if (phs.size > 1 && idx < phs.lastIndex) { idx++; showCur() } else d.dismiss() }
    d.setContentView(iv); d.show()
}

@Suppress("DEPRECATION")
fun MainActivity.sharePhotos(txt: String, phs: List<String>) {
    val uris = ArrayList<Uri>()
    try {
        phs.forEachIndexed { i, b64 ->
            val b = b64ToBmp(b64) ?: return@forEachIndexed
            val p = MediaStore.Images.Media.insertImage(contentResolver, b, "zfh_${System.currentTimeMillis()}_$i", null)
            if (p != null) uris.add(Uri.parse(p))
        }
    } catch (_: Exception) {}
    val i = if (uris.isNotEmpty()) {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "image/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris); putExtra(Intent.EXTRA_TEXT, txt) }
    } else {
        Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, txt) }
    }
    try { startActivity(Intent.createChooser(i, "Share")) } catch (_: Exception) { toast("Share failed") }
}
