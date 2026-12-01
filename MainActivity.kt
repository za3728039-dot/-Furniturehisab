package com.example.furniturehisab

import android.app.*
import android.content.*
import android.database.Cursor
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

    private val APP_VER = 7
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
    private val calcHistory = mutableListOf<String>()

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
                            .setMessage("ZFH Ledger का नया वर्ज़न आ गया है! ऐप के अंदर ही डाउनलोड और इंस्टॉल करें?")
                            .setPositiveButton("Update Now") { _, _ -> updateDialogShowing = false; downloadAndInstallInApp(dl, latest) }
                            .setNegativeButton("Later") { _, _ -> updateDialogShowing = false }
                            .setOnDismissListener { updateDialogShowing = false }.show()
                    } else if (manual) toast("App is up to date (v$APP_VER)!")
                }
            } catch (_: Exception) { if (manual) runOnUiThread { toast("No updates found") } }
        }.start()
    }

    private fun downloadAndInstallInApp(dlUrl: String, ver: Int) {
        try {
            val dm = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val req = DownloadManager.Request(Uri.parse(dlUrl))
                .setTitle("ZFH Ledger v$ver").setDescription("Downloading update...")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_
                                           
