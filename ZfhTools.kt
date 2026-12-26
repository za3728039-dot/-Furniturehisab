package com.example.furniturehisab

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.MediaStore
import android.text.InputType
import android.view.Gravity
import android.widget.*
import org.json.*
import java.text.SimpleDateFormat
import java.util.*

fun MainActivity.renderHisab() {
    val sc = ScrollView(this); val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 20, 24, 20) }; sc.addView(box)
    val sub = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    listOf("📊 ${t("bill")}", "🪵 ${t("exp")}", "👷 ${t("kar")}", "📈 ${t("mon")}").forEachIndexed { i, lbl ->
        val active = hisabSub == i
        sub.addView(pillBtn(lbl, if (active) C_DARK else (if (isDark()) Color.parseColor("#18221D") else Color.GRAY)) { hisabSub = i; renderTab() }.apply {
            textSize = 11f
            setTextColor(if (active) C_GOLD else Color.WHITE)
            background = GradientDrawable().apply { setColor(if (active) C_DARK else (if (isDark()) Color.parseColor("#18221D") else Color.GRAY)); cornerRadius = 32f; if (active) setStroke(2, C_GOLD) }
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 6; bottomMargin = 14 }
        })
    }
    box.addView(sub); when (hisabSub) { 0 -> renderBill(box); 1 -> renderExp(box); 2 -> renderKarigarTab(box); 3 -> renderMon(box) }; contentFrame.addView(sc)
}

fun MainActivity.renderBill(box: LinearLayout) {
    val items = getArr("items"); val pays = getArr("payments"); val exps = getArr("expenses")
    val parties = mutableSetOf("ALL"); for (i in 0 until items.length()) parties.add(items.getJSONObject(i).optString("party").ifEmpty { "General" }); for (i in 0 until pays.length()) parties.add(pays.getJSONObject(i).optString("party").ifEmpty { "General" })
    val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    top.addView(pillBtn("👤 $selectedParty", C_GREEN) { val ap = parties.toTypedArray(); AlertDialog.Builder(this).setTitle("Party").setItems(ap) { _, w -> selectedParty = ap[w]; renderTab() }.show() }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
    top.addView(pillBtn(if (hisabStartMs == 0L) t("all") else "📅 Range", C_DARK) { if (hisabStartMs == 0L) pickDate { s -> pickDate { e -> hisabStartMs = s; hisabEndMs = e + 86399999L; renderTab() } } else { hisabStartMs = 0L; hisabEndMs = Long.MAX_VALUE; renderTab() } }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
    box.addView(top)
    val mItems = mutableListOf<Pair<Int, JSONObject>>(); var bill = 0; var mila = 0; var expS = 0
    for (i in 0 until items.length()) { val o = items.getJSONObject(i); if ((selectedParty == "ALL" || o.optString("party").ifEmpty { "General" } == selectedParty) && o.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { mItems.add(i to o); bill += o.optInt("amount", 0) } }
    val pList = mutableListOf<Pair<Int, JSONObject>>()
    for (i in 0 until pays.length()) { val p = pays.getJSONObject(i); if ((selectedParty == "ALL" || p.optString("party").ifEmpty { "General" } == selectedParty) && p.optLong("ts", 0L) in hisabStartMs..hisabEndMs) { mila += p.optInt("amount", 0); pList.add(i to p) } }
    for (i in 0 until exps.length()) { val e = exps.getJSONObject(i); if (e.optLong("ts", 0L) in hisabStartMs..hisabEndMs) expS += e.optInt("amount", 0) }
    val baki = bill - mila
    box.addView(cardBox(C_DARK).apply {
        addView(TextView(context).apply { text = "Party: $selectedParty | ${t("items")}: ${mItems.size}\n${t("bill")}: ₹$bill | ${t("mila")}: ₹$mila\n🪵 ${t("exp")}: ₹$expS | 💰 Profit: ₹${bill - expS}"; textSize = 14f; setTextColor(Color.WHITE) })
        addView(TextView(context).apply { text = "${t("baki")}: ₹$baki"; textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD); setPadding(0, 10, 0, 0) })
    })
    box.addView(pillBtn(t("add_pay"), C_GREEN) { showPay(-1, null) })
    box.addView(pillBtn("📄 ${t("pdf")}", C_DARK) { sharePdf(selectedParty, mItems, pList, bill, mila, baki) })
    if (baki > 0) {
        val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
        box.addView(pillBtn("📲 Baki Reminder (₹$baki)", Color.parseColor("#128C7E")) {
            val msg = "नमस्ते ${if (selectedParty == "ALL") "" else selectedParty},\n*$shop* का आपका हिसाब:\nकुल बिल: ₹$bill\nमिला: ₹$mila\n*बाकी बकाया: ₹$baki*\nकृपया समय पर भुगतान करें। धन्यवाद!"
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }, "Send Reminder"))
        })
    }
    box.addView(pillBtn("🔄 ${t("reset")}", C_RED) { AlertDialog.Builder(this).setTitle("Reset?").setPositiveButton("Yes") { _, _ -> prefs.edit().putString("items", "[]").putString("payments", "[]").apply(); syncCloud(); renderTab() }.setNegativeButton("No", null).show() })
    for ((idx, p) in pList.reversed()) {
        val note = p.optString("note").ifEmpty { "Cash" }
        val icon = if (note.contains("Online", true) || note.contains("UPI", true)) "📱" else "💵"
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(context).apply { text = "$icon ₹${p.optInt("amount")} (${p.optString("party").ifEmpty { "General" }})\n$note • ${p.optString("date")}"; textSize = 13.5f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "✏️"; textSize = 18f; setPadding(12, 6, 12, 6); setOnClickListener { showPay(idx, p) } })
            r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setPadding(10, 6, 6, 6); setOnClickListener { confirmDel { val np = JSONArray(); for (j in 0 until pays.length()) if (j != idx) np.put(pays.get(j)); prefs.edit().putString("payments", np.toString()).apply(); syncCloud(); renderTab() } } })
            addView(r)
        })
    }
}

fun MainActivity.sharePdf(party: String, items: List<Pair<Int, JSONObject>>, pays: List<Pair<Int, JSONObject>>, bill: Int, mila: Int, baki: Int) {
    try {
        val pdf = PdfDocument(); var pn = 1; var page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, pn).create()); var c = page.canvas
        val pGold = Paint().apply { color = Color.parseColor("#D4AF37"); style = Paint.Style.STROKE; strokeWidth = 2.5f }
        val pGoldThin = Paint().apply { color = Color.parseColor("#D4AF37"); style = Paint.Style.STROKE; strokeWidth = 1f }
        val pWm = Paint().apply { color = Color.argb(18, 11, 70, 40); textSize = 64f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        fun decor(cv: Canvas) {
            cv.drawRect(14f, 14f, 581f, 828f, pGold)
            cv.drawRect(20f, 20f, 575f, 822f, pGoldThin)
            cv.drawText("ZFH LEDGER", 297f, 440f, pWm)
        }
        decor(c)
        val pT = Paint().apply { color = C_DARK; textSize = 20f; isFakeBoldText = true }; val pB = Paint().apply { color = Color.BLACK; textSize = 12f; isFakeBoldText = true }; val pS = Paint().apply { color = Color.DKGRAY; textSize = 11f }; val pL = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
        val pSt = Paint().apply { color = if (baki <= 0) C_GREEN else C_RED; textSize = 13f; isFakeBoldText = true }
        val pStBox = Paint().apply { color = if (baki <= 0) C_GREEN else C_RED; style = Paint.Style.STROKE; strokeWidth = 2f }
        val shop = prefs.getString("user_shop", "")?.ifEmpty { "ZFH Ledger" } ?: "ZFH Ledger"
        c.drawText("$shop — Hisab ($party)".take(40), 34f, 48f, pT)
        c.drawRect(446f, 28f, 560f, 56f, pStBox)
        c.drawText(if (baki <= 0) "PAID ✓" else "BAKI: ₹$baki", 456f, 47f, pSt)
        c.drawText("Items: ${items.size} | Bill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", 34f, 74f, pB); c.drawLine(34f, 84f, 560f, 84f, pGoldThin)
        var y = 100f
        for ((idx, o) in items) {
            if (y > 740f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; decor(c); y = 44f }
            val phs = getPhotos(o); if (phs.isNotEmpty()) b64ToBmp(phs[0])?.let { c.drawBitmap(Bitmap.createScaledBitmap(it, 60, 60, true), 34f, y, null) }
            val x = if (phs.isNotEmpty()) 106f else 34f; val amt = o.optInt("amount", 0); val pTag = if (phs.size > 1) " (+${phs.size - 1} pics)" else ""
            c.drawText("#${idx + 1} ${o.optString("model").ifEmpty { "Item" }} [${o.optString("status").ifEmpty { "Working" }}]$pTag".take(54), x, y + 16f, pB)
            c.drawText("Party: ${o.optString("party").ifEmpty { "General" }} | Size: ${o.optString("size").ifEmpty { "-" }} | Sr: ${o.optString("serial").ifEmpty { "-" }}".take(58), x, y + 32f, pS)
            c.drawText("Amount: ${if (amt > 0) "₹$amt" else "Pending"} • ${o.optString("date")}", x, y + 48f, pB); c.drawLine(34f, y + 68f, 560f, y + 68f, pL); y += 78f
        }
        if (pays.isNotEmpty()) {
            if (y > 730f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; decor(c); y = 44f }
            c.drawText("Payments:", 34f, y + 14f, pB); y += 28f
            for ((_, p) in pays) { if (y > 780f) { pdf.finishPage(page); page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pn).create()); c = page.canvas; decor(c); y = 44f }; c.drawText("• ₹${p.optInt("amount")} (${p.optString("note")}) - ${p.optString("date")}".take(65), 40f, y, pS); y += 16f }
        }
        pdf.finishPage(page)
        val col = if (Build.VERSION.SDK_INT >= 29) MediaStore.Downloads.EXTERNAL_CONTENT_URI else MediaStore.Files.getContentUri("external")
        val uri = contentResolver.insert(col, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, "ZFH_Bill_${System.currentTimeMillis()}.pdf"); put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf") })
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.use { pdf.writeTo(it) }; pdf.close()
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); putExtra(Intent.EXTRA_TEXT, "*$shop ($party)*\nBill: ₹$bill | Mila: ₹$mila | *Baki: ₹$baki*"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }, "Share PDF")); return
        }; pdf.close()
    } catch (_: Exception) {}
    sharePhotos("*ZFH ($party)*\nBill: ₹$bill | Mila: ₹$mila | Baki: ₹$baki", emptyList())
}

fun MainActivity.renderExp(box: LinearLayout) {
    val exps = getArr("expenses"); var tot = 0; for (i in 0 until exps.length()) tot += exps.getJSONObject(i).optInt("amount", 0)
    box.addView(cardBox(C_DARK).apply { addView(TextView(context).apply { text = "🪵 ${t("exp")}: ₹$tot"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) }) })
    box.addView(pillBtn("+ ${t("exp")}", C_GREEN) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 16); setBackgroundColor(cardCol()) }
        val eN = inBox("Item", ""); val eA = inBox("Amount (₹)", "", InputType.TYPE_CLASS_NUMBER)
        l.addView(eN); l.addView(eA)
        val dlg = AlertDialog.Builder(this).setTitle("🪵 ${t("exp")}").setView(l).setNegativeButton("Cancel", null).create()
        l.addView(swipeSaveBtn("Swipe to Save Expense") { reset ->
            val a = eA.text.toString().toIntOrNull()
            if (a == null || a <= 0) { toast("Amount डालें!"); reset(); return@swipeSaveBtn }
            val ts = System.currentTimeMillis()
            exps.put(JSONObject().apply { put("note", eN.text.toString().trim()); put("amount", a); put("ts", ts); put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))) })
            prefs.edit().putString("expenses", exps.toString()).apply(); syncCloud(); dlg.dismiss(); renderTab()
        })
        dlg.show()
    })
    for (i in (exps.length() - 1) downTo 0) {
        val e = exps.getJSONObject(i)
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(context).apply { text = "🪵 ${e.optString("note")} — ₹${e.optInt("amount")}\n${e.optString("date")}"; textSize = 14f; setTextColor(txtCol()); layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
            r.addView(TextView(context).apply { text = "🗑️"; textSize = 18f; setOnClickListener { confirmDel { val ne = JSONArray(); for (j in 0 until exps.length()) if (j != i) ne.put(exps.get(j)); prefs.edit().putString("expenses", ne.toString()).apply(); syncCloud(); renderTab() } } }); addView(r)
        })
    }
}

fun MainActivity.showPay(idx: Int, old: JSONObject?) {
    val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 16); setBackgroundColor(cardCol()) }
    val eP = inBox("Party", old?.optString("party") ?: if (selectedParty == "ALL") "General" else selectedParty)
    val eA = inBox("Amount (₹)", if (old != null) old.optInt("amount").toString() else "", InputType.TYPE_CLASS_NUMBER)
    var mode = if ((old?.optString("note") ?: "").contains("Online", true)) "Online Payment (UPI)" else "Cash"
    val modeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 } }
    val btnCash = Button(this).apply { text = "💵 Cash"; isAllCaps = false; textSize = 13.5f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } }
    val btnOnl = Button(this).apply { text = "📱 Online (UPI)"; isAllCaps = false; textSize = 13.5f; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
    fun styleModes() {
        val cAct = mode == "Cash"
        btnCash.setTextColor(if (cAct) C_GOLD else txtCol())
        btnCash.background = GradientDrawable().apply { setColor(if (cAct) C_DARK else bgCol()); cornerRadius = 32f; setStroke(if (cAct) 3 else 1, if (cAct) C_GOLD else Color.GRAY) }
        btnOnl.setTextColor(if (!cAct) C_GOLD else txtCol())
        btnOnl.background = GradientDrawable().apply { setColor(if (!cAct) C_DARK else bgCol()); cornerRadius = 32f; setStroke(if (!cAct) 3 else 1, if (!cAct) C_GOLD else Color.GRAY) }
    }
    styleModes()
    btnCash.setOnClickListener { mode = "Cash"; styleModes() }
    btnOnl.setOnClickListener { mode = "Online Payment (UPI)"; styleModes() }
    modeRow.addView(btnCash); modeRow.addView(btnOnl)
    l.addView(eP); l.addView(eA)
    l.addView(TextView(this).apply { text = "Payment Mode चुनें:"; textSize = 12.5f; setTextColor(subCol()); setPadding(6, 4, 0, 8) })
    l.addView(modeRow)
    val dlg = AlertDialog.Builder(this).setTitle("💰 ${t("add_pay")}").setView(l).setNegativeButton("Cancel", null).create()
    l.addView(swipeSaveBtn("Swipe to Save Payment") { reset ->
        val a = eA.text.toString().toIntOrNull()
        if (a == null || a <= 0) { toast("Amount डालें!"); reset(); return@swipeSaveBtn }
        val arr = getArr("payments"); val ts = old?.optLong("ts") ?: System.currentTimeMillis()
        val o = JSONObject().apply {
            put("party", eP.text.toString().trim().ifEmpty { "General" }); put("amount", a); put("note", mode)
            put("date", old?.optString("date") ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))); put("ts", ts)
        }
        if (idx >= 0) arr.put(idx, o) else arr.put(o)
        prefs.edit().putString("payments", arr.toString()).apply(); syncCloud(); dlg.dismiss(); renderTab()
    })
    dlg.show()
}
fun MainActivity.renderKarigarTab(box: LinearLayout) {
    val entries = getArr("karigar_entries")
    val names = mutableListOf<String>()
    for (i in 0 until entries.length()) {
        val n = entries.getJSONObject(i).optString("name").trim()
        if (n.isNotEmpty() && !names.contains(n)) names.add(n)
    }
    var sel = prefs.getString("sel_karigar", "") ?: ""
    if (sel.isEmpty() || !names.contains(sel)) sel = names.firstOrNull() ?: ""

    // Top row: Horizontal tabs + Add Karigar button
    val tabScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
    val tabRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, 4, 0, 12) }
    tabRow.addView(pillBtn("+ कारीगर", C_GREEN) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 16); setBackgroundColor(cardCol()) }
        val eN = inBox("कारीगर का नाम (जैसे दानिश, उज़ैर)", "")
        l.addView(eN)
        AlertDialog.Builder(this).setTitle("👷 नया कारीगर जोड़ें").setView(l)
            .setPositiveButton("Save") { _, _ ->
                val nm = eN.text.toString().trim()
                if (nm.isEmpty()) { toast("नाम लिखें!"); return@setPositiveButton }
                val ts = System.currentTimeMillis()
                val arr = getArr("karigar_entries")
                arr.put(JSONObject().apply {
                    put("name", nm); put("type", "INFO"); put("amount", 0); put("note", "खाता शुरू")
                    put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts)))
                    put("time", SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(ts)))
                    put("ts", ts)
                })
                prefs.edit().putString("karigar_entries", arr.toString()).putString("sel_karigar", nm).apply()
                syncCloud(); renderTab()
            }.setNegativeButton("Cancel", null).show()
    }.apply { layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 8 } })

    for (nm in names) {
        val active = nm == sel
        tabRow.addView(pillBtn("👷 $nm", if (active) C_DARK else (if (isDark()) Color.parseColor("#18221D") else Color.GRAY)) {
            prefs.edit().putString("sel_karigar", nm).apply(); renderTab()
        }.apply {
            setTextColor(if (active) C_GOLD else Color.WHITE)
            background = GradientDrawable().apply {
                setColor(if (active) C_DARK else (if (isDark()) Color.parseColor("#18221D") else Color.GRAY))
                cornerRadius = 32f
                if (active) setStroke(2, C_GOLD)
            }
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { rightMargin = 8 }
        })
    }
    tabScroll.addView(tabRow)
    box.addView(tabScroll)

    if (sel.isEmpty()) {
        box.addView(cardBox(cardCol()).apply {
            addView(TextView(context).apply {
                text = "ऊपर '+ कारीगर' दबाकर दानिश, उज़ैर वगैरह का नाम जोड़ें।"
                textSize = 14f; setTextColor(subCol()); gravity = Gravity.CENTER; setPadding(10, 20, 10, 20)
            })
        })
        return
    }

    // Calculate totals for selected karigar
    var totalDihadi = 0; var totalAdvance = 0
    val myList = mutableListOf<Pair<Int, JSONObject>>()
    for (i in 0 until entries.length()) {
        val o = entries.getJSONObject(i)
        if (o.optString("name").trim() == sel) {
            val tp = o.optString("type")
            val amt = o.optInt("amount", 0)
            if (tp == "DIHADI") totalDihadi += amt
            if (tp == "ADV") totalAdvance += amt
            if (tp == "DIHADI" || tp == "ADV") myList.add(i to o)
        }
    }
    val baki = totalDihadi - totalAdvance

    // Balance card
    box.addView(cardBox(C_DARK).apply {
        addView(TextView(context).apply { text = "👷 $sel"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(C_GOLD) })
        addView(TextView(context).apply { text = "कुल दिहाड़ी: ₹$totalDihadi  |  एडवांस: ₹$totalAdvance"; textSize = 13.5f; setTextColor(Color.WHITE); setPadding(0, 6, 0, 4) })
        addView(TextView(context).apply { text = "बाकी हिसाब: ₹$baki"; textSize = 20f; setTypeface(null, Typeface.BOLD); setTextColor(if (baki >= 0) C_GOLD else C_RED) })
    })

    // Action buttons
    fun openEntryDialog(type: String, title: String, hint: String) {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 20, 36, 16); setBackgroundColor(cardCol()) }
        val eA = inBox("Amount (₹)", "", InputType.TYPE_CLASS_NUMBER)
        val eN = inBox(hint, "")
        l.addView(eA); l.addView(eN)
        val dlg = AlertDialog.Builder(this).setTitle("$title ($sel)").setView(l).setNegativeButton("Cancel", null).create()
        l.addView(swipeSaveBtn("Swipe to Save") { reset ->
            val a = eA.text.toString().toIntOrNull()
            if (a == null || a <= 0) { toast("Amount डालें!"); reset(); return@swipeSaveBtn }
            val ts = System.currentTimeMillis()
            val arr = getArr("karigar_entries")
            arr.put(JSONObject().apply {
                put("name", sel); put("type", type); put("amount", a)
                put("note", eN.text.toString().trim().ifEmpty { if (type == "DIHADI") "दिहाड़ी" else "एडवांस" })
                put("date", SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts)))
                put("time", SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(ts)))
                put("ts", ts)
            })
            prefs.edit().putString("karigar_entries", arr.toString()).apply()
            syncCloud(); dlg.dismiss(); renderTab()
        })
        dlg.show()
    }

    val btnRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 } }
    btnRow.addView(pillBtn("+ दिहाड़ी जोड़ें", C_GREEN) { openEntryDialog("DIHADI", "➕ दिहाड़ी", "काम का नोट (optional)") }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 8 } })
    btnRow.addView(pillBtn("- एडवांस दें", C_RED) { openEntryDialog("ADV", "➖ एडवांस", "नोट (Cash/UPI)") }.apply { layoutParams = LinearLayout.LayoutParams(0, -2, 1f) })
    box.addView(btnRow)

    // Chronological list with Date & Time
    for ((idx, o) in myList.reversed()) {
        val isDihadi = o.optString("type") == "DIHADI"
        val sign = if (isDihadi) "+" else "-"
        val lbl = if (isDihadi) "दिहाड़ी" else "एडवांस"
        box.addView(cardBox(cardCol()).apply {
            val r = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            r.addView(TextView(context).apply {
                text = "$sign ₹${o.optInt("amount")} ($lbl)\n${o.optString("note")}\n📅 ${o.optString("date")}  ⏰ ${o.optString("time")}"
                textSize = 13.5f; setTextColor(if (isDihadi) txtCol() else C_RED)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            r.addView(TextView(context).apply {
                text = "🗑️"; textSize = 18f; setPadding(10, 6, 6, 6)
                setOnClickListener {
                    confirmDel {
                        val arr = getArr("karigar_entries"); val na = JSONArray()
                        for (j in 0 until arr.length()) if (j != idx) na.put(arr.get(j))
                        prefs.edit().putString("karigar_entries", na.toString()).apply()
                        syncCloud(); renderTab()
                    }
                }
            })
            addView(r)
        })
    }
}
