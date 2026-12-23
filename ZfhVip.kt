package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*
import org.json.*
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

val ZFH_VIP_NUMBERS = setOf("7741871014", "7038335505")

val ZFH_FEATS = listOf(
    Triple("calc", "🧮 Calculator", 100),
    Triple("search", "🔍 Search", 100),
    Triple("bill", "📊 Hisab (Bill & PDF)", 100),
    Triple("exp", "🪵 Expense & Profit", 100),
    Triple("kar", "👷 Karigar Ledger", 100),
    Triple("mon", "📈 Monthly Report", 100),
    Triple("dm", "🌙 Dark Mode", 100),
    Triple("backup", "☁️ Cloud Backup", 200)
)

fun MainActivity.httpGet(u: String): String {
    val c = (URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 8000; readTimeout = 8000 }
    return try { c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
}

fun MainActivity.myPhone() = prefs.getString("user_phone", "") ?: ""
fun MainActivity.isVipUser() = myPhone() in ZFH_VIP_NUMBERS || getUnlockedSet().contains("all")
fun MainActivity.isAdminVip() = myPhone() in ZFH_VIP_NUMBERS
fun MainActivity.getPts() = prefs.getInt("zfh_pts", 0)
fun MainActivity.setPts(p: Int) { prefs.edit().putInt("zfh_pts", p.coerceAtLeast(0)).apply(); syncRewards() }

fun MainActivity.getUnlockedSet(): MutableSet<String> {
    val raw = prefs.getString("zfh_unlocked", "") ?: ""
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
}

fun MainActivity.addUnlocked(keys: List<String>) {
    val s = getUnlockedSet(); s.addAll(keys)
    prefs.edit().putString("zfh_unlocked", s.joinToString(",")).apply()
    syncRewards()
}

fun MainActivity.isFeatOpen(k: String) = isVipUser() || getUnlockedSet().contains(k)

fun MainActivity.syncRewards() {
    val ph = myPhone(); if (ph.length != 10) return
    val pts = getPts(); val ul = prefs.getString("zfh_unlocked", "") ?: ""
    Thread {
        try {
            httpPut("$FB_URL/rewards/$ph.json", JSONObject().apply { put("pts", pts); put("unlocked", ul) }.toString())
        } catch (_: Exception) {}
    }.start()
}

fun MainActivity.pullRewards(done: () -> Unit = {}) {
    val ph = myPhone(); if (ph.length != 10) { done(); return }
    Thread {
        try {
            val txt = httpGet("$FB_URL/rewards/$ph.json")
            if (txt != "null" && txt.trim().startsWith("{")) {
                val o = JSONObject(txt)
                val fbPts = o.optInt("pts", 0)
                val fbUl = o.optString("unlocked", "").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val merged = getUnlockedSet().apply { addAll(fbUl) }
                prefs.edit().putInt("zfh_pts", maxOf(getPts(), fbPts)).putString("zfh_unlocked", merged.joinToString(",")).apply()
            }
            val refTxt = httpGet("$FB_URL/referrals/$ph/pending.json")
            if (refTxt != "null" && refTxt.trim().toIntOrNull() != null) {
                val bonus = refTxt.trim().toInt()
                if (bonus > 0) {
                    val np = getPts() + bonus
                    prefs.edit().putInt("zfh_pts", np).apply()
                    httpPut("$FB_URL/referrals/$ph/pending.json", "0")
                    httpPut("$FB_URL/rewards/$ph.json", JSONObject().apply { put("pts", np); put("unlocked", prefs.getString("zfh_unlocked", "") ?: "") }.toString())
                    runOnUiThread { toast("🎉 Referral Bonus: +$bonus Points मिले!") }
                }
            }
        } catch (_: Exception) {}
        runOnUiThread { done() }
    }.start()
}

fun MainActivity.checkDailyBonus() {
    val ph = myPhone(); if (ph.length != 10 || isVipUser()) return
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    if (prefs.getString("last_daily_dt", "") == today) return
    prefs.edit().putString("last_daily_dt", today).putInt("zfh_pts", getPts() + 10).apply()
    syncRewards()
    toast("🎁 Daily Bonus: +10 Points! (Total: ${getPts()} pts)")
}

fun MainActivity.shareReferral() {
    val ph = myPhone()
    val msg = "🔥 ZFH Ledger — Furniture Hisab App!\n\nमेरा Referral Code डालो: $ph\nऔर पाओ बोनस + आसान हिसाब!\n\nDownload: https://github.com/za3728039-dot/-Furniturehisab/releases/latest/download/ZFH-Ledger.apk"
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }, "Share & Earn 100 pts"))
}

fun MainActivity.showRefEnterDialog() {
    if (prefs.getBoolean("ref_claimed", false)) { toast("Referral पहले ही लग चुका है!"); return }
    val ed = EditText(this).apply { hint = "दोस्त का 10-digit नंबर (Code)"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; setPadding(36, 28, 36, 28) }
    AlertDialog.Builder(this).setTitle("👥 Friend Referral Code").setView(ed)
        .setPositiveButton("Apply") { _, _ ->
            val code = ed.text.toString().filter { it.isDigit() }.takeLast(10)
            if (code.length != 10 || code == myPhone()) { toast("सही दोस्त का 10-digit नंबर डालें!"); return@setPositiveButton }
            Thread {
                try {
                    val curTxt = try { httpGet("$FB_URL/referrals/$code/pending.json") } catch (_: Exception) { "0" }
                    val cur = curTxt.trim().toIntOrNull() ?: 0
                    httpPut("$FB_URL/referrals/$code/pending.json", (cur + 100).toString())
                    prefs.edit().putBoolean("ref_claimed", true).apply()
                    runOnUiThread { setPts(getPts() + 100); toast("🎉 +100 pts आपको और आपके दोस्त को मिल गए!"); renderTab() }
                } catch (_: Exception) { runOnUiThread { toast("❌ Internet चेक करें!") } }
            }.start()
        }.setNegativeButton("Cancel", null).show()
}

fun MainActivity.showRedeemVoucher() {
    val ed = EditText(this).apply { hint = "जैसे: ZFH-84K2"; setPadding(36, 28, 36, 28) }
    AlertDialog.Builder(this).setTitle("🎟️ Redeem VIP Voucher").setMessage("अपना 1-Time Voucher Code डालें:").setView(ed)
        .setPositiveButton("Redeem") { _, _ ->
            val code = ed.text.toString().trim().uppercase()
            if (code.length < 4) { toast("सही कोड डालें!"); return@setPositiveButton }
            toast("Checking...")
            Thread {
                try {
                    val txt = httpGet("$FB_URL/vouchers/$code.json")
                    if (txt == "null" || !txt.trim().startsWith("{")) {
                        runOnUiThread { toast("❌ गलत या पुराना Voucher Code!") }; return@Thread
                    }
                    val o = JSONObject(txt)
                    if (o.optBoolean("used", false)) {
                        runOnUiThread { toast("❌ ये कोड पहले ही यूज़ हो चुका है!") }; return@Thread
                    }
                    val arr = o.optJSONArray("features") ?: JSONArray()
                    val keys = (0 until arr.length()).map { arr.getString(it) }
                    o.put("used", true).put("usedBy", myPhone())
                    httpPut("$FB_URL/vouchers/$code.json", o.toString())
                    runOnUiThread {
                        addUnlocked(keys)
                        val lbl = if ("all" in keys) "ALL VIP Features" else "${keys.size} Features"
                        toast("🎉 Voucher Success! $lbl अनलॉक हो गए!")
                        buildUI()
                    }
                } catch (_: Exception) { runOnUiThread { toast("❌ Internet चेक करें!") } }
            }.start()
        }.setNegativeButton("Cancel", null).show()
}

fun MainActivity.showCreateVoucher() {
    if (!isAdminVip()) { toast("Only VIP Admin can generate vouchers"); return }
    val allOpts = listOf("all" to "⭐ ALL FEATURES (Full VIP)") + ZFH_FEATS.map { it.first to it.second }
    val checked = BooleanArray(allOpts.size)
    AlertDialog.Builder(this).setTitle("🔑 Create VIP Voucher")
        .setMultiChoiceItems(allOpts.map { it.second }.toTypedArray(), checked) { _, i, b -> checked[i] = b }
        .setPositiveButton("Generate Code") { _, _ ->
            val sel = allOpts.filterIndexed { i, _ -> checked[i] }.map { it.first }
            if (sel.isEmpty()) { toast("कम से कम 1 फीचर चुनें!"); return@setPositiveButton }
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val code = "ZFH-" + (1..4).map { chars.random() }.joinToString("")
            val finalSel = if ("all" in sel) listOf("all") else sel
            val obj = JSONObject().apply {
                put("features", JSONArray(finalSel))
                put("used", false)
                put("by", myPhone())
                put("date", SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date()))
            }
            Thread {
                try {
                    httpPut("$FB_URL/vouchers/$code.json", obj.toString())
                    runOnUiThread {
                        val names = allOpts.filter { it.first in finalSel }.joinToString(", ") { it.second }
                        AlertDialog.Builder(this).setTitle("✅ Voucher Ready: $code")
                            .setMessage("Unlocks: $names\n\n(1-Time Code — एक बार यूज़ होते ही बंद हो जाएगा)")
                            .setPositiveButton("Copy") { _, _ ->
                                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("voucher", code))
                                toast("📋 Code Copied: $code")
                            }
                            .setNeutralButton("WhatsApp Share") { _, _ ->
                                val msg = "🎁 ZFH Ledger VIP Voucher!\n\nCode: $code\nUnlocks: $names\n\nProfile → 🎟️ Redeem Voucher में ये कोड डालें!"
                                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }, "Share Voucher"))
                            }
                            .setNegativeButton("Close", null).show()
                    }
                } catch (_: Exception) { runOnUiThread { toast("❌ Internet चेक करें!") } }
            }.start()
        }.setNegativeButton("Cancel", null).show()
}

fun MainActivity.showUnlockStore() {
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 12) }
    box.addView(TextView(this).apply { text = "🏆 आपके Points: ${getPts()} pts\n(Daily +10 pts | 1 Referral = +100 pts)"; textSize = 14f; setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, 14) })
    val dlg = AlertDialog.Builder(this).setTitle("🔓 Feature Unlock Store").setView(ScrollView(this).apply { addView(box) }).setNegativeButton("Close", null).create()
    ZFH_FEATS.forEach { (k, name, cost) ->
        val open = isFeatOpen(k)
        val lbl = if (open) "✅ $name (Unlocked)" else "🔒 $name — $cost pts"
        box.addView(pillBtn(lbl, if (open) C_GREEN else C_DARK) {
            if (open) { toast("$name पहले से खुला है!"); return@pillBtn }
            if (getPts() < cost) { toast("❌ कम से कम $cost pts चाहिए! (अभी ${getPts()} pts हैं)"); return@pillBtn }
            setPts(getPts() - cost); addUnlocked(listOf(k))
            toast("🎉 $name अनलॉक हो गया!"); dlg.dismiss(); buildUI()
        })
    }
    dlg.show()
}

fun MainActivity.showLockedFeature(key: String, name: String, cost: Int = 100) {
    val sc = ScrollView(this)
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(36, 80, 36, 40) }
    box.addView(cardBox(C_DARK).apply {
        addView(TextView(context).apply { text = "🔒 $name"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER })
        addView(TextView(context).apply { text = "इस फीचर को खोलने के लिए $cost Points चाहिए।\nआपके Points: ${getPts()} pts\n(Daily +10 pts | 1 Share = +100 pts)"; textSize = 14f; setTextColor(Color.WHITE); gravity = Gravity.CENTER; setPadding(0, 14, 0, 20) })
        addView(pillBtn("🔓 Unlock ($cost pts)", C_GREEN) {
            if (getPts() < cost) toast("❌ और ${cost - getPts()} pts चाहिए!")
            else { setPts(getPts() - cost); addUnlocked(listOf(key)); toast("🎉 $name अनलॉक हो गया!"); buildUI() }
        })
        addView(pillBtn("🎟️ Redeem VIP Voucher", C_DARK) { showRedeemVoucher() })
        addView(pillBtn("👥 Share App (+100 pts)", Color.DKGRAY) { shareReferral() })
    })
    sc.addView(box); contentFrame.addView(sc)
}
