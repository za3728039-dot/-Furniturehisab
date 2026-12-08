package com.example.furniturehisab

import android.app.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import java.util.Locale

val ZFH_LANGS = listOf("en" to "English", "hi" to "हिंदी", "mr" to "मराठी", "gu" to "ગુજરાતી", "pa" to "ਪੰਜਾਬੀ", "bn" to "বাংলা", "ta" to "தமிழ்", "te" to "తెలుగు", "ur" to "اردو")
val ZFH_TR = mapOf(
        "en" to mapOf("home" to "Home", "search" to "Search", "calc" to "Calc", "hisab" to "Hisab", "profile" to "Profile", "items" to "Items", "bill" to "Bill", "mila" to "Received", "baki" to "Balance", "add_pay" to "+ Payment", "reset" to "Reset", "all" to "All Time", "save" to "Save", "login" to "Continue / Recover", "lang" to "Language", "lock" to "Lock", "bk" to "Export Backup", "rs" to "Restore Backup", "out" to "Logout", "ph" to "Add Photo", "af" to "+ Add Furniture", "exp" to "Expense", "kar" to "Karigar", "mon" to "Month", "dm" to "Dark Mode", "tr" to "Trash", "pdf" to "Share PDF", "upd" to "Check Update"),
        "hi" to mapOf("home" to "होम", "search" to "खोजें", "calc" to "कैलकुलेटर", "hisab" to "हिसाब", "profile" to "प्रोफ़ाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिला", "baki" to "बाकी", "add_pay" to "+ पैसा मिला", "reset" to "नया हिसाब", "all" to "पूरा", "save" to "सेव करें", "login" to "लॉगिन / डेटा वापस लाएं", "lang" to "भाषा", "lock" to "स्क्रीन लॉक", "bk" to "बैकअप", "rs" to "रीस्टोर", "out" to "लॉगआउट", "ph" to "फोटो जोड़ें", "af" to "+ नया फर्नीचर जोड़ें", "exp" to "खर्चा", "kar" to "कारीगर", "mon" to "महीना", "dm" to "डार्क मोड", "tr" to "कचरा/रीस्टोर", "pdf" to "PDF बिल भेजें", "upd" to "अपडेट चेक करें"),
        "mr" to mapOf("home" to "होम", "search" to "शोधा", "calc" to "कॅल्क्युलेटर", "hisab" to "हिशोब", "profile" to "प्रोफाइल", "items" to "काम", "bill" to "बिल", "mila" to "मिळाले", "baki" to "बाकी", "add_pay" to "+ पैसे", "reset" to "नवीन", "all" to "संपूर्ण", "save" to "सेव्ह", "login" to "लॉगिन / परत", "lang" to "भाषा", "lock" to "लॉक", "bk" to "बॅकअप", "rs" to "रिस्टोअर", "out" to "लॉगआउट", "ph" to "फोटो", "af" to "+ नवीन फर्निचर", "exp" to "खर्च", "kar" to "कारागीर", "mon" to "महिना", "dm" to "डार्क मोड", "tr" to "ट्रॅश", "pdf" to "PDF पाठवा", "upd" to "अपडेट"),
        "gu" to mapOf("home" to "હોમ", "search" to "શોધો", "calc" to "કેલ્ક્યુલેટર", "hisab" to "હિસાબ", "profile" to "પ્રોફાઇલ", "items" to "કામ", "bill" to "બિલ", "mila" to "મળ્યા", "baki" to "બાકી", "add_pay" to "+ પૈસા", "reset" to "નવું", "all" to "બધું", "save" to "સેવ", "login" to "લોગિન / રિકવર", "lang" to "ભાષા", "lock" to "લોક", "bk" to "બેકઅપ", "rs" to "રિસ્ટોર", "out" to "લોગઆઉટ", "ph" to "ફોટો", "af" to "+ ફર્નિચર ઉમેરો", "exp" to "ખર્ચ", "kar" to "કારીગર", "mon" to "મહિનો", "dm" to "ડાર્ક મોડ", "tr" to "ટ્રેશ", "pdf" to "PDF શેર", "upd" to "અપડેટ"),
        "pa" to mapOf("home" to "ਹੋਮ", "search" to "ਖੋਜੋ", "calc" to "ਕੈਲਕ", "hisab" to "ਹਿਸਾਬ", "profile" to "ਪ੍ਰੋਫਾਈਲ", "items" to "ਕੰਮ", "bill" to "ਬਿੱਲ", "mila" to "ਮਿਲੇ", "baki" to "ਬਾਕੀ", "add_pay" to "+ ਪੈਸੇ", "reset" to "ਨਵਾਂ", "all" to "ਸਾਰਾ", "save" to "ਸੇਵ", "login" to "ਲੌਗਇਨ", "lang" to "ਭਾਸ਼ਾ", "lock" to "ਲੌਕ", "bk" to "ਬੈਕਅੱਪ", "rs" to "ਰੀਸਟੋਰ", "out" to "ਲੌਗਆਉਟ", "ph" to "ਫੋਟੋ", "af" to "+ ਫਰਨੀਚਰ", "exp" to "ਖਰਚਾ", "kar" to "ਕਾਰੀਗਰ", "mon" to "ਮਹੀਨਾ", "dm" to "ਡਾਰਕ ਮੋਡ", "tr" to "ਟਰੈਸ਼", "pdf" to "PDF ਭੇਜੋ", "upd" to "ਅੱਪਡੇਟ"),
        "bn" to mapOf("home" to "হোম", "search" to "খুঁজুন", "calc" to "ক্যালক", "hisab" to "হিসাব", "profile" to "প্রোফাইল", "items" to "কাজ", "bill" to "বিল", "mila" to "জমা", "baki" to "বাকি", "add_pay" to "+ টাকা", "reset" to "নতুন", "all" to "সব", "save" to "সেভ", "login" to "লগইন", "lang" to "ভাষা", "lock" to "লক", "bk" to "ব্যাকআপ", "rs" to "রিস্টোর", "out" to "লগআউট", "ph" to "ছবি", "af" to "+ ফার্নিচার", "exp" to "খরচ", "kar" to "কারিগর", "mon" to "মাস", "dm" to "ডার্ক মোড", "tr" to "ট্র্যাশ", "pdf" to "PDF শেয়ার", "upd" to "আপডেট"),
        "ta" to mapOf("home" to "முகப்பு", "search" to "தேடு", "calc" to "கணிப்பான்", "hisab" to "கணக்கு", "profile" to "சுயவிவரம்", "items" to "வேலை", "bill" to "பில்", "mila" to "பெற்றது", "baki" to "பாக்கி", "add_pay" to "+ பணம்", "reset" to "புதிய", "all" to "முழு", "save" to "சேமி", "login" to "உள்நுழை", "lang" to "மொழி", "lock" to "பூட்டு", "bk" to "காப்பு", "rs" to "மீட்டமை", "out" to "வெளியேறு", "ph" to "புகைப்படம்", "af" to "+ சேர்", "exp" to "செலவு", "kar" to "தொழிலாளி", "mon" to "மாதம்", "dm" to "இருண்ட பயன்முறை", "tr" to "குப்பை", "pdf" to "PDF பகிர்", "upd" to "புதுப்பிப்பு"),
        "te" to mapOf("home" to "హోమ్", "search" to "వెతుకు", "calc" to "క్యాలిక్యులేటర్", "hisab" to "లెక్క", "profile" to "ప్రొఫైల్", "items" to "పని", "bill" to "బిల్లు", "mila" to "వచ్చింది", "baki" to "బాకీ", "add_pay" to "+ డబ్బు", "reset" to "కొత్త", "all" to "అన్నీ", "save" to "సేవ్", "login" to "లాగిన్", "lang" to "భాష", "lock" to "లాక్", "bk" to "బ్యాకప్", "rs" to "రీస్టోర్", "out" to "లాగౌట్", "ph" to "ఫోటో", "af" to "+ జోడించు", "exp" to "ఖర్చు", "kar" to "పనివాళ్ళు", "mon" to "నెల", "dm" to "డార్క్ మోడ్", "tr" to "ట్రాష్", "pdf" to "PDF షేర్", "upd" to "అప్‌డేట్"),
        "ur" to mapOf("home" to "ہوم", "search" to "تلاش", "calc" to "کیلکولیٹر", "hisab" to "حساب", "profile" to "پروفائل", "items" to "کام", "bill" to "بل", "mila" to "وصول", "baki" to "باقی", "add_pay" to "+ پیسے", "reset" to "نیا", "all" to "مکمل", "save" to "محفوظ", "login" to "لاگ ان", "lang" to "زبان", "lock" to "لاک", "bk" to "بیک اپ", "rs" to "ریسٹور", "out" to "لاگ آؤٹ", "ph" to "تصویر", "af" to "+ فرنیچر", "exp" to "خرچہ", "kar" to "کاریگر", "mon" to "مہینہ", "dm" to "ڈارک موڈ", "tr" to "ٹریش", "pdf" to "PDF شیئر", "upd" to "اپڈیٹ")
    )

fun MainActivity.t(k: String) = ZFH_TR[prefs.getString("lang", "hi") ?: "hi"]?.get(k) ?: ZFH_TR["en"]?.get(k) ?: k
fun MainActivity.pickLang(d: () -> Unit) = AlertDialog.Builder(this).setTitle("🌐 Language").setItems(ZFH_LANGS.map { it.second }.toTypedArray()) { _, w -> prefs.edit().putString("lang", ZFH_LANGS[w].first).apply(); d() }.show()

fun MainActivity.showHelp(step: Int = 0) {
    val hi = (prefs.getString("lang", "hi") ?: "hi") == "hi"
    if ((prefs.getString("user_phone", "") ?: "").length != 10) {
        val regSteps = if (hi) listOf(
            "1️⃣ मोबाइल नंबर (Auto-Fix)" to "अपना 10-अंक का नंबर डालें — 91 या +91 (12 अंक) भी डल जाए तो ऐप खुद आख़िरी 10 अंक ले लेगा।",
            "2️⃣ 4-Digit PIN & Security" to "अपना 4-अंक का PIN और Security Answer (शहर/नाम) डालें। PIN भूलने पर '🔑 Forgot PIN?' से खुद रीसेट होगा।"
        ) else listOf(
            "1. Mobile (Auto-Fix)" to "Enter 10-digit mobile — 91/+91 (12 digits) auto-fixes cleanly.",
            "2. 4-Digit PIN & Security" to "Set 4-digit PIN & Security Answer to reset PIN anytime via '🔑 Forgot PIN?'."
        )
        val s = regSteps[step.coerceIn(0, regSteps.lastIndex)]
        val dlg = AlertDialog.Builder(this).setTitle(s.first).setMessage(s.second)
        if (step < regSteps.lastIndex) dlg.setPositiveButton("Next (${step + 1}/${regSteps.size}) →") { _, _ -> showHelp(step + 1) }
        else dlg.setPositiveButton("Finish ✅", null)
        dlg.setNegativeButton("Skip", null).show(); return
    }
    data class TourStep(val tab: Int, val sub: Int, val top: Boolean, val pad: Int, val title: String, val desc: String)
    val steps = if (hi) listOf(
        TourStep(0, -1, true, 270, "🏠 1. Home — यहाँ काम जोड़ें और देखें", "ऊपर '+ नया फर्नीचर जोड़ें' दबाकर नया ऑर्डर जोड़ें। नीचे कुल आइटम व बिल और हर काम का कार्ड दिखता है — फोटो पर टैप से Zoom, ✏️ Edit, 📤 WhatsApp और 🗑️ Trash होता है।"),
        TourStep(0, 10, false, 110, "📷 2. काम, Size और Amount कैसे भरें", "ऊपर से कई फोटो जोड़ें। Model में फर्नीचर का नाम/नंबर (जैसे Almirah 101), Size में लंबाई-चौड़ाई (जैसे 6x4) और Amount में कुल रुपये लिखें — या बॉक्स के ⋮ पर दबाकर 🎙️ बोलकर भी भर सकते हैं। नीचे More Options में Serial, Party, Sq.Ft Rate व Status चुनकर Save दबाएं।"),
        TourStep(1, -1, false, 130, "🧮 3. Calculator — तेज़ हिसाब लगाएं", "यहाँ अपने काम का तुरंत हिसाब जोड़ें-घटाएं। ऊपर '📋 Copy' से उत्तर कॉपी होता है और '🕒 History' में पुराने सारे हिसाब सेव रहते हैं।"),
        TourStep(2, -1, true, 270, "🔍 4. Search Bar — 1 सेकंड में खोजें", "ऊपर इस बॉक्स में मॉडल नंबर, सीरियल, साइज, पार्टी नाम या तारीख लिखकर 'Go' दबाएं — आपका ऑर्डर तुरंत सामने आ जाएगा।"),
        TourStep(3, 0, true, 270, "💰 5. Hisab — पूरा बिज़नेस कंट्रोल", "इन 4 टैब से पूरा बिज़नेस संभालें:\n• 📊 Bill: पेमेंट जोड़ें, 📄 PDF बिल व 📲 Baki Reminder भेजें\n• 🪵 Expense: खर्चा लिखें और असली मुनाफ़ा देखें\n• 👷 Karigar: हाज़िरी (+1/0.5) और एडवांस\n• 📈 Month: हर महीने का ग्राफ"),
        TourStep(4, -1, false, 130, "⚙️ 6. Profile — सुरक्षा और बैकअप", "यहाँ इन बटनों से ये काम होंगे:\n• ☁️ Cloud Backup: पूरा डेटा फोटो सहित सेव\n• 🌐 Language: 9 भाषाएं | 🌙 Dark Mode\n• 🔒 Screen Lock | 🗑️ Trash से डिलीट काम वापस\n• 💾 Export/Restore Backup और 🔄 Update")
    ) else listOf(
        TourStep(0, -1, true, 270, "🏠 1. Home — Add & Manage Work", "Tap '+ Add Furniture' above to add orders. Below you see total summary and cards with Photo Zoom, ✏️ Edit, 📤 Share & 🗑️ Trash."),
        TourStep(0, 10, false, 110, "📷 2. How to Fill Model, Size & Amount", "Add multiple photos at top. Enter Model (e.g. Almirah 101), Size (e.g. 6x4) & total Amount in ₹ (or tap ⋮ for 🎙️ Mic). Open More Options for Serial, Party, Sq.Ft Rate & Status, then Save."),
        TourStep(1, -1, false, 130, "🧮 3. Pro Calculator", "Calculate fast here. Tap '📋 Copy' to copy result and '🕒 History' to view saved calculations."),
        TourStep(2, -1, true, 270, "🔍 4. Search Bar — Find Instantly", "Type Model, Serial, Size, Party or Date in this box above and tap 'Go' to find any order in 1 second."),
        TourStep(3, 0, true, 270, "💰 5. Hisab — Full Business Control", "Use these 4 tabs above:\n• 📊 Bill: Payments, 📄 PDF Bill & 📲 Baki Reminder\n• 🪵 Expense: Log costs & Net Profit\n• 👷 Karigar: Attendance & Advances\n• 📈 Month: Monthly Profit Graph"),
        TourStep(4, -1, false, 130, "⚙️ 6. Profile — Backup & Settings", "Here you can:\n• ☁️ Cloud Backup (saves data + photos)\n• 🌐 9 Languages | 🌙 Dark Mode | 🔒 Lock\n• 🗑️ Restore Trash | 💾 Export/Restore JSON")
    )
    val cur = steps[step.coerceIn(0, steps.lastIndex)]
    if (cur.sub == 10) { isAdding = true; currentTab = 0 }
    else { isAdding = false; currentTab = cur.tab; if (cur.sub >= 0) hisabSub = cur.sub }
    renderTab()
    val d = Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
    var ttsReady = false
    var wantSpeak = false
    var tts: TextToSpeech? = null
    val speakNow = {
        val clean = Regex("[^\\p{L}\\p{M}\\p{N}\\p{P}\\p{Z}]").replace("${cur.title}. ${cur.desc}", " ")
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "zfh_tour")
    }
    tts = TextToSpeech(this) { st ->
        if (st == TextToSpeech.SUCCESS) {
            tts?.language = if (hi) Locale("hi", "IN") else Locale.ENGLISH
            tts?.setSpeechRate(0.95f)
            ttsReady = true
            if (wantSpeak) { wantSpeak = false; speakNow() }
        }
    }
    d.setOnDismissListener { tts?.stop(); tts?.shutdown() }
    val ov = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = (if (cur.top) Gravity.TOP else Gravity.BOTTOM) or Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.argb(165, 0, 0, 0))
        setPadding(28, if (cur.top) cur.pad else 40, 28, if (cur.top) 40 else cur.pad)
    }
    val ptr = TextView(this).apply { text = "👆"; textSize = 28f; gravity = Gravity.CENTER; setPadding(0, 0, 0, 6) }
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(30, 24, 30, 22)
        background = GradientDrawable().apply { setColor(C_DARK); cornerRadius = 30f; setStroke(4, C_GOLD) }
    }
    val hdr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    hdr.addView(TextView(this).apply { text = cur.title; textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
    hdr.addView(TextView(this).apply {
        text = "🔊"; textSize = 18f; setTextColor(Color.WHITE); setPadding(22, 10, 22, 10)
        background = GradientDrawable().apply { setColor(C_GREEN); cornerRadius = 50f }
        setOnClickListener {
            if (tts?.isSpeaking == true) tts?.stop()
            else if (ttsReady) speakNow()
            else { wantSpeak = true; toast("🔊...") }
        }
    })
    card.addView(hdr)
    card.addView(TextView(this).apply { text = cur.desc; textSize = 13.5f; setTextColor(Color.WHITE); setPadding(0, 12, 0, 18) })
    val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    btns.addView(pillBtn("Skip", Color.DKGRAY) { d.dismiss(); isAdding = false; currentTab = 0; buildUI() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 10 } })
    val nxtTxt = if (step < steps.lastIndex) "Next (${step + 1}/${steps.size}) →" else "Finish ✅"
    btns.addView(pillBtn(nxtTxt, C_GREEN) {
        d.dismiss()
        if (step < steps.lastIndex) showHelp(step + 1) else { isAdding = false; currentTab = 0; buildUI() }
    }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1.5f) })
    card.addView(btns)
    ov.addView(ptr); ov.addView(card)
    ov.setOnClickListener { d.dismiss(); if (step < steps.lastIndex) showHelp(step + 1) else { isAdding = false; currentTab = 0; buildUI() } }
    d.setContentView(ov); d.show()
}
