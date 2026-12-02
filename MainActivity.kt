package com.example.furniturehisab

import android.app.*
import android.content.*
import android.database.Cursor
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.text.*
import android.util.Base64
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.json.*
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    val APP_VER = 7
    val FB_URL = "https://zfh-ledger-default-rtdb.firebaseio.com"
    val BLOCK_URL = "https://raw.githubusercontent.com/za3728039-dot/-Furniturehisab/main/blocked.txt"
    val VER_URL = "https://raw.githubusercontent.com/za3728039-dot/-Furniturehisab/main/version.txt"
    val C_DARK = Color.parseColor("#0B4628")
    val C_GREEN = Color.parseColor("#0D6832")
    val C_GOLD = Color.parseColor("#FFD43B")
    val C_RED = Color.parseColor("#C62828")

    lateinit var prefs: SharedPreferences
    lateinit var rootLayout: LinearLayout
    lateinit var contentFrame: FrameLayout
    var currentTab = 0; var isAdding = false; var hisabSub = 0
    var selectedParty = "ALL"; var searchQuery = ""
    var hisabStartMs = 0L; var hisabEndMs = Long.MAX_VALUE
    var isUnlocked = false; var updOpen = false
    var calcExpr = ""; val calcHist = mutableListOf<String>()
    var photoCb: ((String) -> Unit)? = null; var voiceCb: ((String) -> Unit)? = null
    var editIdx = -1; val tempPhotos = mutableListOf<String>()

    fun isDark() = prefs.getBoolean("dark_mode", false)
    fun bgCol() = if (isDark()) Color.parseColor("#121212") else Color.parseColor("#F2F6F4")
    fun cardCol() = if (isDark()) Color.parseColor("#1E1E1E") else Color.WHITE
    fun txtCol() = if (isDark()) Color.WHITE else Color.BLACK
    fun subCol() = if (isDark()) Color.parseColor("#BBBBBB") else Color.DKGRAY

    val langs = listOf("en" to "English", "hi" to "हिंदी", "mr" to "मराठी", "gu" to "ગુજરાતી", "pa" to "ਪੰਜਾਬੀ", "bn" to "বাংলা", "ta" to "தமிழ்", "te" to "తెలుగు", "ur" to "اردو")
    val tr = mapOf(
        "en" to mapOf("home" to "Home", "search" to "Search", "calc" to "Calc", "hisab" to "Hisab", "profile" to "Profile", "items" to "Items", "bill" to "Bill", "mila" to "Received", "baki" to "Balance", "add_pay" to "+ Payment", "reset" to "Reset", "all" to "All Time", "save" to "Save", "login" to "Continue / Recover", "lang" to "Language", "lock" to "Lock", "bk" to "Export Backup", "rs" to "Restore Backup", "out" to "Logout", "ph" to "Add Photo", "af" to "+ Add Furniture"),
        "hi" to mapOf("home" to "होम", "search" to "खोजें", "calc" to "कैलकुलेटर", "hisab" to "हिसाब", "profile" to "प्रोफ़ाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिला", "baki" to "बाकी", "add_pay" to "+ पैसा मिला", "reset" to "नया हिसाब", "all" to "पूरा", "save" to "सेव करें", "login" to "लॉगिन / डेटा वापस लाएं", "lang" to "भाषा", "lock" to "स्क्रीन लॉक", "bk" to "बैकअप", "rs" to "रीस्टोर", "out" to "लॉगआउट", "ph" to "फोटो जोड़ें", "af" to "+ नया फर्नीचर जोड़ें"),
        "mr" to mapOf("home" to "होम", "search" to "शोधा", "calc" to "कॅल्क्युलेटर", "hisab" to "हिशोब", "profile" to "प्रोफाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिळाले", "baki" to "बाकी", "add_pay" to "+ पैसे मिळाले", "reset" to "नवीन", "all" to "संपूर्ण", "save" to "सेव्ह", "login" to "लॉगिन / डेटा परत", "lang" to "भाषा", "lock" to "लॉक", "bk" to "बॅकअप", "rs" to "रिस्टोअर", "out" to "लॉगआउट", "ph" to "फोटो", "af" to "+ नवीन फर्निचर"),
        "gu" to mapOf("home" to "હોમ", "search" to "શોધો", "calc" to "કેલ્ક્યુલેટર", "hisab" to "હિસાબ", "profile" to "પ્રોફાઇલ", "items" to "કામ", "bill" to "બિલ", "mila" to "મળ્યા", "baki" to "બાકી", "add_pay" to "+ પૈસા", "reset" to "નવું", "all" to "બધું", "save" to "સેવ", "login" to "લોગિન / રિકવર", "lang" to "ભાષા", "lock" to "લોક", "bk" to "બેકઅપ", "rs" to "રિસ્ટોર", "out" to "લોગઆઉટ", "ph" to "ફોટો", "af" to "+ ફર્નિચર ઉમેરો"),
        "pa" to mapOf("home" to "ਹੋਮ", "search" to "ਖੋਜੋ", "calc" to "ਕੈਲਕ", "hisab" to "ਹਿਸਾਬ", "profile" to "ਪ੍ਰੋਫਾਈਲ", "items" to "ਕੰਮ", "bill" to "ਬਿੱਲ", "mila" to "ਮਿਲੇ", "baki" to "ਬਾਕੀ", "add_pay" to "+ ਪੈਸੇ", "reset" to "ਨਵਾਂ", "all" to "ਸਾਰਾ", "save" to "ਸੇਵ", "login" to "ਲੌਗਇਨ / ਵਾਪਸ", "lang" to "ਭਾਸ਼ਾ", "lock" to "ਲੌਕ", "bk" to "ਬੈਕਅੱਪ", "rs" to "ਰੀਸਟੋਰ", "out" to "ਲੌਗਆਉਟ", "ph" to "ਫੋਟੋ", "af" to "+ ਫਰਨੀਚਰ ਜੋੜੋ"),
        "bn" to mapOf("home" to "হোম", "search" to "খুঁজুন", "calc" to "ক্যালক", "hisab" to "হিসাব", "profile" to "প্রোফাইল", "items" to "কাজ", "bill" to "বিল", "mila" to "জমা", "baki" to "বাকি", "add_pay" to "+ টাকা", "reset" to "নতুন", "all" to "সব", "save" to "সেভ", "login" to "লগইন / রিকভার", "lang" to "ভাষা", "lock" to "লক", "bk" to "ব্যাকআপ", "rs" to "রিস্টোর", "out" to "লগআউট", "ph" to "ছবি", "af" to "+ ফার্নিচার যোগ"),
        "ta" to mapOf("home" to "முகப்பு", "search" to "தேடு", "calc" to "கணிப்பான்", "hisab" to "கணக்கு", "profile" to "சுயவிவரம்", "items" to "வேலை", "bill" to "பில்", "mila" to "பெற்றது", "baki" to "பாக்கி", "add_pay" to "+ பணம்", "reset" to "புதிய", "all" to "முழு", "save" to "சேமி", "login" to "உள்நுழை", "lang" to "மொழி", "lock" to "பூட்டு", "bk" to "காப்பு", "rs" to "மீட்டமை", "out" to "வெளியேறு", "ph" to "புகைப்படம்", "af" to "+ சேர்"),
        "te" to mapOf("home" to "హోమ్", "search" to "వెతుకు", "calc" to "క్యాలిక్యులేటర్", "hisab" to "లెక్క", "profile" to "ప్రొఫైల్", "items" to "పని", "bill" to "బిల్లు", "mila" to "వచ్చింది", "baki" to "బాకీ", "add_pay" to "+ డబ్బు", "reset" to "కొత్త", "all" to "అన్నీ", "save" to "సేవ్", "login" to "లాగిన్", "lang" to "భాష", "lock" to "లాక్", "bk" to "బ్యాకప్", "rs" to "రీస్టోర్", "out" to "లాగౌట్", "ph" to "ఫోటో", "af" to "+ జోడించు"),
        "ur" to mapOf("home" to "ہوم", "search" to "تلاش", "calc" to "کیلکولیٹر", "hisab" to "حساب", "profile" to "پروفائل", "items" to "کام", "bill" to "بل", "mila" to "وصول", "baki" to "باقی", "add_pay" to "+ پیسے", "reset" to "نیا", "all" to "مکمل", "save" to "محفوظ", "login" to "لاگ ان / ریکور", "lang" to "زبان", "lock" to "لاک", "bk" to "بیک اپ", "rs" to "ریسٹور", "out" to "لاگ آؤٹ", "ph" to "تصویر", "af" to "+ فرنیچر شامل کریں")
    )
    fun t(k: String) = tr[prefs.getString("lang", "hi") ?: "hi"]?.get(k) ?: tr["en"]?.get(k) ?: k

    val camL = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) photoCb?.invoke(bmpToB64(b)) }
    val galL = registerForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) try { contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it)?.let { b -> photoCb?.invoke(bmpToB64(b)) } } } catch (_: Exception) {} }
    val vocL = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> if (r.resultCode == RESULT_OK) r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { voiceCb?.invoke(it) } }
    val lockL = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r -> if (r.resultCode == RESULT_OK) { isUnlocked = true; startFlow() } else finish() }
    val expL = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u ->
        if (u != null) try { val o = JSONObject(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { o.put(it, getArr(it)) }; contentResolver.openOutputStream(u)?.use { it.write(o.toString().toByteArray()) }; toast("Backup Saved!") } catch (_: Exception) { toast("Failed") }
    }
    val impL = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) try { val o = JSONObject(contentResolver.openInputStream(u)?.bufferedReader()?.readText() ?: return@registerForActivityResult); val ed = prefs.edit(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString()) }; ed.apply(); syncCloud(); renderTab(); toast("Restored!") } catch (_: Exception) { toast("Invalid File") }
    }

    override fun onCreate(s: Bundle?) { super.onCreate(s); prefs = getSharedPreferences("zfh_prefs", MODE_PRIVATE); showSplash() }
    override fun onResume() { super.onResume(); val ph = prefs.getString("user_phone", "") ?: ""; if (isUnlocked && ph.length == 10 && !updOpen) checkUpdate(false) }

    private fun showSplash() {
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(C_DARK)
            addView(TextView(context).apply { text = "ZFH"; textSize = 48f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Ledger"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Hisab Rakho, Tension Chhodo..."; textSize = 14f; setTextColor(Color.parseColor("#B9E4C9")); setPadding(0, 20, 0, 0); gravity = Gravity.CENTER })
        }); Handler(Looper.getMainLooper()).postDelayed({ checkSec() }, 900)
    }

    private fun checkSec() {
        if (prefs.getBoolean("lock_on", false) && !isUnlocked) try { @Suppress("DEPRECATION") val i = (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).createConfirmDeviceCredentialIntent("ZFH Ledger", "Unlock"); if (i != null) { lockL.launch(i); return } } catch (_: Exception) {}
        isUnlocked = true; startFlow()
    }

    private fun startFlow() {
        val ph = prefs.getString("user_phone", "") ?: ""; if (ph.length != 10) { showReg(); return }
        Thread { var blk = false; try { blk = URL("$BLOCK_URL?t=${System.currentTimeMillis()}").readText().lines().any { it.trim() == ph } } catch (_: Exception) {}; runOnUiThread { if (blk) setContentView(TextView(this).apply { text = "⛔ Account Blocked"; textSize = 24f; setTextColor(C_RED); gravity = Gravity.CENTER }) else { buildUI(); regCloud(); checkUpdate(false) } } }.start()
    }

    fun checkUpdate(manual: Boolean) {
        Thread {
            try {
                val c = (URL("$VER_URL?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply { useCaches = false; setRequestProperty("Cache-Control", "no-cache"); connectTimeout = 6000 }
                val lines = c.inputStream.bufferedReader().readText().lines().map { it.trim() }.filter { it.isNotEmpty() }; c.disconnect()
                val latest = lines.getOrNull(0)?.toIntOrNull() ?: 0; val dl = lines.getOrNull(1) ?: ""
                runOnUiThread {
                    if (latest > APP_VER && dl.startsWith("http") && !updOpen) {
                        updOpen = true
                        AlertDialog.Builder(this).setTitle("🆕 Update Available (v$latest)").setMessage("ZFH Ledger का नया वर्ज़न आ गया है! ऐप के अंदर ही डाउनलोड और इंस्टॉल करें?")
                            .setPositiveButton("Update Now") { _, _ -> updOpen = false; downloadInApp(dl, latest) }
                            .setNegativeButton("Later") { _, _ -> updOpen = false }.setOnDismissListener { updOpen = false }.show()
                    } else if (manual) toast("App is up to date (v$APP_VER)!")
                }
            } catch (_: Exception) { if (manual) runOnUiThread { toast("No updates found") } }
        }.start()
    }

    private fun downloadInApp(dlUrl: String, ver: Int) {
        try {
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val id = dm.enqueue(DownloadManager.Request(Uri.parse(dlUrl)).setTitle("ZFH Ledger v$ver").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "ZFH-Ledger-v$ver.apk"))
            toast("Downloading v$ver...")
            Thread {
                var done = false
                while (!done) {
                    Thread.sleep(1000); val cur: Cursor = dm.query(DownloadManager.Query().setFilterById(id))
                    if (cur.moveToFirst()) {
                        val st = cur.getInt(cur.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                        if (st == DownloadManager.STATUS_SUCCESSFUL) {
                            done = true; val uri = dm.getUriForDownloadedFile(id)
                            runOnUiThread { try { startActivity(Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "application/vnd.android.package-archive"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK) }) } catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl))) } }
                        } else if (st == DownloadManager.STATUS_FAILED) { done = true; runOnUiThread { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl))) } }
                    }; cur.close()
                }
            }.start()
        } catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dlUrl))) }
    }

    fun showReg() {
        val sc = ScrollView(this).apply { setBackgroundColor(bgCol()) }; val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 48) }
        sc.addView(box); box.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }
        box.addView(pillBtn("🌐 ${t("lang")}: ${langs.find { it.first == (prefs.getString("lang", "hi") ?: "hi") }?.second}", C_GREEN) { pickLang { showReg() } })
        box.addView(TextView(this).apply { text = "ZFH Ledger"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK); setPadding(0, 20, 0, 12) })
        var dp = prefs.getString("user_dp", "") ?: ""
        val img = ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(150, 150).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = 12 }; setBackgroundColor(Color.LTGRAY); scaleType = ImageView.ScaleType.CENTER_CROP; if (dp.isNotEmpty()) b64ToBmp(dp)?.let { setImageBitmap(it) } }
        box.addView(img); box.addView(pillBtn("📷 ${t("ph")}", Color.DKGRAY) { pickPhoto { b -> dp = b; b64ToBmp(b)?.let { img.setImageBitmap(it) } } })
        val eN = inBox("Full Name *", prefs.getString("user_name", "") ?: ""); val eP = inBox("10-Digit Mobile *", prefs.getString("user_phone", "") ?: "", InputType.TYPE_CLASS_PHONE); val eS = inBox("Shop Name (Optional)", prefs.getString("user_shop", "") ?: "")
        box.addView(eN); box.addView(eP); box.addView(eS)
        box.addView(pillBtn(t("login"), C_DARK) {
            val nm = eN.text.toString().trim(); val ph = eP.text.toString().trim()
            if (ph.length != 10 || !ph.all { it.isDigit() }) { toast("Enter 10-digit number"); return@pillBtn }
            if (nm.isEmpty()) { toast("Enter name"); return@pillBtn }
            prefs.edit().putString("user_name", nm).putString("user_phone", ph).putString("user_shop", eS.text.toString().trim()).putString("user_dp", dp).apply()
            toast("Checking cloud..."); recoverCloud(ph) { startFlow() }
        }); setContentView(sc)
    }

    fun buildUI() {
        rootLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bgCol()) }; rootLayout.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }
        rootLayout.addView(LinearLayout(this).apply {
            setBackgroundColor(C_DARK); setPadding(36, 24, 36, 24); gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply { text = "ZFH Ledger"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            addView(TextView(context).apply { text = "🌐"; textSize = 20f; setPadding(16, 6, 16, 6); setOnClickListener { pickLang { buildUI() } } })
        })
        contentFrame = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }; rootLayout.addView(contentFrame)
        val nav = LinearLayout(this).apply { setBackgroundColor(if (isDark()) Color.parseColor("#1A1A1A") else Color.WHITE); elevation = 12f; setPadding(8, 14, 8, 14) }
        listOf("🏠\n${t("home")}", "🧮\n${t("calc")}", "🔍\n${t("search")}", "💰\n${t("hisab")}", "⚙️\n${t("profile")}").forEachIndexed { i, lbl ->
            nav.addView(TextView(this).apply {
                text = lbl; textSize = 11f; gravity = Gravity.CENTER; layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setTextColor(if (i == currentTab && !isAdding) (if (isDark()) C_GOLD else C_DARK) else Color.GRAY)
                if (i == currentTab && !isAdding) setTypeface(null, Typeface.BOLD)
                setOnClickListener { isAdding = false; editIdx = -1; currentTab = i; buildUI() }
            })
        }
        rootLayout.addView(nav); setContentView(rootLayout); renderTab()
    }

    fun renderTab() {
        contentFrame.removeAllViews(); if (isAdding) { renderAddEdit(); return }
        when (currentTab) { 0 -> renderHome(false); 1 -> renderCalc(); 2 -> renderHome(true); 3 -> renderHisab(); 4 -> renderProfile() }
    }

    fun getPhotos(o: JSONObject): List<String> {
        val l = mutableListOf<String>(); val ja = o.optJSONArray("photos")
        if (ja != null) for (i in 0 until ja.length()) { val s = ja.optString(i); if (s.isNotEmpty()) l.add(s) }
        if (l.isEmpty()) { val s = o.optString("photo"); if (s.isNotEmpty()) l.add(s) }; return l
    }

    fun renderHome(isSearch: Boolean) {
        val sc = ScrollView(this); val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 22, 28, 22) }; sc.addView(list)
        if (!isSearch) list.addView(pillBtn(t("af"), C_GREEN) { editIdx = -1; isAdding = true; buildUI() })
        else {
            val et = inBox("Search model / serial / party...", searchQuery); et.setOnEditorActionListener { _, _, _ -> searchQuery = et.text.toString().trim(); renderTab(); true }
            list.addView(et); list.addView(pillBtn("🔍 ${t("search")}", C_GREEN) { searchQuery = et.text.toString().trim(); renderTab() })
        }
        val arr = getArr("items"); var sum = 0; val matched = mutableListOf<Pair<Int, JSONObject>>()
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); val q = searchQuery.lowercase(); if (!isSearch || q.isEmpty() || listOf("model", "serial", "size", "party", "status", "date").any { o.optString(it).lowercase().contains(q) }) { matched.add(i to o); sum += o.optInt("amount", 0) } }
        list.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "${t("items")}: ${matched.size}  |  ${t("bill")}: ₹$sum"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
        for ((idx, o) in matched.reversed()) {
            val c = cardBox(cardCol()); c.setOnClickListener { editIdx = idx; isAdding = true; buildUI() }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val phs = getPhotos(o)
            if (phs.isNotEmpty()) row.addView(ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(150, 150).apply { rightMargin = 20 }; scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(phs[0])?.let { setImageBitmap(it) }; setOnClickListener { showZoom(phs) } })
            val m = o.optString("model").ifEmpty { "No Model" }; val sr = o.optString("serial"); val sz = o.optString("size").ifEmpty { "-" }
            val pty = o.optString("party").ifEmpty { "General" }; val st = o.optString("status").ifEmpty { "Working" }; val amt = o.optInt("amount", 0)
            val amtTxt = if (amt > 0) "₹$amt" else "Pending ✏️"; val srTxt = if (sr.isNotEmpty()) " | Sr:$sr" else ""
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            info.addView(TextView(this).apply { text = "#${idx + 1} • $m [$st]${if (phs.size > 1) " 📸${phs.size}" else ""}"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
            info.addView(TextView(this).apply { text = "Party: $pty | Size: $sz$srTxt\n$amtTxt • ${o.optString("date")}"; textSize = 12f; setTextColor(if (amt > 0) subCol() else C_RED) })
            row.addView(info)
            row.addView(TextView(this).apply { text = "📤"; textSize = 18f; setPadding(10, 8, 10, 8); setOnClickListener { sharePhotos("*ZFH Ledger*\n#${idx + 1} $m [$st]\nParty: $pty\nSize: $sz$srTxt\nAmount: $amtTxt", phs) } })
            row.addView(TextView(this).apply { text = "🗑️"; textSize = 18f; setPadding(10, 8, 6, 8); setOnClickListener { confirmDel { val trA = getArr("trash"); trA.put(o); val na = JSONArray(); for (j in 0 until arr.length()) if (j != idx) na.put(arr.get(j)); prefs.edit().putString("items", na.toString()).putString("trash", trA.toString()).apply(); toast("Moved to Trash"); syncCloud(); renderTab() } } })
            c.addView(row); list.addView(c)
        }
        contentFrame.addView(sc)
    }

    fun renderAddEdit() {
        val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(34, 24, 34, 24) }; sc.addView(box)
        box.addView(pillBtn("⬅️ Back to Home", Color.DKGRAY) { isAdding = false; editIdx = -1; buildUI() })
        val arr = getArr("items"); val ed = if (editIdx in 0 until arr.length()) arr.getJSONObject(editIdx) else null
        tempPhotos.clear(); if (ed != null) tempPhotos.addAll(getPhotos(ed))
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun refPh() {
            strip.removeAllViews(); tempPhotos.forEachIndexed { idx, b64 ->
                val w = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(190, 190).apply { rightMargin = 14 } }
                w.addView(ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(b64)?.let { setImageBitmap(it) }; setOnClickListener { showZoom(tempPhotos) } })
                w.addView(TextView(this).apply { text = "✕"; textSize = 14f; setTextColor(Color.WHITE); setBackgroundColor(C_RED); setPadding(10, 2, 10, 2); layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.TOP); setOnClickListener { tempPhotos.removeAt(idx); refPh() } })
                strip.addView(w)
            }
        }
        refPh(); box.addView(HorizontalScrollView(this).apply { addView(strip); setPadding(0, 0, 0, 12) })
        box.addView(pillBtn("📷 ${t("ph")} (${tempPhotos.size})", Color.DKGRAY) { pickPhoto { b -> tempPhotos.add(b); refPh() } })

        val eM = inBox("Model No. (Optional)", ed?.optString("model") ?: "")
        val eSz = inBox("Size (Optional, e.g. 6x4)", ed?.optString("size") ?: "")
        val oAmt = ed?.optInt("amount", 0) ?: 0
        val eA = inBox("Amount ₹ (Optional - fill later)", if (oAmt > 0) oAmt.toString() else "", InputType.TYPE_CLASS_NUMBER)
        box.addView(eM); box.addView(eSz); box.addView(eA)

        var maxSr = 0; for (i in 0 until arr.length()) { val s = arr.getJSONObject(i).optString("serial").trim().toIntOrNull() ?: 0; if (s > maxSr) maxSr = s }
        val autoSr = ed?.optString("serial")?.ifEmpty { (maxOf(maxSr, arr.length()) + 1).toString() } ?: (maxOf(maxSr, arr.length()) + 1).toString()
        val eSr = inBox("Serial No. (Auto: $autoSr)", autoSr); val eP = inBox("Seth / Party Name (Optional)", ed?.optString("party") ?: ""); val eR = inBox("Rate / Sq.Ft ₹ (Optional)", ed?.optString("rate") ?: "", InputType.TYPE_CLASS_NUMBER)
        val tw = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val r = eR.text.toString().trim().toDoubleOrNull() ?: return
                val pts = eSz.text.toString().lowercase().split("x", "*", "×", "by").mapNotNull { it.trim().toDoubleOrNull() }
                if (pts.size >= 2 && r > 0) eA.setText((pts[0] * pts[1] * r).toInt().toString())
            }
        }
        eSz.addTextChangedListener(tw); eR.addTextChangedListener(tw)

        var st = ed?.optString("status")?.ifEmpty { "Working" } ?: "Working"
        val stBtn = pillBtn("🏷️ Status: $st", C_DARK) {}; stBtn.setOnClickListener { val opts = arrayOf("Working", "Ready", "Delivered"); AlertDialog.Builder(this).setTitle("Status").setItems(opts) { _, w -> st = opts[w]; stBtn.text = "🏷️ Status: $st" }.show() }
        val vBtn = pillBtn("🎙️ Voice Fill (Model / Size / Amount)", C_GREEN) {
            AlertDialog.Builder(this).setTitle("🎙️ Speak For").setItems(arrayOf("Model No.", "Size", "Amount ₹")) { _, w -> startVoice { sp -> when (w) { 0 -> eM.setText(sp); 1 -> eSz.setText(sp); else -> eA.setText(sp.filter { it.isDigit() }) } } }.show()
        }
        val mBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; visibility = View.GONE }
        mBox.addView(vBtn); mBox.addView(eSr); mBox.addView(eP); mBox.addView(eR); mBox.addView(stBtn)
        val mTog = pillBtn("⋮ ▼ More Options (Sr: $autoSr, Mic, Party)", Color.DKGRAY) {}
        mTog.setOnClickListener { if (mBox.visibility == View.GONE) { mBox.visibility = View.VISIBLE; mTog.text = "⋮ ▲ Hide Options" } else { mBox.visibility = View.GONE; mTog.text = "⋮ ▼ More Options (Sr: ${eSr.text}, Mic, Party)" } }
        box.addView(mTog); box.addView(mBox)

        fun saveNow(a: Int) {
            val now = ed?.optLong("ts") ?: System.currentTimeMillis(); val dt = ed?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date(now))
            val o = JSONObject().apply { put("party", eP.text.toString().trim().ifEmpty { "General" }); put("model", eM.text.toString().trim()); put("serial", eSr.text.toString().trim()); put("size", eSz.text.toString().trim()); put("rate", eR.text.toString().trim()); put("amount", a); put("status", st); put("photo", tempPhotos.firstOrNull() ?: ""); put("photos", JSONArray(tempPhotos)); put("date", dt); put("ts", now) }
            if (ed != null) arr.put(editIdx, o) else arr.put(o)
            prefs.edit().putString("items", arr.toString()).apply(); editIdx = -1; isAdding = false; syncCloud(); currentTab = 0; buildUI()
        }
        box.addView(pillBtn("💾 ${t("save")}", C_GREEN) {
            val a = eA.text.toString().trim().toIntOrNull() ?: 0
            if (eM.text.isBlank() && eSz.text.isBlank() && a == 0 && tempPhotos.isEmpty()) { toast("Add photo or detail"); return@pillBtn }
            if (a == 0) AlertDialog.Builder(this).setTitle("Amount नहीं डाला है!").setMessage("बिना Amount के Save करें?").setPositiveButton("Yes") { _, _ -> saveNow(0) }.setNegativeButton("No", null).show() else saveNow(a)
        }); contentFrame.addView(sc)
    }

    fun renderProfile() {
        val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 24, 32, 24) }; sc.addView(box); val dp = prefs.getString("user_dp", "") ?: ""
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(ImageView(context).apply { layoutParams = LinearLayout.LayoutParams(120, 120).apply { rightMargin = 20 }; setBackgroundColor(Color.LTGRAY); scaleType = ImageView.ScaleType.CENTER_CROP; if (dp.isNotEmpty()) b64ToBmp(dp)?.let { setImageBitmap(it) } })
            r.addView(TextView(context).apply { text = "${prefs.getString("user_name", "")}\n📞 ${prefs.getString("user_phone", "")}\n🏪 ${prefs.getString("user_shop", "")}"; textSize = 14f; setTextColor(txtCol()); setTypeface(null, Typeface.BOLD); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "✏️"; textSize = 20f; setOnClickListener { showReg() } }); addView(r)
        })
        val curL = langs.find { it.first == (prefs.getString("lang", "hi") ?: "hi") }?.second ?: "हिंदी"
        box.addView(pillBtn("🌐 ${t("lang")}: $curL", C_GREEN) { pickLang { buildUI() } })
        box.addView(pillBtn("🌙 Dark Mode: ${if (isDark()) "ON" else "OFF"}", Color.DKGRAY) { prefs.edit().putBoolean("dark_mode", !isDark()).apply(); buildUI() })
        box.addView(pillBtn("🗑️ Trash / Restore (${getArr("trash").length()})", Color.DKGRAY) { showTrash() })
        val lk = prefs.getBoolean("lock_on", false); box.addView(pillBtn("🔒 ${t("lock")}: ${if (lk) "ON" else "OFF"}", Color.DKGRAY) { prefs.edit().putBoolean("lock_on", !lk).apply(); renderTab() })
        box.addView(pillBtn("📤 ${t("bk")}", C_DARK) { expL.launch("ZFH_Ledger_Backup.json") })
        box.addView(pillBtn("📥 ${t("rs")}", C_DARK) { impL.launch(arrayOf("application/json", "*/*")) })
        box.addView(pillBtn("☁️ Sync Now", C_GREEN) { syncCloud(); toast("Synced!") })
        box.addView(pillBtn("🔄 Check Update (v$APP_VER)", C_GREEN) { checkUpdate(true) })
        box.addView(pillBtn("🚪 ${t("out")}", C_RED) { prefs.edit().remove("user_phone").apply(); showReg() })
        box.addView(TextView(this).apply { text = "Made by Mohammad Zubair Ansari"; textSize = 13f; gravity = Gravity.CENTER; setTextColor(if (isDark()) C_GOLD else C_DARK); setTypeface(null, Typeface.BOLD); setPadding(0, 24, 0, 12) })
        contentFrame.addView(sc)
    }

    private fun showTrash() {
        val trA = getArr("trash"); if (trA.length() == 0) { toast("Trash empty"); return }
        val lbl = Array(trA.length()) { i -> val o = trA.getJSONObject(i); "${o.optString("model").ifEmpty { "Item" }} (${o.optString("party")}) - ₹${o.optInt("amount")}" }
        AlertDialog.Builder(this).setTitle("🗑️ Tap to Restore").setItems(lbl) { _, w -> val it = getArr("items"); it.put(trA.getJSONObject(w)); val nt = JSONArray(); for (j in 0 until trA.length()) if (j != w) nt.put(trA.get(j)); prefs.edit().putString("items", it.toString()).putString("trash", nt.toString()).apply(); toast("Restored!"); syncCloud(); renderTab() }.setNeutralButton("Empty Trash") { _, _ -> prefs.edit().putString("trash", "[]").apply(); syncCloud(); renderTab() }.setNegativeButton("Close", null).show()
    }

    fun showZoom(phs: List<String>) { val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen); val sc = ScrollView(this).apply { setBackgroundColor(Color.BLACK) }; val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 40, 16, 40) }; phs.forEach { b64 -> col.addView(ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 900).apply { bottomMargin = 20 }; scaleType = ImageView.ScaleType.FIT_CENTER; b64ToBmp(b64)?.let { setImageBitmap(it) }; setOnClickListener { d.dismiss() } }) }; sc.addView(col); d.setContentView(sc); d.show() }
    fun sharePhotos(txt: String, phs: List<String>) { val uris = ArrayList<Uri>(); phs.forEachIndexed { idx, b64 -> try { val cv = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "ZFH_${System.currentTimeMillis()}_$idx.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg") }; contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)?.let { u -> contentResolver.openOutputStream(u)?.use { it.write(Base64.decode(b64, Base64.DEFAULT)) }; uris.add(u) } } catch (_: Exception) {} }; val i = if (uris.size == 1) Intent(Intent.ACTION_SEND).apply { type = "image/jpeg"; putExtra(Intent.EXTRA_STREAM, uris[0]); putExtra(Intent.EXTRA_TEXT, txt); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) } else if (uris.size > 1) Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "image/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris); putExtra(Intent.EXTRA_TEXT, txt); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) } else Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, txt) }; startActivity(Intent.createChooser(i, "Share")) }
    fun startVoice(cb: (String) -> Unit) { voiceCb = cb; try { vocL.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM) }) } catch (_: Exception) { toast("Voice not supported") } }
    fun regCloud() { val ph = prefs.getString("user_phone", "") ?: return; if (ph.length != 10) return; Thread { try { httpPut("$FB_URL/users/$ph.json", JSONObject().apply { put("name", prefs.getString("user_name", "")); put("phone", ph); put("shop", prefs.getString("user_shop", "")); put("lang", prefs.getString("lang", "hi")); put("lastSeen", SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date())) }.toString()) } catch (_: Exception) {} }.start() }
    fun syncCloud() { val ph = prefs.getString("user_phone", "") ?: return; if (ph.length != 10) return; Thread { try { val p = JSONObject().apply { put("name", prefs.getString("user_name", "")); put("shop", prefs.getString("user_shop", "")) }; listOf("items", "payments", "expenses", "karigars", "trash").forEach { p.put(it, getArr(it)) }; httpPut("$FB_URL/data/$ph.json", p.toString()) } catch (_: Exception) {} }.start() }
    fun recoverCloud(ph: String, done: () -> Unit) { Thread { try { val r = URL("$FB_URL/data/$ph.json").readText().trim(); if (r != "null" && r.startsWith("{")) { val o = JSONObject(r); val ed = prefs.edit(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString()) }; if (o.optString("name").isNotEmpty()) ed.putString("user_name", o.getString("name")); if (o.optString("shop").isNotEmpty()) ed.putString("user_shop", o.getString("shop")); ed.apply(); runOnUiThread { toast("Data Recovered!"); done() }; return@Thread } } catch (_: Exception) {}; runOnUiThread { done() } }.start() }
    private fun httpPut(u: String, b: String) { val c = (URL(u).openConnection() as HttpURLConnection).apply { requestMethod = "PUT"; setRequestProperty("Content-Type", "application/json"); doOutput = true; connectTimeout = 8000 }; c.outputStream.use { it.write(b.toByteArray()) }; c.responseCode; c.disconnect() }
    fun pickLang(d: () -> Unit) = AlertDialog.Builder(this).setTitle("🌐 Language").setItems(langs.map { it.second }.toTypedArray()) { _, w -> prefs.edit().putString("lang", langs[w].first).apply(); d() }.show()
    fun pickPhoto(cb: (String) -> Unit) { photoCb = cb; AlertDialog.Builder(this).setTitle(t("ph")).setItems(arrayOf("📷 Camera", "🖼️ Gallery")) { _, w -> if (w == 0) camL.launch(null) else galL.launch("image/*") }.show() }
    fun pickDate(cb: (Long) -> Unit) { val c = Calendar.getInstance(); DatePickerDialog(this, { _, y, m, d -> cb(Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis) }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() }
    fun confirmDel(yes: () -> Unit) = AlertDialog.Builder(this).setTitle("Delete?").setPositiveButton("Yes") { _, _ -> yes() }.setNegativeButton("No", null).show()
    fun getArr(k: String) = try { JSONArray(prefs.getString(k, "[]")) } catch (_: Exception) { JSONArray() }
    fun bmpToB64(b: Bitmap): String { val sc = Bitmap.createScaledBitmap(b, 360, (b.height * 360f / b.width).toInt().coerceAtLeast(1), true); val out = ByteArrayOutputStream(); sc.compress(Bitmap.CompressFormat.JPEG, 55, out); return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) }
    fun b64ToBmp(s: String) = try { val b = Base64.decode(s, Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size) } catch (_: Exception) { null }
    fun pillBtn(txt: String, col: Int, click: () -> Unit) = Button(this).apply { text = txt; setTextColor(Color.WHITE); isAllCaps = false; textSize = 14f; background = GradientDrawable().apply { setColor(col); cornerRadius = 40f }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }; setOnClickListener { click() } }
    fun cardBox(col: Int) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(26, 22, 26, 22); background = GradientDrawable().apply { setColor(col); cornerRadius = 26f }; elevation = 4f; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 } }
    fun inBox(h: String, v: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply { hint = h; setText(v); inputType = type; setTextColor(txtCol()); setHintTextColor(Color.GRAY); setPadding(26, 22, 26, 22); background = GradientDrawable().apply { setColor(cardCol()); cornerRadius = 22f; setStroke(2, Color.GRAY) }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 } }
    fun applyInsets(v: View, i: WindowInsets): WindowInsets { if (Build.VERSION.SDK_INT >= 30) { val b = i.getInsets(WindowInsets.Type.systemBars()); v.setPadding(b.left, b.top, b.right, b.bottom) } else { @Suppress("DEPRECATION") v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom) }; return i }
    fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
