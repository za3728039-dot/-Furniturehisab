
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
    val C_BG = Color.parseColor("#F2F6F4")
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
    fun bgCol() = if (isDark()) Color.parseColor("#121212") else C_BG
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
        if (u != null) try {
            val o = JSONObject(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { o.put(it, getArr(it)) }
            contentResolver.openOutputStream(u)?.use { it.write(o.toString().toByteArray()) }; toast("Backup Saved!")
        } catch (_: Exception) { toast("Failed") }
    }
    val impL = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) try {
            val o = JSONObject(contentResolver.openInputStream(u)?.bufferedReader()?.readText() ?: return@registerForActivityResult)
            val ed = prefs.edit(); listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString()) }
            ed.apply(); syncCloud(); renderTab(); toast("Restored!")
        } catch (_: Exception) { toast("Invalid File") }
    }

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); prefs = getSharedPreferences("zfh_prefs", MODE_PRIVATE); showSplash() }
    override fun onResume() { super.onResume(); val ph = prefs.getString("user_phone", "") ?: ""; if (isUnlocked && ph.length == 10 && !updOpen) checkUpdate(false) }

    private fun showSplash() {
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(C_DARK)
            addView(TextView(context).apply { text = "ZFH"; textSize = 48f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Ledger"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Hisab Rakho, Tension Chhodo..."; textSize = 14f; setTextColor(Color.parseColor("#B9E4C9")); setPadding(0, 20, 0, 0); gravity = Gravity.CENTER })
        })
        Handler(Looper.getMainLooper()).postDelayed({ checkSec() }, 900)
    }

    private fun checkSec() {
        if (prefs.getBoolean("lock_on", false) && !isUnlocked) {
            try { @Suppress("DEPRECATION") val i = (getSystemService(KEYGUARD_SERVICE) as KeyguardManager).createConfirmDeviceCredentialIntent("ZFH Ledger", "Unlock"); if (i != null) { lockL.launch(i); return } } catch (_: Exception) {}
        }
        isUnlocked = true; startFlow()
    }

    private fun startFlow() {
        val ph = prefs.getString("user_phone", "") ?: ""; if (ph.length != 10) { showReg(); return }
        Thread {
            var blk = false; try { blk = URL("$BLOCK_URL?t=${System.currentTimeMillis()}").readText().lines().any { it.trim() == ph } } catch (_: Exception) {}
            runOnUiThread { if (blk) showBlocked() else { buildUI(); regCloud(); checkUpdate(false) } }
        }.start()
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
            val req = DownloadManager.Request(Uri.parse(dlUrl)).setTitle("ZFH Ledger v$ver").setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED).setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "ZFH-Ledger-v$ver.apk")
            val id = dm.enqueue(req); toast("Downloading v$ver...")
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

    private fun showBlocked() = setContentView(LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.WHITE); setPadding(48, 48, 48, 48)
        addView(TextView(context).apply { text = "⛔ Account Blocked"; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(C_RED) })
    })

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
            val nm = eN.text.toString().trim(); val ph = eP.text.toString().trim(); val sh = eS.text.toString().trim()
            if (ph.length != 10 || !ph.all { it.isDigit() }) { toast("Enter 10-digit number"); return@pillBtn }
            if (nm.isEmpty()) { toast("Enter name"); return@pillBtn }
            prefs.edit().putString("user_name", nm).putString("user_phone", ph).putString("user_shop", sh).putString("user_dp", dp).apply()
            toast("Checking cloud..."); recoverCloud(ph) { startFlow() }
        }); setContentView(sc)
    }

    fun buildUI() {
        rootLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bgCol()) }
        rootLayout.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }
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
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i); val q = searchQuery.lowercase()
            if (!isSearch || q.isEmpty() || listOf("model", "serial", "size", "party", "status", "date").any { o.optString(it).lowercase().contains(q) }) { matched.add(i to o); sum += o.optInt("amount", 0) }
        }
        list.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "${t("items")}: ${matched.size}  |  ${t("bill")}: ₹$sum"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
        for ((idx, o) in matched.reversed()) {
            val c = cardBox(cardCol()); c.setOnClickListener { editIdx = idx; isAdding = true; buildUI() }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val phs = getPhotos(o)
            if (phs.isNotEmpty()) row.addView(ImageView(this).apply { layoutParams = LinearLayout.LayoutParams(150, 150).apply { rightMargin = 20 }; scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(phs[0])?.let { setImageBitmap(it) }; setOnClickListener { showZoom(phs) } })
            val m = o.optString("model").ifEmpty { "No Model" }; val sr = o.optString("serial"); val sz = o.optString
