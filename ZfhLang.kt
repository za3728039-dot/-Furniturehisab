package com.example.furniturehisab

import android.app.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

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
            "1️⃣ मोबाइल नंबर (Auto-Fix)" to "अपना 10-अंक का नंबर डालें — अगर 91 या +91 (12 अंक) भी डल जाए तो ऐप खुद आख़िरी 10 अंक ले लेगा।",
            "2️⃣ 4-Digit PIN सुरक्षा" to "अपना 4-अंक का गुप्त PIN बनाएं। बिना सही PIN के कोई आपका डेटा नहीं खोल सकता (3 गलत कोशिशों पर 15-मिनट लॉक)।",
            "3️⃣ Security Answer & Forgot PIN" to "अपना शहर या पसंदीदा नाम लिखें — PIN भूलने पर '🔑 Forgot PIN?' से खुद तुरंत नया PIN बना सकते हैं।"
        ) else listOf(
            "1. Mobile (Auto-Fix)" to "Enter your 10-digit mobile — even if you enter 91/+91 (12 digits), the app auto-fixes it.",
            "2. 4-Digit PIN Lock" to "Set your secret 4-digit PIN. 3 wrong attempts lock login for 15 mins for safety.",
            "3. Security Answer" to "Set a secret answer (City/Pet) to reset a forgotten PIN anytime via '🔑 Forgot PIN?'."
        )
        val s = regSteps[step.coerceIn(0, regSteps.lastIndex)]
        val dlg = AlertDialog.Builder(this).setTitle(s.first).setMessage(s.second)
        if (step < regSteps.lastIndex) dlg.setPositiveButton("Next (${step + 1}/${regSteps.size}) →") { _, _ -> showHelp(step + 1) }
        else dlg.setPositiveButton("Finish ✅", null)
        dlg.setNegativeButton("Skip", null).show(); return
    }
    data class TourStep(val tab: Int, val sub: Int, val title: String, val desc: String)
    val steps = if (hi) listOf(
        TourStep(0, -1, "🏠 1. Home और समरी", "ऊपर '+ नया फर्नीचर जोड़ें' बटन से काम जोड़ें। नीचे कुल आइटम व बिल और हर काम का कार्ड दिखता है।"),
        TourStep(0, 10, "📷 2. Multi-Photo और ⋮ (Mic)", "एक साथ कई फोटो जोड़ें। Model No., Size और Amount के आगे '⋮' दबाकर 🎙️ बोलकर भरें, Clear या Paste करें।"),
        TourStep(0, 10, "⚙️ 3. More Options (Auto Rate)", "नीचे 'More Options' में ऑटो Serial (1,2,3..), Party Name, Sq.Ft Rate से ऑटो दाम और Status (Working/Ready/Delivered) चुनें।"),
        TourStep(0, -1, "📤 4. Zoom, Edit, WhatsApp और Trash", "फोटो पर टैप करके Fullscreen Zoom करें। कार्ड से ✏️ Edit, 📤 WhatsApp शेयर या 🗑️ Trash में भेजें।"),
        TourStep(1, -1, "🧮 5. Pro Calculator", "ZFH लोगो वाला कैलकुलेटर — ऊपर 📋 Copy से उत्तर कॉपी करें और 🕒 History में पुराने हिसाब देखें (ऐप बंद करने पर भी सेव)।"),
        TourStep(2, -1, "🔍 6. 1-Second Search", "मॉडल नंबर, सीरियल, साइज, पार्टी नाम, Status या तारीख लिखकर कोई भी ऑर्डर तुरंत खोजें।"),
        TourStep(3, 0, "📊 7. Party Bill, PDF और Reminder", "Party व तारीख चुनें। 💵 पेमेंट जोड़ें, 📄 Photo वाला PDF बिल (PAID/BAKI मुहर सहित) और 📲 Baki Reminder भेजें।"),
        TourStep(3, 1, "🪵 8. Expense और Net Profit", "प्लाई, सनमाइका या भाड़े का खर्चा लिखें — Bill में अपने आप आपका असली Net Profit दिखेगा।"),
        TourStep(3, 2, "👷 9. Karigar हाज़िरी और एडवांस", "कारीगर जोड़ें, '+1 Day' / '+0.5' हाज़िरी और '+Adv ₹' एडवांस लिखें। कार्ड पर ✏️ Edit और 🗑️ Delete भी है।"),
        TourStep(3, 3, "📈 10. Monthly Graph रिपोर्ट", "हर महीने की कमाई, खर्चा और कुल मुनाफ़ा बार-ग्राफ के साथ एक नज़र में देखें।"),
        TourStep(4, -1, "⚙️ 11. Profile, 9 भाषाएं & Backup", "9 भाषाएं (🌐), 🌙 Dark Mode, 🔒 स्क्रीन लॉक, 🗑️ Trash से रीस्टोर, JSON बैकअप और 🔄 App Update सब यहाँ है!")
    ) else listOf(
        TourStep(0, -1, "🏠 1. Home & Summary", "Tap '+ Add Furniture' at the top to add work. View total items, bill & order cards below."),
        TourStep(0, 10, "📷 2. Multi-Photo & ⋮ (Mic)", "Add multiple photos. Tap '⋮' beside Model, Size or Amount for 🎙️ Voice Fill, Clear or Paste."),
        TourStep(0, 10, "⚙️ 3. More Options (Auto Rate)", "Expand 'More Options' for auto Serial, Party Name, Sq.Ft Rate auto-calc & Status."),
        TourStep(0, -1, "📤 4. Zoom, Edit, Share & Trash", "Tap photo to Zoom. Use ✏️ Edit, 📤 WhatsApp Share or 🗑️ move safely to Trash."),
        TourStep(1, -1, "🧮 5. Pro Calculator", "ZFH watermark calculator with 📋 Copy and persistent 🕒 History saved on your phone."),
        TourStep(2, -1, "🔍 6. Instant Search", "Search any item in 1 second by Model, Serial, Size, Party, Status or Date."),
        TourStep(3, 0, "📊 7. Party Bill, PDF & Reminder", "Filter by Party/Date, add payments, share 📄 PDF Bill (with PAID/BAKI stamp) & 📲 Baki Reminder."),
        TourStep(3, 1, "🪵 8. Expenses & Net Profit", "Log plywood/transport expenses to see your real Net Profit automatically."),
        TourStep(3, 2, "👷 9. Karigar Attendance", "Track daily attendance (+1 Day / +0.5), advances (+Adv ₹), and ✏️ Edit / 🗑️ Delete workers."),
        TourStep(3, 3, "📈 10. Monthly Report", "View month-by-month billing, expenses & profit bars at a glance."),
        TourStep(4, -1, "⚙️ 11. Profile, 9 Languages & Backup", "Switch 9 Languages, 🌙 Dark Mode, 🔒 Lock, restore 🗑️ Trash, JSON Backup & 🔄 Updates!")
    )
    val cur = steps[step.coerceIn(0, steps.lastIndex)]
    if (cur.sub == 10) { isAdding = true; currentTab = 0 }
    else { isAdding = false; currentTab = cur.tab; if (cur.sub >= 0) hisabSub = cur.sub }
    renderTab()
    val d = Dialog(this, android.R.style.Theme_Translucent_NoTitleBar)
    val ov = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Color.argb(175, 0, 0, 0)); setPadding(32, 40, 32, 125)
    }
    val card = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; setPadding(32, 28, 32, 24)
        background = GradientDrawable().apply { setColor(C_DARK); cornerRadius = 32f; setStroke(4, C_GOLD) }
    }
    card.addView(TextView(this).apply { text = cur.title; textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) })
    card.addView(TextView(this).apply { text = cur.desc; textSize = 14f; setTextColor(Color.WHITE); setPadding(0, 10, 0, 20) })
    val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    btns.addView(pillBtn("Skip", Color.DKGRAY) { d.dismiss(); isAdding = false; currentTab = 0; buildUI() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 10 } })
    val nxtTxt = if (step < steps.lastIndex) "Next (${step + 1}/${steps.size}) →" else "Finish ✅"
    btns.addView(pillBtn(nxtTxt, C_GREEN) {
        d.dismiss()
        if (step < steps.lastIndex) showHelp(step + 1) else { isAdding = false; currentTab = 0; buildUI() }
    }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1.5f) })
    card.addView(btns)
    val ptr = TextView(this).apply { text = "👇"; textSize = 24f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 0) }
    ov.addView(card); ov.addView(ptr)
    ov.setOnClickListener { d.dismiss(); if (step < steps.lastIndex) showHelp(step + 1) else { isAdding = false; currentTab = 0; buildUI() } }
    d.setContentView(ov); d.show()
}
