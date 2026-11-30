package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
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

    private val APP_VER = 6
    private val FB_URL = "https://zfh-ledger-default-rtdb.firebaseio.com"
    private val BLOCK_URL = "https://raw.githubusercontent.com/za3728039-dot/-Furniturehisab/main/blocked.txt"
    private val VER_URL = "https://raw.githubusercontent.com/za3728039-dot/-Furniturehisab/main/version.txt"

    private val C_DARK = Color.parseColor("#0B4628")
    private val C_GREEN = Color.parseColor("#0D6832")
    private val C_BG = Color.parseColor("#F2F6F4")
    private val C_GOLD = Color.parseColor("#FFD43B")
    private val C_RED = Color.parseColor("#C62828")

    private lateinit var prefs: SharedPreferences
    private lateinit var rootLayout: LinearLayout
    private lateinit var contentFrame: FrameLayout
    private lateinit var navBar: LinearLayout

    private var currentTab = 0
    private var isAddingFurniture = false
    private var hisabSub = 0
    private var selectedParty = "ALL"
    private var searchQuery = ""
    private var hisabStartMs = 0L
    private var hisabEndMs = Long.MAX_VALUE
    private var isUnlocked = false
    private var updateDialogShowing = false
    private var calcExpr = ""

    private var pendingPhotoCb: ((String) -> Unit)? = null
    private var pendingVoiceCb: ((String) -> Unit)? = null
    private var pendingEditItemIdx = -1
    private val tempPhotos = mutableListOf<String>()

    private fun isDark() = prefs.getBoolean("dark_mode", false)
    private fun bgCol() = if (isDark()) Color.parseColor("#121212") else C_BG
    private fun cardCol() = if (isDark()) Color.parseColor("#1E1E1E") else Color.WHITE
    private fun txtCol() = if (isDark()) Color.WHITE else Color.BLACK
    private fun subTxtCol() = if (isDark()) Color.parseColor("#BBBBBB") else Color.DKGRAY
    private fun navCol() = if (isDark()) Color.parseColor("#1A1A1A") else Color.WHITE

    private val langs = listOf(
        "en" to "English", "hi" to "हिंदी", "mr" to "मराठी",
        "gu" to "ગુજરાતી", "pa" to "ਪੰਜਾਬੀ", "bn" to "বাংলা",
        "ta" to "தமிழ்", "te" to "తెలుగు", "ur" to "اردو"
    )

    private val tr = mapOf(
        "en" to mapOf("home" to "Home", "search" to "Search", "calc" to "Calc", "hisab" to "Hisab", "profile" to "Profile", "items" to "Items", "bill" to "Bill", "mila" to "Received", "baki" to "Balance", "add_pay" to "+ Payment", "reset" to "Reset", "all_time" to "All Time", "save" to "Save", "login" to "Continue / Recover", "lang" to "Language", "lock" to "Lock", "backup" to "Export Backup", "restore" to "Restore Backup", "logout" to "Logout", "photo" to "Add Photo", "add_f" to "+ Add Furniture"),
        "hi" to mapOf("home" to "होम", "search" to "खोजें", "calc" to "कैलकुलेटर", "hisab" to "हिसाब", "profile" to "प्रोफ़ाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिला", "baki" to "बाकी", "add_pay" to "+ पैसा मिला", "reset" to "नया हिसाब", "all_time" to "पूरा", "save" to "सेव करें", "login" to "लॉगिन / डेटा वापस लाएं", "lang" to "भाषा", "lock" to "स्क्रीन लॉक", "backup" to "बैकअप", "restore" to "रीस्टोर", "logout" to "लॉगआउट", "photo" to "फोटो जोड़ें", "add_f" to "+ नया फर्नीचर जोड़ें"),
        "mr" to mapOf("home" to "होम", "search" to "शोधा", "calc" to "कॅल्क्युलेटर", "hisab" to "हिशोब", "profile" to "प्रोफाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिळाले", "baki" to "बाकी", "add_pay" to "+ पैसे मिळाले", "reset" to "नवीन", "all_time" to "संपूर्ण", "save" to "सेव्ह", "login" to "लॉगिन / डेटा परत", "lang" to "भाषा", "lock" to "लॉक", "backup" to "बॅकअप", "restore" to "रिस्टोअर", "logout" to "लॉगआउट", "photo" to "फोटो", "add_f" to "+ नवीन फर्निचर"),
        "gu" to mapOf("home" to "હોમ", "search" to "શોધો", "calc" to "કેલ્ક્યુલેટર", "hisab" to "હિસાબ", "profile" to "પ્રોફાઇલ", "items" to "કામ", "bill" to "બિલ", "mila" to "મળ્યા", "baki" to "બાકી", "add_pay" to "+ પૈસા", "reset" to "નવું", "all_time" to "બધું", "save" to "સેવ", "login" to "લોગિન / રિકવર", "lang" to "ભાષા", "lock" to "લોક", "backup" to "બેકઅપ", "restore" to "રિસ્ટોર", "logout" to "લોગઆઉટ", "photo" to "ફોટો", "add_f" to "+ ફર્નિચર ઉમેરો"),
        "pa" to mapOf("home" to "ਹੋਮ", "search" to "ਖੋਜੋ", "calc" to "ਕੈਲਕ", "hisab" to "ਹਿਸਾਬ", "profile" to "ਪ੍ਰੋਫਾਈਲ", "items" to "ਕੰਮ", "bill" to "ਬਿੱਲ", "mila" to "ਮਿਲੇ", "baki" to "ਬਾਕੀ", "add_pay" to "+ ਪੈਸੇ", "reset" to "ਨਵਾਂ", "all_time" to "ਸਾਰਾ", "save" to "ਸੇਵ", "login" to "ਲੌਗਇਨ / ਵਾਪਸ", "lang" to "ਭਾਸ਼ਾ", "lock" to "ਲੌਕ", "backup" to "ਬੈਕਅੱਪ", "restore" to "ਰੀਸਟੋਰ", "logout" to "ਲੌਗਆਉਟ", "photo" to "ਫੋਟੋ", "add_f" to "+ ਫਰਨੀਚਰ ਜੋੜੋ"),
        "bn" to mapOf("home" to "হোম", "search" to "খুঁজুন", "calc" to "ক্যালক", "hisab" to "হিসাব", "profile" to "প্রোফাইল", "items" to "কাজ", "bill" to "বিল", "mila" to "জমা", "baki" to "বাকি", "add_pay" to "+ টাকা", "reset" to "নতুন", "all_time" to "সব", "save" to "সেভ", "login" to "লগইন / রিকভার", "lang" to "ভাষা", "lock" to "লক", "backup" to "ব্যাকআপ", "restore" to "রিস্টোর", "logout" to "লগআউট", "photo" to "ছবি", "add_f" to "+ ফার্নিচার যোগ"),
        "ta" to mapOf("home" to "முகப்பு", "search" to "தேடு", "calc" to "கணிப்பான்", "hisab" to "கணக்கு", "profile" to "சுயவிவரம்", "items" to "வேலை", "bill" to "பில்", "mila" to "பெற்றது", "baki" to "பாக்கி", "add_pay" to "+ பணம்", "reset" to "புதிய", "all_time" to "முழு", "save" to "சேமி", "login" to "உள்நுழை", "lang" to "மொழி", "lock" to "பூட்டு", "backup" to "காப்பு", "restore" to "மீட்டமை", "logout" to "வெளியேறு", "photo" to "புகைப்படம்", "add_f" to "+ சேர்"),
        "te" to mapOf("home" to "హోమ్", "search" to "వెతుకు", "calc" to "క్యాలిక్యులేటర్", "hisab" to "లెక్క", "profile" to "ప్రొఫైల్", "items" to "పని", "bill" to "బిల్లు", "mila" to "వచ్చింది", "baki" to "బాకీ", "add_pay" to "+ డబ్బు", "reset" to "కొత్త", "all_time" to "అన్నీ", "save" to "సేవ్", "login" to "లాగిన్", "lang" to "భాష", "lock" to "లాక్", "backup" to "బ్యాకప్", "restore" to "రీస్టోర్", "logout" to "లాగౌట్", "photo" to "ఫోటో", "add_f" to "+ జోడించు"),
        "ur" to mapOf("home" to "ہوم", "search" to "تلاش", "calc" to "کیلکولیٹر", "hisab" to "حساب", "profile" to "پروفائل", "items" to "کام", "bill" to "بل", "mila" to "وصول", "baki" to "باقی", "add_pay" to "+ پیسے", "reset" to "نیا", "all_time" to "مکمل", "save" to "محفوظ", "login" to "لاگ ان / ریکور", "lang" to "زبان", "lock" to "لاک", "backup" to "بیک اپ", "restore" to "ریسٹور", "logout" to "لاگ آؤٹ", "photo" to "تصویر", "add_f" to "+ فرنیچر شامل کریں")
    )

    private fun t(k: String) = tr[prefs.getString("lang", "hi") ?: "hi"]?.get(k) ?: tr["en"]?.get(k) ?: k

    private val camLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { b -> if (b != null) pendingPhotoCb?.invoke(bmpToB64(b)) }
    private val galLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) try { contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it)?.let { b -> pendingPhotoCb?.invoke(bmpToB64(b)) } } } catch (_: Exception) {}
    }
    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { pendingVoiceCb?.invoke(it) }
    }
    private val lockLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) { isUnlocked = true; startAppFlow() } else finish()
    }
    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) try {
            val root = JSONObject().apply {
                put("items", getArr("items")); put("payments", getArr("payments"))
                put("expenses", getArr("expenses")); put("karigars", getArr("karigars")); put("trash", getArr("trash"))
            }
            contentResolver.openOutputStream(uri)?.use { it.write(root.toString().toByteArray()) }
            toast("Backup Saved!")
        } catch (_: Exception) { toast("Backup Failed") }
    }
    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) try {
            val obj = JSONObject(contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: return@registerForActivityResult)
            val ed = prefs.edit()
            listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (obj.has(it)) ed.putString(it, obj.getJSONArray(it).toString()) }
            ed.apply(); syncToCloud(); renderTab(); toast("Restored!")
        } catch (_: Exception) { toast("Invalid File") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("zfh_prefs", MODE_PRIVATE)
        showSplash()
    }

    override fun onResume() {
        super.onResume()
        val ph = prefs.getString("user_phone", "") ?: ""
        if (isUnlocked && ph.length == 10 && !updateDialogShowing) checkUpdate(false)
    }

    private fun showSplash() {
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(C_DARK)
            addView(TextView(context).apply { text = "ZFH"; textSize = 48f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Ledger"; textSize = 24f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
            addView(TextView(context).apply { text = "Hisab Rakho, Tension Chhodo..."; textSize = 14f; setTextColor(Color.parseColor("#B9E4C9")); setPadding(0, 20, 0, 0); gravity = Gravity.CENTER })
        })
        Handler(Looper.getMainLooper()).postDelayed({ checkSecurity() }, 1000)
    }

    private fun checkSecurity() {
        if (prefs.getBoolean("lock_on", false) && !isUnlocked) {
            try {
                val km = getSystemService(KEYGUARD_SERVICE) as KeyguardManager
                @Suppress("DEPRECATION")
                val i = km.createConfirmDeviceCredentialIntent("ZFH Ledger", "Unlock App")
                if (i != null) { lockLauncher.launch(i); return }
            } catch (_: Exception) {}
        }
        isUnlocked = true; startAppFlow()
    }

    private fun startAppFlow() {
        val ph = prefs.getString("user_phone", "") ?: ""
        if (ph.length != 10) { showRegistration(); return }
        Thread {
            var blk = false
            try { blk = URL("$BLOCK_URL?t=${System.currentTimeMillis()}").readText().lines().any { it.trim() == ph } } catch (_: Exception) {}
            runOnUiThread {
                if (blk) showBlockedScreen() else { buildMainUI(); registerUserInCloud(); checkUpdate(false) }
            }
        }.start()
    }

    private fun checkUpdate(manual: Boolean) {
        Thread {
            try {
                val c = (URL("$VER_URL?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    useCaches = false; setRequestProperty("Cache-Control", "no-cache"); connectTimeout = 6000; readTimeout = 6000
                }
                val body = c.inputStream.bufferedReader().readText(); c.disconnect()
                val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val latest = lines.getOrNull(0)?.toIntOrNull() ?: 0
                val dl = lines.getOrNull(1) ?: ""
                runOnUiThread {
                    if (latest > APP_VER && dl.startsWith("http") && !updateDialogShowing) {
                        updateDialogShowing = true
                        AlertDialog.Builder(this).setTitle("🆕 Update Available (v$latest)")
                            .setMessage("ZFH Ledger का नया वर्ज़न आ गया है! अभी अपडेट करें?")
                            .setPositiveButton("Update Now") { _, _ -> updateDialogShowing = false; startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(dl))) }
                            .setNegativeButton("Later") { _, _ -> updateDialogShowing = false }
                            .setOnDismissListener { updateDialogShowing = false }.show()
                    } else if (manual) toast("App is up to date (v$APP_VER)!")
                }
            } catch (_: Exception) { if (manual) runOnUiThread { toast("No updates found") } }
        }.start()
    }

    private fun showBlockedScreen() {
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.WHITE); setPadding(48, 48, 48, 48)
            addView(TextView(context).apply { text = "⛔ Account Blocked"; textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(C_RED) })
            addView(TextView(context).apply { text = "Access restricted by admin."; textSize = 15f; setPadding(0, 16, 0, 0) })
        })
    }

    private fun showRegistration() {
        val sc = ScrollView(this).apply { setBackgroundColor(bgCol()) }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 64, 48, 48) }
        sc.addView(box); box.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }

        box.addView(pillBtn("🌐 ${t("lang")}: ${langs.find { it.first == (prefs.getString("lang", "hi") ?: "hi") }?.second}", C_GREEN) { pickLanguage { showRegistration() } })
        box.addView(TextView(this).apply { text = "ZFH Ledger"; textSize = 28f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK); setPadding(0, 24, 0, 12) })

        var dpB64 = prefs.getString("user_dp", "") ?: ""
        val dpImg = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(150, 150).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = 12 }
            setBackgroundColor(Color.LTGRAY); scaleType = ImageView.ScaleType.CENTER_CROP
            if (dpB64.isNotEmpty()) b64ToBmp(dpB64)?.let { setImageBitmap(it) }
        }
        box.addView(dpImg)
        box.addView(pillBtn("📷 ${t("photo")}", Color.DKGRAY) { pickPhoto { b -> dpB64 = b; b64ToBmp(b)?.let { dpImg.setImageBitmap(it) } } })

        val etName = inputBox("Full Name *", prefs.getString("user_name", "") ?: "")
        val etPhone = inputBox("10-Digit Mobile Number *", prefs.getString("user_phone", "") ?: "", InputType.TYPE_CLASS_PHONE)
        val etShop = inputBox("Shop / Karkhana Name (Optional)", prefs.getString("user_shop", "") ?: "")
        box.addView(etName); box.addView(etPhone); box.addView(etShop)

        box.addView(pillBtn(t("login"), C_DARK) {
            val nm = etName.text.toString().trim(); val ph = etPhone.text.toString().trim(); val sh = etShop.text.toString().trim()
            if (ph.length != 10 || !ph.all { it.isDigit() }) { toast("Enter valid 10-digit number"); return@pillBtn }
            if (nm.isEmpty()) { toast("Enter your name"); return@pillBtn }
            prefs.edit().putString("user_name", nm).putString("user_phone", ph).putString("user_shop", sh).putString("user_dp", dpB64).apply()
            toast("Checking cloud data...")
            recoverFromCloud(ph) { startAppFlow() }
        })
        setContentView(sc)
    }

    private fun buildMainUI() {
        rootLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bgCol()) }
        rootLayout.setOnApplyWindowInsetsListener { v, i -> applyInsets(v, i) }

        rootLayout.addView(LinearLayout(this).apply {
            setBackgroundColor(C_DARK); setPadding(36, 26, 36, 26); gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply { text = "ZFH Ledger"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            addView(TextView(context).apply { text = "🌐"; textSize = 20f; setPadding(16, 6, 16, 6); setOnClickListener { pickLanguage { buildMainUI() } } })
        })

        contentFrame = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
        rootLayout.addView(contentFrame)

        navBar = LinearLayout(this).apply { setBackgroundColor(navCol()); elevation = 12f; setPadding(8, 14, 8, 14) }
        listOf("🏠\n${t("home")}", "🔍\n${t("search")}", "🧮\n${t("calc")}", "💰\n${t("hisab")}", "⚙️\n${t("profile")}").forEachIndexed { i, lbl ->
            navBar.addView(TextView(this).apply {
                text = lbl; textSize = 11f; gravity = Gravity.CENTER
                setTextColor(if (i == currentTab && !isAddingFurniture) (if (isDark()) C_GOLD else C_DARK) else Color.GRAY)
                if (i == currentTab && !isAddingFurniture) setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
                setOnClickListener { isAddingFurniture = false; pendingEditItemIdx = -1; currentTab = i; buildMainUI() }
            })
        }
        rootLayout.addView(navBar)
        setContentView(rootLayout)
        renderTab()
    }

    private fun renderTab() {
        contentFrame.removeAllViews()
        if (isAddingFurniture) { renderAddEdit(); return }
        when (currentTab) {
            0 -> renderHome(false)
            1 -> renderHome(true)
            2 -> renderCalc()
            3 -> renderHisab()
            4 -> renderProfile()
        }
    }

    private fun getItemPhotos(o: JSONObject): List<String> {
        val list = mutableListOf<String>()
        val ja = o.optJSONArray("photos")
        if (ja != null) for (i in 0 until ja.length()) { val s = ja.optString(i); if (s.isNotEmpty()) list.add(s) }
        if (list.isEmpty()) { val s = o.optString("photo"); if (s.isNotEmpty()) list.add(s) }
        return list
    }

    private fun renderHome(isSearch: Boolean) {
        val sc = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 22, 28, 22) }
        sc.addView(list)

        if (!isSearch) {
            list.addView(pillBtn(t("add_f"), C_GREEN) { pendingEditItemIdx = -1; isAddingFurniture = true; buildMainUI() })
        } else {
            val et = inputBox("Search model / serial / party / status...", searchQuery)
            et.setOnEditorActionListener { _, _, _ -> searchQuery = et.text.toString().trim(); renderTab(); true }
            list.addView(et)
            list.addView(pillBtn("🔍 ${t("search")}", C_GREEN) { searchQuery = et.text.toString().trim(); renderTab() })
        }

        val arr = getArr("items")
        var sum = 0
        val matched = mutableListOf<Pair<Int, JSONObject>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val q = searchQuery.lowercase()
            if (!isSearch || q.isEmpty() || listOf("model", "serial", "size", "party", "status", "date").any { o.optString(it).lowercase().contains(q) }) {
                matched.add(i to o); sum += o.optInt("amount", 0)
            }
        }

        list.addView(cardBox(C_DARK).apply {
            addView(TextView(context).apply {
                text = "${t("items")}: ${matched.size}   |   ${t("bill")}: ₹$sum"
                textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD)
            })
        })

        for (pair in matched.reversed()) {
            val idx = pair.first; val o = pair.second
            val c = cardBox(cardCol())
            c.setOnClickListener { pendingEditItemIdx = idx; isAddingFurniture = true; buildMainUI() }
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val photos = getItemPhotos(o)
            if (photos.isNotEmpty()) {
                row.addView(ImageView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(150, 150).apply { rightMargin = 20 }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    b64ToBmp(photos[0])?.let { setImageBitmap(it) }
                    setOnClickListener { showPhotoZoom(photos) }
                })
            }
            val m = o.optString("model").ifEmpty { "No Model" }
            val sr = o.optString("serial")
            val sz = o.optString("size").ifEmpty { "-" }
            val pty = o.optString("party").ifEmpty { "General" }
            val st = o.optString("status").ifEmpty { "Working" }
            val amt = o.optInt("amount", 0)
            val amtTxt = if (amt > 0) "₹$amt" else "Pending ✏️"
            val srTxt = if (sr.isNotEmpty()) " | Sr:$sr" else ""
            val phBadge = if (photos.size > 1) " 📸${photos.size}" else ""
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
            info.addView(TextView(this).apply { text = "#${idx + 1} • $m [$st]$phBadge"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
            info.addView(TextView(this).apply {
                text = "Party: $pty | Size: $sz$srTxt\n$amtTxt • ${o.optString("date")}"
                textSize = 12f; setTextColor(if (amt > 0) subTxtCol() else C_RED)
            })
            row.addView(info)
            row.addView(TextView(this).apply {
                text = "📤"; textSize = 18f; setPadding(10, 8, 10, 8)
                setOnClickListener {
                    val msg = "*ZFH Ledger*\n#${idx + 1} $m [$st]\nParty: $pty\nSize: $sz$srTxt\nAmount: $amtTxt"
                    shareWithPhotos(msg, photos)
                }
            })
            row.addView(TextView(this).apply {
                text = "🗑️"; textSize = 18f; setPadding(10, 8, 6, 8)
                setOnClickListener {
                    confirmDel {
                        val trArr = getArr("trash"); trArr.put(arr.getJSONObject(idx))
                        val na = JSONArray(); for (j in 0 until arr.length()) if (j != idx) na.put(arr.get(j))
                        prefs.edit().putString("items", na.toString()).putString("trash", trArr.toString()).apply()
                        toast("Moved to Trash"); syncToCloud(); renderTab()
                    }
                }
            })
            c.addView(row); list.addView(c)
        }
        contentFrame.addView(sc)
    }

    private fun renderCalc() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 28, 28, 28) }
        val disp = TextView(this).apply {
            text = if (calcExpr.isEmpty()) "0" else calcExpr
            textSize = 36f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.END; setPadding(32, 48, 32, 48)
            background = GradientDrawable().apply { setColor(C_DARK); cornerRadius = 28f }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 20 }
        }
        box.addView(disp)
        listOf(listOf("C", "⌫", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("00", "0", ".", "=")).forEach { r ->
            val rl = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }
            r.forEach { k ->
                val isOp = k in listOf("÷", "×", "-", "+", "=")
                val col = when (k) { "=" -> C_GREEN; "C", "⌫" -> C_RED; else -> if (isOp) C_DARK else cardCol() }
                val tc = if (isOp || k in listOf("C", "⌫")) Color.WHITE else txtCol()
                rl.addView(Button(this).apply {
                    text = k; textSize = 22f; setTextColor(tc); isAllCaps = false
                    background = GradientDrawable().apply { setColor(col); cornerRadius = 24f }
                    layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(8, 8, 8, 8) }
                    setOnClickListener {
                        when (k) { "C" -> calcExpr = ""; "⌫" -> if (calcExpr.isNotEmpty()) calcExpr = calcExpr.dropLast(1); "=" -> calcExpr = evalCalc(calcExpr); else -> calcExpr += k }
                        disp.text = if (calcExpr.isEmpty()) "0" else calcExpr
                    }
                })
            }
            box.addView(rl)
        }
        contentFrame.addView(box)
    }

    private fun evalCalc(expr: String): String = try {
        val tokens = Regex("(?<=[+\\-*/%])|(?=[+\\-*/%])").split(expr.replace("×", "*").replace("÷", "/")).filter { it.isNotEmpty() }.toMutableList()
        if (tokens.isEmpty()) "" else {
            var i = 1
            while (i < tokens.size - 1) {
                if (tokens[i] in listOf("*", "/", "%")) {
                    val a = tokens[i - 1].toDouble(); val b = tokens[i + 1].toDouble()
                    tokens[i - 1] = when (tokens[i]) { "*" -> a * b; "/" -> if (b == 0.0) 0.0 else a / b; else -> a % b }.toString()
                    tokens.removeAt(i); tokens.removeAt(i)
                } else i += 2
            }
            var res = tokens[0].toDouble(); i = 1
            while (i < tokens.size - 1) { res = if (tokens[i] == "+") res + tokens[i + 1].toDouble() else res - tokens[i + 1].toDouble(); i += 2 }
            if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
        }
    } catch (_: Exception) { "Error" }

    private fun renderAddEdit() {
        val sc = ScrollView(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(34, 24, 34, 24) }
        sc.addView(box)

        box.addView(pillBtn("⬅️ Back to Home", Color.DKGRAY) { isAddingFurniture = false; pendingEditItemIdx = -1; buildMainUI() })

        val arr = getArr("items")
        val editObj = if (pendingEditItemIdx in 0 until arr.length()) arr.getJSONObject(pendingEditItemIdx) else null
        tempPhotos.clear()
        if (editObj != null) tempPhotos.addAll(getItemPhotos(editObj))

        val photoStrip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun refreshPhotos() {
            photoStrip.removeAllViews()
            tempPhotos.forEachIndexed { idx, b64 ->
                val wrap = FrameLayout(this).apply { layoutParams = LinearLayout.LayoutParams(190, 190).apply { rightMargin = 14 } }
                wrap.addView(ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; b64ToBmp(b64)?.let { setImageBitmap(it) }; setOnClickListener { showPhotoZoom(tempPhotos) } })
                wrap.addView(TextView(this).apply {
                    text = "✕"; textSize = 14f; setTextColor(Color.WHITE); setBackgroundColor(C_RED); setPadding(10, 2, 10, 2)
                    layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.TOP)
                    setOnClickListener { tempPhotos.removeAt(idx); refreshPhotos() }
                })
                photoStrip.addView(wrap)
            }
        }
        refreshPhotos()
        box.addView(HorizontalScrollView(this).apply { addView(photoStrip); setPadding(0, 0, 0, 12) })
        box.addView(pillBtn("📷 ${t("photo")} (${tempPhotos.size})", Color.DKGRAY) {
            pickPhoto { b -> tempPhotos.add(b); refreshPhotos() }
        })

        val etParty = inputBox("Seth / Party Name (Optional)", editObj?.optString("party") ?: "")
        val etModel = inputBox("Model No. (Optional)", editObj?.optString("model") ?: "")
        val etSerial = inputBox("Serial No. (Optional)", editObj?.optString("serial") ?: "")
        val etSize = inputBox("Size (Optional, e.g. 6x4)", editObj?.optString("size") ?: "")
        val etRate = inputBox("Rate / Sq.Ft ₹ (Optional)", editObj?.optString("rate") ?: "", InputType.TYPE_CLASS_NUMBER)
        val oldAmt = editObj?.optInt("amount", 0) ?: 0
        val etAmt = inputBox("Amount ₹ (Optional - fill later)", if (oldAmt > 0) oldAmt.toString() else "", InputType.TYPE_CLASS_NUMBER)

        val autoCalc = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val r = etRate.text.toString().trim().toDoubleOrNull() ?: return
                val pts = etSize.text.toString().lowercase().split("x", "*", "×", "by").mapNotNull { it.trim().toDoubleOrNull() }
                if (pts.size >= 2 && r > 0) etAmt.setText((pts[0] * pts[1] * r).toInt().toString())
            }
        }
        etSize.addTextChangedListener(autoCalc); etRate.addTextChangedListener(autoCalc)

        var curStatus = editObj?.optString("status")?.ifEmpty { "Working" } ?: "Working"
        val stBtn = pillBtn("🏷️ Status: $curStatus", C_DARK) {}
        stBtn.setOnClickListener {
            val opts = arrayOf("Working", "Ready", "Delivered")
            AlertDialog.Builder(this).setTitle("Status").setItems(opts) { _, w -> curStatus = opts[w]; stBtn.text = "🏷️ Status: $curStatus" }.show()
        }

        box.addView(voiceRow(etParty)); box.addView(voiceRow(etModel)); box.addView(voiceRow(etSerial))
        box.addView(voiceRow(etSize)); box.addView(voiceRow(etRate, true)); box.addView(voiceRow(etAmt, true))
        box.addView(stBtn)

        fun saveItemNow(p: String, m: String, sr: String, s: String, rt: String, a: Int) {
            val nowMs = editObj?.optLong("ts") ?: System.currentTimeMillis()
            val dt = editObj?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date(nowMs))
            val obj = JSONObject().apply {
                put("party", p.ifEmpty { "General" }); put("model", m); put("serial", sr); put("size", s)
                put("rate", rt); put("amount", a); put("status", curStatus)
                put("photo", tempPhotos.firstOrNull() ?: ""); put("photos", JSONArray(tempPhotos))
                put("date", dt); put("ts", nowMs)
            }
            if (editObj != null) arr.put(pendingEditItemIdx, obj) else arr.put(obj)
            prefs.edit().putString("items", arr.toString()).apply()
            pendingEditItemIdx = -1; isAddingFurniture = false; syncToCloud(); currentTab = 0; buildMainUI()
        }

        box.addView(pillBtn("💾 ${t("save")}", C_GREEN) {
            val p = etParty.text.toString().trim(); val m = etModel.text.toString().trim()
            val sr = etSerial.text.toString().trim(); val s = etSize.text.toString().trim()
            val rt = etRate.text.toString().trim()
            val a = etAmt.text.toString().trim().toIntOrNull() ?: 0
            if (m.isEmpty() && sr.isEmpty() && s.isEmpty() && a == 0 && tempPhotos.isEmpty()) { toast("Add photo or detail"); return@pillBtn }
            if (a == 0) {
                AlertDialog.Builder(this).setTitle("Amount नहीं डाला है!").setMessage("बिना Amount के Save करें?")
                    .setPositiveButton("Yes") { _, _ -> saveItemNow(p, m, sr, s, rt, 0) }.setNegativeButton("No", null).show()
            } else saveItemNow(p, m, sr, s, rt, a)
        })
        contentFrame.addView(sc)
    }

    private fun voiceRow(et: EditText, digitsOnly: Boolean = false) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        et.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 10; bottomMargin = 14 }
        addView(et)
        addView(Button(context).apply {
            text = "🎙️"; textSize = 18f; setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(C_GREEN); cornerRadius = 24f }
            layoutParams = LinearLayout.LayoutParams(120, -2).apply { bottomMargin = 14 }
            setOnClickListener { startVoice { spoken -> et.setText(if (digitsOnly) spoken.filter { it.isDigit() } else spoken) } }
        })
    }

    private fun renderHisab() {
        val sc = ScrollView(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 20) }
        sc.addView(box)

        val subRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("📊 Bill", "🪵 Expense", "👷 Karigar", "📈 Month").forEachIndexed { i, lbl ->
            subRow.addView(pillBtn(lbl, if (hisabSub == i) C_DARK else Color.GRAY) { hisabSub = i; renderTab() }.apply {
                textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 }
            })
        }
        box.addView(subRow)

        when (hisabSub) { 0 -> renderHisabBill(box); 1 -> renderExpenses(box); 2 -> renderKarigar(box); 3 -> renderMonthly(box) }
        contentFrame.addView(sc)
    }

    private fun renderHisabBill(box: LinearLayout) {
        val items = getArr("items"); val pays = getArr("payments"); val exps = getArr("expenses")
        val parties = mutableSetOf("ALL")
        for (i in 0 until items.length()) parties.add(items.getJSONObject(i).optString("party").ifEmpty { "General" })
        for (i in 0 until pays.length()) parties.add(pays.getJSONObject(i).optString("party").ifEmpty { "General" })

        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        topRow.addView(pillBtn("👤 $selectedParty", C_GREEN) {
            val arrP = parties.toTypedArray()
            AlertDialog.Builder(this).setTitle("Select Party").setItems(arrP) { _, w -> selectedParty = arrP[w]; renderTab() }.show()
        }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
        topRow.addView(pillBtn(if (hisabStartMs == 0L) t("all_time") else "📅 Range", C_DARK) {
            if (hisabStartMs == 0L) pickDate { s -> pickDate { e -> hisabStartMs = s; hisabEndMs = e + 86399999L; renderTab() } }
            else { hisabStartMs = 0L; hisabEndMs = Long.MAX_VALUE; renderTab() }
        }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
        box.addView(topRow)

        val matchedItems = mutableListOf<Pair<Int, JSONObject>>()
        var bill = 0; var mila = 0; var expSum = 0
        for (i in 0 until items.length()) {
            val o = items.getJSONObject(i); val pty = o.optString("party").ifEmpty { "General" }
            if ((selectedParty == "ALL" || pty == selectedParty) && o.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { matchedItems.add(i to o); bill += o.optInt("amount", 0) }
        }
        val payList = mutableListOf<Pair<Int, JSONObject>>()
        for (i in 0 until pays.length()) {
            val p = pays.getJSONObject(i); val pty = p.optString("party").ifEmpty { "General" }
            if ((selectedParty == "ALL" || pty == selectedParty) && p.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { mila += p.optInt("amount", 0); payList.add(i to p) }
        }
        for (i in 0 until exps.length()) { val e = exps.getJSONObject(i); if (e.optLong("ts", 0L) in hisabStartMs..hisabEndMs) expSum += e.optInt("amount", 0) }

        val baki = bill - mila; val profit = bill - expSum

        box.addView(cardBox(C_DARK).apply {
            addView(TextView(context).apply { text = "Party: $selectedParty | ${t("items")}: ${matchedItems.size}\n${t("bill")}: ₹$bill | ${t("mila")}: ₹$mila\n🪵 Expense: ₹$expSum | 💰 Profit: ₹$profit"; textSize = 14f; setTextColor(Color.WHITE) })
            addView(TextView(context).apply { text = "${t("baki")}: ₹$baki"; textSize = 21f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); setPadding(0, 10, 0, 0) })
        })

        box.addView(pillBtn(t("add_pay"), C_GREEN) { showPayDialog(-1, null) })
        box.addView(pillBtn("📄 Share Full PDF (WhatsApp)", C_DARK) { shareFullPdfBill(selectedParty, matchedItems, payList, bill, mila, baki) })
        box.addView(pillBtn("🔄 ${t("reset")}", C_RED) {
            AlertDialog.Builder(this).setTitle("Reset Hisab?").setMessage("Clear items & payments?")
                .setPositiveButton("Yes") { _, _ -> prefs.edit().putString("items", "[]").putString("payments", "[]").apply(); syncToCloud(); renderTab() }
                .setNegativeButton("No", null).show()
        })

        for (pair in payList.reversed()) {
            val idx = pair.first; val p = pair.second
            box.addView(cardBox(cardCol()).apply {
                val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                r.addView(TextView(context).apply { text = "💵 ₹${p.optInt("amount")} (${p.optString("party").ifEmpty { "General" }})\n${p.optString("note")} • ${p.optString("date")}"; textSize = 13f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                r.addView(TextView(context).apply { text = "✏️"; textSize = 18f; setPadding(12, 6, 12, 6); setOnClickListener { showPayDialog(idx, p) } })
                r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setPadding(10, 6, 6, 6); setOnClickListener {
                    confirmDel { val np = JSONArray(); for (j in 0 until pays.length()) if (j != idx) np.put(pays.get(j)); prefs.edit().putString("payments", np.toString()).apply(); syncToCloud(); renderTab() }
                } })
                addView(r)
            })
        }
    }

    private fun shareFullPdfBill(party: String, items: List<Pair<Int, JSONObject>>, pays: List<Pair<Int, JSONObject>>, bill: Int, mila: Int, baki: Int) {
        try {
            val pdf = PdfDocument(); var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNum).create()); var c = page.canvas
            val pTitle = Paint().apply { color = C_DARK; textSize = 20f; isFakeBoldText = true }
            val pBold = Paint().apply { color = Color.BLACK; textSize = 12f; isFakeBoldText = true }
            val pText = Paint().apply { color = Color.DKGRAY; textSize = 11f }
            val pLine = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

            val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
            c.drawText("$shop — Hisab Bill ($party)", 30f, 40f, pTitle)
            c.drawText("Date: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}   |   Items: ${items.size}", 30f, 60f, pText)
            c.drawText("Total Bill: ₹$bill   |   Received: ₹$mila   |   Balance Due: ₹$baki", 30f, 78f, pBold)
            c.drawLine(30f, 88f, 565f, 88f, pLine)

            var y = 105f
            for ((idx, o) in items) {
                if (y > 750f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNum).create()); c = page.canvas; y = 40f }
                val photos = getItemPhotos(o)
                if (photos.isNotEmpty()) b64ToBmp(photos[0])?.let { c.drawBitmap(Bitmap.createScaledBitmap(it, 60, 60, true), 30f, y, null) }
                val x = if (photos.isNotEmpty()) 102f else 30f
                val m = o.optString("model").ifEmpty { "No Model" }; val sr = o.optString("serial").ifEmpty { "-" }; val sz = o.optString("size").ifEmpty { "-" }; val amt = o.optInt("amount", 0)
                c.drawText("#${idx + 1} $m [${o.optString("status").ifEmpty { "Working" }}]", x, y + 16f, pBold)
                c.drawText("Party: ${o.optString("party").ifEmpty { "General" }} | Size: $sz | Sr: $sr", x, y + 32f, pText)
                c.drawText("Amount: ${if (amt > 0) "₹$amt" else "Pending"}  •  ${o.optString("date")}", x, y + 48f, pBold)
                c.drawLine(30f, y + 68f, 565f, y + 68f, pLine); y += 78f
            }
            if (pays.isNotEmpty()) {
                if (y > 740f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNum).create()); c = page.canvas; y = 40f }
                c.drawText("Payments Received:", 30f, y + 14f, pBold); y += 28f
                for ((_, p) in pays) {
                    if (y > 780f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNum).create()); c = page.canvas; y = 40f }
                    c.drawText("• ₹${p.optInt("amount")} (${p.optString("note")}) - ${p.optString("date")}", 36f, y, pText); y += 16f
                }
            }
            pdf.finishPage(page)

            val colUri = if (Build.VERSION.SDK_INT >= 29) MediaStore.Downloads.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external")
            val uri = contentResolver.insert(colUri, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, "ZFH_Bill_${System.currentTimeMillis()}.pdf"); put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf") })
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }; pdf.close()
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "*$shop - Hisab ($party)*\nTotal Bill: ₹$bill | Received: ₹$mila | *Balance: ₹$baki*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }, "Share PDF Bill"))
                return
            }
            pdf.close()
        } catch (_: Exception) {}
        shareWithPhotos("*ZFH Ledger ($party)*\nBill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", emptyList())
    }

    private fun shareWithPhotos(txt: String, photos: List<String>) {
        val uris = ArrayList<Uri>()
        photos.forEachIndexed { idx, b64 ->
            try {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                val cv = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "ZFH_${System.currentTimeMillis()}_$idx.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg") }
                contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)?.let { u -> contentResolver.openOutputStream(u)?.use { it.write(bytes) }; uris.add(u) }
            } catch (_: Exception) {}
        }
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply { type = "image/jpeg"; putExtra(Intent.EXTRA_STREAM, uris[0]); putExtra(Intent.EXTRA_TEXT, txt); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        } else if (uris.size > 1) {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply { type = "image/*"; putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris); putExtra(Intent.EXTRA_TEXT, txt); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        } else {
            Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, txt) }
        }
        startActivity(Intent.createChooser(intent, "Share via"))
    }

    private fun renderExpenses(box: LinearLayout) {
        val exps = getArr("expenses"); var total = 0; for (i in 0 until exps.length()) total += exps.getJSONObject(i).optInt("amount", 0)
        box.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "🪵 Total Material / Expense: ₹$total"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
        box.addView(pillBtn("+ Add Material / Expense", C_GREEN) {
            val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }
            val etN = inputBox("Item (Ply / Sunmica / Bhada)", ""); val etA = inputBox("Amount (₹)", "", InputType.TYPE_CLASS_NUMBER)
            lay.addView(etN); lay.addView(etA)
            AlertDialog.Builder(this).setTitle("Add Expense").setView(lay).setPositiveButton("Save") { _, _ ->
                val a = etA.text.toString().trim().toIntOrNull() ?: return@setPositiveButton; val ts = System.currentTimeMillis()
                exps.put(JSONObject().apply { put("note", etN.text.toString().trim()); put("amount", a); put("ts", ts); put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))) })
                prefs.edit().putString("expenses", exps.toString()).apply(); syncToCloud(); renderTab()
            }.setNegativeButton("Cancel", null).show()
        })
        for (i in (exps.length() - 1) downTo 0) {
            val e = exps.getJSONObject(i)
            box.addView(cardBox(cardCol()).apply {
                val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                r.addView(TextView(context).apply { text = "🪵 ${e.optString("note")} — ₹${e.optInt("amount")}\n${e.optString("date")}"; textSize = 14f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setOnClickListener { confirmDel {
                    val ne = JSONArray(); for (j in 0 until exps.length()) if (j != i) ne.put(exps.get(j)); prefs.edit().putString("expenses", ne.toString()).apply(); syncToCloud(); renderTab()
                } } })
                addView(r)
            })
        }
    }

    private fun renderKarigar(box: LinearLayout) {
        val kars = getArr("karigars")
        box.addView(pillBtn("+ Add Karigar (Worker)", C_GREEN) {
            val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }
            val etN = inputBox("Karigar Name", ""); val etR = inputBox("Daily Rate (₹)", "600", InputType.TYPE_CLASS_NUMBER)
            lay.addView(etN); lay.addView(etR)
            AlertDialog.Builder(this).setTitle("New Karigar").setView(lay).setPositiveButton("Save") { _, _ ->
                val n = etN.text.toString().trim(); val r = etR.text.toString().trim().toIntOrNull() ?: 0
                if (n.isNotEmpty()) { kars.put(JSONObject().apply { put("name", n); put("rate", r); put("days", 0.0); put("adv", 0) }); prefs.edit().putString("karigars", kars.toString()).apply(); syncToCloud(); renderTab() }
            }.setNegativeButton("Cancel", null).show()
        })
        for (i in 0 until kars.length()) {
            val k = kars.getJSONObject(i); val earn = (k.optDouble("days", 0.0) * k.optInt("rate", 0)).toInt(); val bal = earn - k.optInt("adv", 0)
            box.addView(cardBox(cardCol()).apply {
                addView(TextView(context).apply { text = "👷 ${k.optString("name")} (₹${k.optInt("rate")}/day)"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
                addView(TextView(context).apply { text = "Days: ${k.optDouble("days")} | Earned: ₹$earn | Adv: ₹${k.optInt("adv")} | Baki: ₹$bal"; textSize = 13f; setTextColor(subTxtCol()); setPadding(0, 6, 0, 10) })
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(pillBtn("+1 Day", C_GREEN) { k.put("days", k.optDouble("days") + 1.0); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncToCloud(); renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } })
                row.addView(pillBtn("+0.5", Color.DKGRAY) { k.put("days", k.optDouble("days") + 0.5); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncToCloud(); renderTab() }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6 } })
                row.addView(pillBtn("+Adv ₹", C_DARK) {
                    val et = inputBox("Advance (₹)", "", InputType.TYPE_CLASS_NUMBER)
                    AlertDialog.Builder(this@MainActivity).setTitle("Give Advance").setView(et).setPositiveButton("OK") { _, _ ->
                        k.put("adv", k.optInt("adv") + (et.text.toString().toIntOrNull() ?: 0)); kars.put(i, k); prefs.edit().putString("karigars", kars.toString()).apply(); syncToCloud(); renderTab()
                    }.show()
                }.apply { textSize = 11f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
                addView(row)
            })
        }
    }

    private fun renderMonthly(box: LinearLayout) {
        val fmt = SimpleDateFormat("MMM yyyy", Locale.getDefault())
        val mapBill = linkedMapOf<String, Int>(); val mapExp = linkedMapOf<String, Int>()
        val items = getArr("items"); val exps = getArr("expenses")
        for (i in 0 until items.length()) { val o = items.getJSONObject(i); val m = fmt.format(Date(o.optLong("ts", System.currentTimeMillis()))); mapBill[m] = (mapBill[m] ?: 0) + o.optInt("amount", 0) }
        for (i in 0 until exps.length()) { val e = exps.getJSONObject(i); val m = fmt.format(Date(e.optLong("ts", System.currentTimeMillis()))); mapExp[m] = (mapExp[m] ?: 0) + e.optInt("amount", 0) }
        val months = (mapBill.keys + mapExp.keys).distinct(); val maxVal = months.maxOfOrNull { mapBill[it] ?: 1 }?.coerceAtLeast(1) ?: 1
        if (months.isEmpty()) box.addView(TextView(this).apply { text = "No monthly data yet."; setTextColor(txtCol()); setPadding(16, 16, 16, 16) })
        for (m in months) {
            val b = mapBill[m] ?: 0; val e = mapExp[m] ?: 0
            box.addView(cardBox(cardCol()).apply {
                addView(TextView(context).apply { text = "📅 $m  —  Bill: ₹$b | Exp: ₹$e | Profit: ₹${b - e}"; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(if (isDark()) C_GOLD else C_DARK) })
                addView(ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply { max = maxVal; progress = b; setPadding(0, 10, 0, 0) })
            })
        }
    }

    private fun showPayDialog(idx: Int, old: JSONObject?) {
        val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 10) }
        val etP = inputBox("Party Name", old?.optString("party") ?: if (selectedParty == "ALL") "General" else selectedParty)
        val etA = inputBox("Amount (₹)", if (old != null) old.optInt("amount").toString() else "", InputType.TYPE_CLASS_NUMBER)
        val etN = inputBox("Note (Cash / UPI)", old?.optString("note") ?: "Cash")
        lay.addView(etP); lay.addView(etA); lay.addView(etN)
        AlertDialog.Builder(this).setTitle(t("add_pay")).setView(lay).setPositiveButton(t("save")) { _, _ ->
            val a = etA.text.toString().trim().toIntOrNull() ?: return@setPositiveButton
            val arr = getArr("payments"); val ts = old?.optLong("ts") ?: System.currentTimeMillis()
            val o = JSONObject().apply { put("party", etP.text.toString().trim().ifEmpty { "General" }); put("amount", a); put("note", etN.text.toString().trim()); put("date", old?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))); put("ts", ts) }
            if (idx >= 0) arr.put(idx, o) else arr.put(o)
            prefs.edit().putString("payments", arr.toString()).apply(); syncToCloud(); renderTab()
        }.setNegativeButton("Cancel", null).show()
    }

    private fun renderProfile() {
        val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 24, 32, 24) }; sc.addView(box)
        val dp = prefs.getString("user_dp", "") ?: ""
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(ImageView(context).apply { layoutParams = LinearLayout.LayoutParams(120, 120).apply { rightMargin = 20 }; setBackgroundColor(Color.LTGRAY); scaleType = ImageView.ScaleType.CENTER_CROP; if (dp.isNotEmpty()) b64ToBmp(dp)?.let { setImageBitmap(it) } })
            r.addView(TextView(context).apply { text = "${prefs.getString("user_name", "")}\n📞 ${prefs.getString("user_phone", "")}\n🏪 ${prefs.getString("user_shop", "")}"; textSize = 14f; setTextColor(txtCol()); setTypeface(null, Typeface.BOLD); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "✏️"; textSize = 20f; setOnClickListener { showRegistration() } })
            addView(r)
        })
        val curL = langs.find { it.first == (prefs.getString("lang", "hi") ?: "hi") }?.second ?: "हिंदी"
        box.addView(pillBtn("🌐 ${t("lang")}: $curL", C_GREEN) { pickLanguage { buildMainUI() } })
        box.addView(pillBtn("🌙 Dark Mode: ${if (isDark()) "ON" else "OFF"}", Color.DKGRAY) { prefs.edit().putBoolean("dark_mode", !isDark()).apply(); buildMainUI() })
        val trArr = getArr("trash")
        box.addView(pillBtn("🗑️ Trash / Restore (${trArr.length()})", Color.DKGRAY) { showTrashDialog() })
        val lk = prefs.getBoolean("lock_on", false)
        box.addView(pillBtn("🔒 ${t("lock")}: ${if (lk) "ON" else "OFF"}", Color.DKGRAY) { prefs.edit().putBoolean("lock_on", !lk).apply(); renderTab() })
        box.addView(pillBtn("📤 ${t("backup")}", C_DARK) { exportLauncher.launch("ZFH_Ledger_Backup.json") })
        box.addView(pillBtn("📥 ${t("restore")}", C_DARK) { importLauncher.launch(arrayOf("application/json", "*/*")) })
        box.addView(pillBtn("☁️ Sync Now", C_GREEN) { syncToCloud(); toast("Synced!") })
        box.addView(pillBtn("🔄 Check Update (v$APP_VER)", C_GREEN) { checkUpdate(true) })
        box.addView(pillBtn("🚪 ${t("logout")}", C_RED) { prefs.edit().remove("user_phone").apply(); showRegistration() })
        box.addView(TextView(this).apply { text = "Made by Mohammad Zubair Ansari"; textSize = 13f; gravity = Gravity.CENTER; setTextColor(if (isDark()) C_GOLD else C_DARK); setTypeface(null, Typeface.BOLD); setPadding(0, 24, 0, 12) })
        contentFrame.addView(sc)
    }

    private fun showTrashDialog() {
        val trArr = getArr("trash")
        if (trArr.length() == 0) { toast("Trash is empty"); return }
        val labels = Array(trArr.length()) { i -> val o = trArr.getJSONObject(i); "${o.optString("model").ifEmpty { "Item" }} (${o.optString("party")}) - ₹${o.optInt("amount")}" }
        AlertDialog.Builder(this).setTitle("🗑️ Tap to Restore").setItems(labels) { _, w ->
            val items = getArr("items"); items.put(trArr.getJSONObject(w))
            val nt = JSONArray(); for (j in 0 until trArr.length()) if (j != w) nt.put(trArr.get(j))
            prefs.edit().putString("items", items.toString()).putString("trash", nt.toString()).apply()
            toast("Restored!"); syncToCloud(); renderTab()
        }.setNeutralButton("Empty Trash") { _, _ -> prefs.edit().putString("trash", "[]").apply(); syncToCloud(); renderTab() }
            .setNegativeButton("Close", null).show()
    }

    private fun showPhotoZoom(photos: List<String>) {
        val d = Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        val sc = ScrollView(this).apply { setBackgroundColor(Color.BLACK) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 40, 16, 40) }
        photos.forEach { b64 ->
            col.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(-1, 900).apply { bottomMargin = 20 }
                scaleType = ImageView.ScaleType.FIT_CENTER; b64ToBmp(b64)?.let { setImageBitmap(it) }; setOnClickListener { d.dismiss() }
            })
        }
        sc.addView(col); d.setContentView(sc); d.show()
    }

    private fun startVoice(cb: (String) -> Unit) {
        pendingVoiceCb = cb
        try { voiceLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply { putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM) }) }
        catch (_: Exception) { toast("Voice not supported on this phone") }
    }

    private fun registerUserInCloud() {
        val ph = prefs.getString("user_phone", "") ?: return; if (ph.length != 10) return
        Thread {
            try {
                val u = JSONObject().apply { put("name", prefs.getString("user_name", "")); put("phone", ph); put("shop", prefs.getString("user_shop", "")); put("lang", prefs.getString("lang", "hi")); put("lastSeen", SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date())) }
                httpPut("$FB_URL/users/$ph.json", u.toString())
            } catch (_: Exception) {}
        }.start()
    }

    private fun syncToCloud() {
        val ph = prefs.getString("user_phone", "") ?: return; if (ph.length != 10) return
        Thread {
            try {
                val p = JSONObject().apply { put("name", prefs.getString("user_name", "")); put("shop", prefs.getString("user_shop", "")); put("items", getArr("items")); put("payments", getArr("payments")); put("expenses", getArr("expenses")); put("karigars", getArr("karigars")); put("trash", getArr("trash")) }
                httpPut("$FB_URL/data/$ph.json", p.toString())
            } catch (_: Exception) {}
        }.start()
    }

    private fun recoverFromCloud(ph: String, done: () -> Unit) {
        Thread {
            try {
                val res = URL("$FB_URL/data/$ph.json").readText().trim()
                if (res != "null" && res.startsWith("{")) {
                    val o = JSONObject(res); val ed = prefs.edit()
                    listOf("items", "payments", "expenses", "karigars", "trash").forEach { if (o.has(it)) ed.putString(it, o.getJSONArray(it).toString()) }
                    if (o.optString("name").isNotEmpty()) ed.putString("user_name", o.getString("name"))
                    if (o.optString("shop").isNotEmpty()) ed.putString("user_shop", o.getString("shop"))
                    ed.apply(); runOnUiThread { toast("Data Recovered!"); done() }; return@Thread
                }
            } catch (_: Exception) {}
            runOnUiThread { done() }
        }.start()
    }

    private fun httpPut(u: String, b: String) {
        val c = (URL(u).openConnection() as HttpURLConnection).apply { requestMethod = "PUT"; setRequestProperty("Content-Type", "application/json"); doOutput = true; connectTimeout = 8000 }
        c.outputStream.use { it.write(b.toByteArray()) }; c.responseCode; c.disconnect()
    }

    private fun pickLanguage(onDone: () -> Unit) = AlertDialog.Builder(this).setTitle("🌐 Language").setItems(langs.map { it.second }.toTypedArray()) { _, w -> prefs.edit().putString("lang", langs[w].first).apply(); onDone() }.show()
    private fun pickPhoto(cb: (String) -> Unit) { pendingPhotoCb = cb; AlertDialog.Builder(this).setTitle(t("photo")).setItems(arrayOf("📷 Camera", "🖼️ Gallery")) { _, w -> if (w == 0) camLauncher.launch(null) else galLauncher.launch("image/*") }.show() }
    private fun pickDate(cb: (Long) -> Unit) { val c = Calendar.getInstance(); DatePickerDialog(this, { _, y, m, d -> cb(Calendar.getInstance().apply { set(y, m, d, 0, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis) }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show() }
    private fun confirmDel(yes: () -> Unit) = AlertDialog.Builder(this).setTitle("Delete?").setPositiveButton("Yes") { _, _ -> yes() }.setNegativeButton("No", null).show()
    private fun getArr(k: String) = try { JSONArray(prefs.getString(k, "[]")) } catch (_: Exception) { JSONArray() }
    private fun bmpToB64(b: Bitmap): String { val sc = Bitmap.createScaledBitmap(b, 360, (b.height * 360f / b.width).toInt().coerceAtLeast(1), true); val out = ByteArrayOutputStream(); sc.compress(Bitmap.CompressFormat.JPEG, 55, out); return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP) }
    private fun b64ToBmp(s: String) = try { val b = Base64.decode(s, Base64.DEFAULT); BitmapFactory.decodeByteArray(b, 0, b.size) } catch (_: Exception) { null }
    private fun pillBtn(txt: String, col: Int, click: () -> Unit) = Button(this).apply { text = txt; setTextColor(Color.WHITE); isAllCaps = false; textSize = 14f; background = GradientDrawable().apply { setColor(col); cornerRadius = 40f }; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }; setOnClickListener { click() } }
    private fun cardBox(col: Int) = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(26, 22, 26, 22); background = GradientDrawable().apply { setColor(col); cornerRadius = 26f }; elevation = 4f; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 16 } }
    private fun inputBox(h: String, v: String, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
        hint = h; setText(v); inputType = type; setTextColor(txtCol()); setHintTextColor(Color.GRAY); setPadding(26, 22, 26, 22)
        background = GradientDrawable().apply { setColor(cardCol()); cornerRadius = 22f; setStroke(2, Color.GRAY) }
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
    }
    private fun applyInsets(v: View, i: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= 30) { val b = i.getInsets(WindowInsets.Type.systemBars()); v.setPadding(b.left, b.top, b.right, b.bottom) }
        else { @Suppress("DEPRECATION") v.setPadding(i.systemWindowInsetLeft, i.systemWindowInsetTop, i.systemWindowInsetRight, i.systemWindowInsetBottom) }
        return i
    }
    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_SHORT).show()
}
