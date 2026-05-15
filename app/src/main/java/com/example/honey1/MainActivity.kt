package com.example.honey1

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.*
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

// ─────────────────────────────────────────
//  Data Model
// ─────────────────────────────────────────
data class HoneyBatch(
    val batchId: String,
    val collector: String,
    val location: String,
    val quantity: Double,
    val floralSource: String,
    val moisture: Double,
    val honeyColor: String,
    val grade: String,
    val date: String,
    val sustainable: Boolean,
    val notes: String = ""
)

// ─────────────────────────────────────────
//  MainActivity
// ─────────────────────────────────────────
class MainActivity : Activity() {

    // ── Palette ──────────────────────────
    private val C_FOREST   = Color.rgb(26,  58,  42)   // deep green
    private val C_MOSS     = Color.rgb(45,  90,  55)   // mid green
    private val C_HONEY    = Color.rgb(245, 200,  66)  // golden yellow
    private val C_AMBER    = Color.rgb(220, 160,  20)  // dark amber
    private val C_CREAM    = Color.rgb(250, 247, 230)  // warm cream bg
    private val C_WHITE    = Color.WHITE
    private val C_CARD     = Color.rgb(255, 254, 248)  // card bg
    private val C_BORDER   = Color.rgb(230, 220, 190)  // subtle border
    private val C_TXT      = Color.rgb( 30,  30,  20)  // main text
    private val C_TXT2     = Color.rgb(110, 105,  85)  // muted text
    private val C_GREEN_OK = Color.rgb( 39, 174,  96)
    private val C_RED_ERR  = Color.rgb(192,  57,  43)
    private val C_BLUE     = Color.rgb( 41, 128, 185)

    // ── State ─────────────────────────────
    private val batches = mutableListOf<HoneyBatch>()
    private var activeTab = "dashboard"

    // ── Root views ───────────────────────
    private lateinit var root: LinearLayout
    private lateinit var contentScroll: ScrollView
    private lateinit var contentLayout: LinearLayout

    // ─────────────────────────────────────
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = C_FOREST
        loadData()
        if (batches.isEmpty()) seedData()
        buildShell()
        renderTab("dashboard")
    }

    // ─────────────────────────────────────
    //  App Shell
    // ─────────────────────────────────────
    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(C_CREAM)
        }

        // ── Top App Bar
        val appBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(C_FOREST)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            gravity = Gravity.CENTER_VERTICAL
        }
        val appTitle = TextView(this).apply {
            text = "🍯  Jenu-Gumpu"
            textSize = 20f
            setTextColor(C_HONEY)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
        }
        val appSub = TextView(this).apply {
            text = "ಜೇನು ಗುಂಪು"
            textSize = 12f
            setTextColor(Color.argb(150, 255, 255, 255))
        }
        appBar.addView(appTitle)
        appBar.addView(appSub)

        // ── Bottom Nav
        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(C_FOREST)
            setPadding(0, dp(4), 0, dp(4))
        }
        val navItems = listOf(
            Triple("dashboard",  "📊", "Dashboard"),
            Triple("harvest",    "🌿", "Harvest"),
            Triple("grading",    "🏅", "Grading"),
            Triple("price",      "💰", "Prices"),
            Triple("stock",      "📦", "Stock"),
            Triple("profit",     "📈", "Profit")
        )
        navItems.forEach { (id, icon, label) ->
            val btn = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
                setPadding(dp(4), dp(6), dp(4), dp(6))
                tag = "nav_$id"
                isClickable = true
                isFocusable = true
            }
            val ico = TextView(this).apply {
                text = icon
                textSize = 18f
                gravity = Gravity.CENTER
            }
            val lbl = TextView(this).apply {
                text = label
                textSize = 9f
                gravity = Gravity.CENTER
                setTextColor(Color.argb(150, 255, 255, 255))
                tag = "lbl_$id"
            }
            btn.addView(ico)
            btn.addView(lbl)
            btn.setOnClickListener { renderTab(id) }
            nav.addView(btn)
        }

        // ── Scrollable Content
        contentScroll = ScrollView(this)
        contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(80))
        }
        contentScroll.addView(contentLayout)
        contentScroll.layoutParams = LinearLayout.LayoutParams(MATCH, 0).apply { weight = 1f }

        root.addView(appBar, LinearLayout.LayoutParams(MATCH, WRAP))
        root.addView(contentScroll)
        root.addView(nav, LinearLayout.LayoutParams(MATCH, WRAP))
        setContentView(root)
    }

    // ─────────────────────────────────────
    //  Tab Router
    // ─────────────────────────────────────
    private fun renderTab(tab: String) {
        activeTab = tab
        contentLayout.removeAllViews()
        // Highlight active nav item
        root.findViewWithTag<LinearLayout?>("nav_$activeTab")?.let { }
        when (tab) {
            "dashboard" -> tabDashboard()
            "harvest"   -> tabHarvest()
            "grading"   -> tabGrading()
            "price"     -> tabPrice()
            "stock"     -> tabStock()
            "profit"    -> tabProfit()
        }
        // Refresh nav label colors
        listOf("dashboard","harvest","grading","price","stock","profit").forEach { id ->
            root.findViewWithTag<TextView?>("lbl_$id")
                ?.setTextColor(if (id == tab) C_HONEY else Color.argb(140, 255, 255, 255))
        }
        contentScroll.scrollTo(0, 0)
    }

    // ═════════════════════════════════════
    //  TAB: Dashboard
    // ═════════════════════════════════════
    private fun tabDashboard() {
        val today   = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
        val total   = batches.sumOf { it.quantity }
        val value   = batches.sumOf { it.quantity * price(it.grade) }
        val cols    = batches.map { it.collector }.toSet().size
        val premium = batches.count { it.grade == "A+" || it.grade == "A" }
        val avgMoist= if (batches.isEmpty()) 0.0 else batches.sumOf { it.moisture } / batches.size

        // Header greeting
        addText("Good ${greeting()}, Collective!", 22f, C_FOREST, Typeface.BOLD, botPad = dp(2))
        addText(today, 12f, C_TXT2, botPad = dp(12))

        // KPI row 1
        val row1 = rowOf(
            kpiCard("📦 Total Stock",    "${fmtQty(total)} kg",    "across ${batches.size} batches", C_FOREST),
            kpiCard("💰 Retail Value",   fmtRs(value),             "at market rate",               C_MOSS)
        )
        contentLayout.addView(row1)

        // KPI row 2
        val row2 = rowOf(
            kpiCard("👥 Collectors",     "$cols",                  "active members",               C_AMBER),
            kpiCard("🏅 Premium Batches","$premium",               "Grade A / A+",                 C_BLUE)
        )
        contentLayout.addView(row2)

        // Avg moisture indicator
        val moistColor = when {
            avgMoist <= 18 -> C_GREEN_OK
            avgMoist <= 20 -> C_AMBER
            else           -> C_RED_ERR
        }
        val moistCard = buildCard()
        val moistRow  = rowOf(
            labelValue("💧 Avg Moisture",  "${fmtD(avgMoist)}%",  moistColor),
            labelValue("🌿 Sustainable",
                "${batches.count { it.sustainable }}/${batches.size}",
                C_GREEN_OK)
        )
        moistCard.addView(moistRow)
        contentLayout.addView(moistCard)

        // Bulk threshold banner
        val needed = 50.0 - total
        val bannerColor = if (total >= 50) C_GREEN_OK else C_AMBER
        val bannerText  = if (total >= 50)
            "✅ Stock qualifies for bulk retailer negotiation!"
        else
            "⚠️ Add ${fmtQty(needed)} kg more to qualify for bulk negotiation"
        val banner = bannerView(bannerText, bannerColor)
        contentLayout.addView(banner)

        // Progress bar toward bulk
        val pct = ((total / 50.0) * 100).coerceAtMost(100.0).toInt()
        addText("Bulk Threshold Progress — $pct%", 13f, C_TXT2, topPad = dp(14), botPad = dp(4))
        contentLayout.addView(progressBar(pct, C_FOREST))

        // Grade distribution mini-bars
        sectionHeader("Grade Distribution")
        val gradeMap = mutableMapOf<String, Double>()
        batches.forEach { gradeMap[it.grade] = (gradeMap[it.grade] ?: 0.0) + it.quantity }
        gradeMap.entries.sortedBy { it.key }.forEach { (g, qty) ->
            val pctG = if (total > 0) ((qty / total) * 100).toInt() else 0
            val gradeCard = buildCard(botMargin = dp(6))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val gl = TextView(this).apply {
                text = g
                textSize = 13f
                setTextColor(C_TXT)
                setTypeface(null, Typeface.BOLD)
                width = dp(36)
            }
            val bar = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(14)).apply {
                    weight = 1f; setMargins(dp(8), 0, dp(8), 0)
                }
                background = roundRect(Color.rgb(230, 225, 205), 7f)
            }
            val fill = View(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    (resources.displayMetrics.widthPixels * pctG / 100).coerceAtLeast(dp(4)), MATCH)
                background = roundRect(gradeColor(g), 7f)
            }
            bar.addView(fill)
            val qLabel = TextView(this).apply {
                text = "${fmtQty(qty)} kg  ($pctG%)"
                textSize = 12f
                setTextColor(C_TXT2)
            }
            row.addView(gl); row.addView(bar); row.addView(qLabel)
            gradeCard.addView(row)
            contentLayout.addView(gradeCard)
        }

        // Recent Batches
        sectionHeader("Recent Harvest Batches")
        batches.takeLast(4).reversed().forEach { batchRow(it) }

        // Quick action button
        addSpace(dp(8))
        val fab = buildButton("＋  Log New Harvest", C_HONEY, C_FOREST) { renderTab("harvest") }
        contentLayout.addView(fab)
    }

    // ═════════════════════════════════════
    //  TAB: Harvest Log
    // ═════════════════════════════════════
    private fun tabHarvest() {
        sectionHeader("Log New Harvest  ·  ಹೊಸ ಸಂಗ್ರಹ")

        val card = buildCard()

        val collectorEt = formInput(card, "Collector Name", "e.g. Ramu")
        val locationEt  = formInput(card, "Forest Location", "e.g. Bisle Reserve")
        val qtyEt       = formInput(card, "Quantity (kg)", "e.g. 10.5", numeric = true)
        val moistEt     = formInput(card, "Moisture %", "e.g. 17.2", numeric = true)
        val notesEt     = formInput(card, "Notes (optional)", "quality remarks...")

        val floralSp = formSpinner(card, "Floral Source",
            listOf("Coffee Blossom", "Forest Multiflora", "Wildflower", "Cardamom", "Eucalyptus", "Acacia"))
        val colorSp = formSpinner(card, "Honey Color",
            listOf("Light", "Golden", "Amber", "Dark Amber", "Dark"))

        val susRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        val susCb = CheckBox(this).apply { isChecked = true }
        val susLbl = TextView(this).apply {
            text = "Sustainable Harvest Practice"
            textSize = 14f
            setTextColor(C_TXT)
            setPadding(dp(8), 0, 0, 0)
        }
        susRow.addView(susCb); susRow.addView(susLbl)
        card.addView(susRow)

        // Live grade preview
        val gradePreview = TextView(this).apply {
            textSize = 13f
            setTextColor(C_TXT2)
            setPadding(0, dp(8), 0, dp(4))
            text = "Enter moisture % to preview grade"
        }
        card.addView(gradePreview)

        moistEt.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val m = s.toString().toDoubleOrNull()
                if (m != null) {
                    val g = grade(m)
                    val p = price(g)
                    gradePreview.text = "Preview → Grade $g  ·  ₹$p/kg"
                    gradePreview.setTextColor(gradeColor(g))
                }
            }
        })

        contentLayout.addView(card)

        val addBtn = buildButton("✅  Add Harvest Entry", C_FOREST, C_HONEY) {
            val q = qtyEt.text.toString().toDoubleOrNull()
            val m = moistEt.text.toString().toDoubleOrNull()
            when {
                collectorEt.text.isBlank() -> toast("Enter collector name")
                locationEt.text.isBlank()  -> toast("Enter forest location")
                q == null || q <= 0        -> toast("Enter valid quantity")
                m == null || m <= 0        -> toast("Enter valid moisture %")
                else -> {
                    val g = grade(m)
                    val batch = HoneyBatch(
                        batchId(), collectorEt.text.toString().trim(),
                        locationEt.text.toString().trim(), q,
                        floralSp.selectedItem.toString(), m,
                        colorSp.selectedItem.toString(), g,
                        today(), susCb.isChecked,
                        notesEt.text.toString().trim()
                    )
                    batches.add(batch)
                    saveData()
                    toast("Batch ${batch.batchId} added — Grade $g")
                    renderTab("harvest")
                }
            }
        }
        contentLayout.addView(addBtn)

        // All batches list with delete option
        sectionHeader("All Harvest Batches  (${batches.size})")

        if (batches.isEmpty()) {
            contentLayout.addView(emptyState("No harvest entries yet.\nTap above to log your first batch."))
            return
        }

        batches.reversed().forEachIndexed { idx, h ->
            val bc = buildCard(botMargin = dp(10))
            // Header row
            val hdr = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val idLabel = TextView(this).apply {
                text = h.batchId
                textSize = 13f
                setTextColor(C_FOREST)
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            }
            val gradePill = gradeBadge(h.grade)
            val delBtn = TextView(this).apply {
                text = "🗑"
                textSize = 16f
                setPadding(dp(10), dp(4), dp(4), dp(4))
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Delete Batch")
                        .setMessage("Remove ${h.batchId}?")
                        .setPositiveButton("Delete") { _, _ ->
                            batches.removeAt(batches.size - 1 - idx)
                            saveData()
                            renderTab("harvest")
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            hdr.addView(idLabel); hdr.addView(gradePill); hdr.addView(delBtn)
            bc.addView(hdr)

            // Details
            divider(bc)
            val grid = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(8), 0, 0)
            }
            val col1 = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            }
            val col2 = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            }
            infoRow(col1, "👤 Collector", h.collector)
            infoRow(col1, "📍 Location",  h.location)
            infoRow(col1, "🌸 Source",    h.floralSource)
            infoRow(col1, "📅 Date",      h.date)
            infoRow(col2, "⚖️ Quantity",  "${fmtQty(h.quantity)} kg")
            infoRow(col2, "💧 Moisture",  "${fmtD(h.moisture)}%")
            infoRow(col2, "🎨 Color",     h.honeyColor)
            infoRow(col2, "💰 Value",     fmtRs(h.quantity * price(h.grade)))
            grid.addView(col1); grid.addView(col2)
            bc.addView(grid)

            if (h.sustainable) {
                val sTag = TextView(this).apply {
                    text = "✅ Sustainable"
                    textSize = 11f
                    setTextColor(C_GREEN_OK)
                    setPadding(0, dp(6), 0, 0)
                }
                bc.addView(sTag)
            }
            if (h.notes.isNotBlank()) {
                val nTag = TextView(this).apply {
                    text = "📝 ${h.notes}"
                    textSize = 12f
                    setTextColor(C_TXT2)
                    setPadding(0, dp(4), 0, 0)
                }
                bc.addView(nTag)
            }
            contentLayout.addView(bc)
        }
    }

    // ═════════════════════════════════════
    //  TAB: Grading Tool
    // ═════════════════════════════════════
    private fun tabGrading() {
        sectionHeader("Honey Grading Tool  ·  ಗ್ರೇಡಿಂಗ್")

        val card = buildCard()
        val moistEt = formInput(card, "Moisture %", "Enter moisture reading", numeric = true)
        val colorSp = formSpinner(card, "Honey Color",
            listOf("Light", "Golden", "Amber", "Dark Amber", "Dark"))
        val floralSp = formSpinner(card, "Floral Source",
            listOf("Coffee Blossom", "Forest Multiflora", "Wildflower", "Cardamom", "Eucalyptus"))
        contentLayout.addView(card)

        val resultCard = buildCard()
        val resultTv = TextView(this).apply {
            text = "Enter moisture % above and tap Evaluate"
            textSize = 14f
            setTextColor(C_TXT2)
        }
        resultCard.addView(resultTv)
        contentLayout.addView(resultCard)

        val evalBtn = buildButton("🔍  Evaluate Grade", C_FOREST, C_HONEY) {
            val m = moistEt.text.toString().toDoubleOrNull()
            if (m == null) { toast("Enter valid moisture %"); return@buildButton }
            val g = grade(m)
            val p = price(g)
            val qualScore = when (g) { "A+" -> 5; "A" -> 4; "B+" -> 3; "B" -> 2; "C" -> 1; else -> 0 }
            val status = when {
                m <= 18 -> "Excellent — ready for premium market"
                m <= 20 -> "Good — suitable for standard market"
                m <= 22 -> "Acceptable — monitor closely"
                else    -> "Below standard — needs processing"
            }
            val stars = "★".repeat(qualScore) + "☆".repeat(5 - qualScore)
            resultTv.text =
                "Grade: $g\n" +
                        "Moisture: ${fmtD(m)}%\n" +
                        "Market Price: ₹$p/kg\n" +
                        "Quality: $stars\n" +
                        "Color: ${colorSp.selectedItem}\n" +
                        "Source: ${floralSp.selectedItem}\n\n" +
                        status
            resultTv.setTextColor(gradeColor(g))
            resultTv.setTypeface(null, Typeface.BOLD)
        }
        contentLayout.addView(evalBtn)

        // Reference table
        sectionHeader("Grade Reference Chart")
        val headers = listOf("Grade", "Moisture", "Price/kg", "Quality")
        val rows = listOf(
            listOf("A+", "≤ 17%", "₹1,200", "Premium"),
            listOf("A",  "≤ 18%", "₹950",   "High"),
            listOf("B+", "≤ 19%", "₹750",   "Good"),
            listOf("B",  "≤ 20%", "₹600",   "Standard"),
            listOf("C",  "≤ 22%", "₹350",   "Acceptable"),
            listOf("D",  "> 22%", "₹250",   "Low"),
        )
        contentLayout.addView(buildTable(headers, rows))
    }

    // ═════════════════════════════════════
    //  TAB: Price Monitor
    // ═════════════════════════════════════
    private fun tabPrice() {
        sectionHeader("Price Monitor  ·  ಬೆಲೆ ಮೇಲ್ವಿಚಾರಣೆ")

        val card = buildCard()
        val gradeSp = formSpinner(card, "Select Grade",
            listOf("A+", "A", "B+", "B", "C", "D"))
        val qtyEt = formInput(card, "Quantity (kg)", "e.g. 20", numeric = true)
        contentLayout.addView(card)

        val resultCard = buildCard()
        val resultTv = TextView(this).apply {
            text = "Select a grade and quantity, then tap Compare"
            textSize = 14f
            setTextColor(C_TXT2)
        }
        resultCard.addView(resultTv)
        contentLayout.addView(resultCard)

        val cmpBtn = buildButton("📊  Compare Prices", C_FOREST, C_HONEY) {
            val g   = gradeSp.selectedItem.toString()
            val qty = qtyEt.text.toString().toDoubleOrNull() ?: 0.0
            val retail    = price(g)
            val coop      = (retail * 0.82).toInt()
            val wholesale = (retail * 0.65).toInt()
            val middleman = (retail * 0.40).toInt()
            val loss      = (retail - middleman) * qty
            resultTv.setTextColor(C_TXT)
            resultTv.setTypeface(null, Typeface.NORMAL)
            resultTv.text =
                "─── Grade $g  ·  ${fmtQty(qty)} kg ───\n\n" +
                        "🏪 Retail (Direct)  ₹$retail/kg  →  ${fmtRs(retail * qty)}\n" +
                        "🤝 Co-op            ₹$coop/kg    →  ${fmtRs(coop * qty)}\n" +
                        "🏭 Wholesale        ₹$wholesale/kg→  ${fmtRs(wholesale * qty)}\n" +
                        "⚠️ Middleman        ₹$middleman/kg→  ${fmtRs(middleman * qty)}\n\n" +
                        "💸 Loss via Middleman vs Direct:\n    ${fmtRs(loss)}"
        }
        contentLayout.addView(cmpBtn)

        // Current rates card
        sectionHeader("Current Market Rates")
        val rateCard = buildCard()
        listOf("A+","A","B+","B","C","D").forEach { g ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            val pill = gradeBadge(g)
            val lbl = TextView(this).apply {
                text = " Honey Grade $g"
                textSize = 13f
                setTextColor(C_TXT)
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
                setPadding(dp(8), 0, 0, 0)
            }
            val pLbl = TextView(this).apply {
                text = "₹${price(g)}/kg"
                textSize = 14f
                setTextColor(C_FOREST)
                setTypeface(null, Typeface.BOLD)
            }
            row.addView(pill); row.addView(lbl); row.addView(pLbl)
            rateCard.addView(row)
            if (g != "D") divider(rateCard)
        }
        contentLayout.addView(rateCard)
    }

    // ═════════════════════════════════════
    //  TAB: Collective Stock
    // ═════════════════════════════════════
    private fun tabStock() {
        sectionHeader("Collective Stock  ·  ಸಾಮೂಹಿಕ ಸಂಗ್ರಹ")

        val total = batches.sumOf { it.quantity }
        val totalVal = batches.sumOf { it.quantity * price(it.grade) }
        val pct = ((total / 50.0) * 100).coerceAtMost(100.0).toInt()

        // Summary cards
        val r1 = rowOf(
            kpiCard("📦 Stock",  "${fmtQty(total)} kg",  "${batches.size} batches", C_FOREST),
            kpiCard("💰 Value",  fmtRs(totalVal),        "retail estimate",         C_MOSS)
        )
        contentLayout.addView(r1)

        // Bulk progress
        addText("Bulk Negotiation Progress (50 kg target)", 13f, C_TXT2, botPad = dp(4))
        contentLayout.addView(progressBar(pct, C_FOREST))
        val statusTv = TextView(this).apply {
            text = if (total >= 50)
                "✅ Qualifies for bulk retailer negotiation!"
            else
                "Need ${fmtQty(50.0 - total)} kg more to qualify"
            textSize = 12f
            setTextColor(if (total >= 50) C_GREEN_OK else C_AMBER)
            setPadding(0, dp(4), 0, dp(12))
        }
        contentLayout.addView(statusTv)

        // By Collector
        sectionHeader("Stock by Collector")
        val colMap = mutableMapOf<String, Double>()
        val colVal = mutableMapOf<String, Double>()
        batches.forEach {
            colMap[it.collector] = (colMap[it.collector] ?: 0.0) + it.quantity
            colVal[it.collector] = (colVal[it.collector] ?: 0.0) + it.quantity * price(it.grade)
        }
        colMap.entries.sortedByDescending { it.value }.forEach { (col, qty) ->
            val cc = buildCard(botMargin = dp(8))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val avatar = avatarView(col)
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply {
                    weight = 1f; setMargins(dp(10), 0, 0, 0)
                }
            }
            val name = TextView(this).apply {
                text = col
                textSize = 15f
                setTextColor(C_TXT)
                setTypeface(null, Typeface.BOLD)
            }
            val meta = TextView(this).apply {
                val bCount = batches.count { it.collector == col }
                text = "$bCount batch${if (bCount > 1) "es" else ""}  ·  ${fmtRs(colVal[col] ?: 0.0)}"
                textSize = 12f
                setTextColor(C_TXT2)
            }
            val colPct = if (total > 0) ((qty / total) * 100).toInt() else 0
            val barRow = LinearLayout(this).apply {
                setPadding(0, dp(4), 0, 0)
            }
            barRow.addView(progressBar(colPct, C_MOSS, dp(6)))
            info.addView(name); info.addView(meta); info.addView(barRow)
            val kgLbl = TextView(this).apply {
                text = "${fmtQty(qty)} kg"
                textSize = 16f
                setTextColor(C_FOREST)
                setTypeface(null, Typeface.BOLD)
            }
            row.addView(avatar); row.addView(info); row.addView(kgLbl)
            cc.addView(row)
            contentLayout.addView(cc)
        }

        // By Location
        sectionHeader("Stock by Location")
        val locMap = mutableMapOf<String, Double>()
        batches.forEach { locMap[it.location] = (locMap[it.location] ?: 0.0) + it.quantity }
        locMap.entries.sortedByDescending { it.value }.forEach { (loc, qty) ->
            val lc = buildCard(botMargin = dp(8))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val locLbl = TextView(this).apply {
                text = "📍 $loc"
                textSize = 14f
                setTextColor(C_TXT)
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            }
            val qLbl = TextView(this).apply {
                text = "${fmtQty(qty)} kg"
                textSize = 15f
                setTextColor(C_FOREST)
                setTypeface(null, Typeface.BOLD)
            }
            row.addView(locLbl); row.addView(qLbl)
            lc.addView(row)
            contentLayout.addView(lc)
        }

        // Batch Registry
        sectionHeader("Full Batch Registry")
        val headers = listOf("Batch ID", "Collector", "Grade", "Qty", "Value")
        val rows = batches.map { h ->
            listOf(h.batchId, h.collector, h.grade, "${fmtQty(h.quantity)} kg", fmtRs(h.quantity * price(h.grade)))
        }
        contentLayout.addView(buildTable(headers, rows))
    }

    // ═════════════════════════════════════
    //  TAB: Profit Calculator
    // ═════════════════════════════════════
    private fun tabProfit() {
        sectionHeader("Profit Calculator  ·  ಲಾಭ ಲೆಕ್ಕಾಚಾರ")

        val card = buildCard()
        val gradeSp    = formSpinner(card, "Grade", listOf("A+","A","B+","B","C","D"))
        val qtyEt      = formInput(card, "Quantity to Sell (kg)", "e.g. 10", numeric = true)
        val filterEt   = formInput(card, "Filtering Cost (₹/kg)", "e.g. 30", numeric = true)
        val transportEt= formInput(card, "Transport Cost (₹/kg)", "e.g. 20", numeric = true)
        val packEt     = formInput(card, "Packaging Cost (₹/kg)", "e.g. 25", numeric = true)
        val collectEt  = formInput(card, "Collection Cost (₹/kg)", "e.g. 50", numeric = true)
        contentLayout.addView(card)

        val resultCard = buildCard()
        val resultTv = TextView(this).apply {
            text = "Fill in the details above and tap Calculate"
            textSize = 14f
            setTextColor(C_TXT2)
        }
        resultCard.addView(resultTv)
        contentLayout.addView(resultCard)

        val calcBtn = buildButton("🧮  Calculate Profit", C_FOREST, C_HONEY) {
            val g       = gradeSp.selectedItem.toString()
            val qty     = qtyEt.text.toString().toDoubleOrNull() ?: 0.0
            val filter  = filterEt.text.toString().toDoubleOrNull() ?: 0.0
            val trans   = transportEt.text.toString().toDoubleOrNull() ?: 0.0
            val pack    = packEt.text.toString().toDoubleOrNull() ?: 0.0
            val collect = collectEt.text.toString().toDoubleOrNull() ?: 0.0
            val cost    = filter + trans + pack + collect
            val sp      = price(g).toDouble()
            val directProfit  = (sp - cost) * qty
            val coopProfit    = (sp * 0.82 - cost) * qty
            val whProfit      = (sp * 0.65 - cost) * qty
            val mmProfit      = (sp * 0.40 - cost) * qty
            val margin        = if (sp > 0) ((sp - cost) / sp * 100).toInt() else 0
            val breakEven     = if (sp - cost > 0) Math.ceil(cost / (sp - cost)).toInt() else 0
            val extraVsMm     = directProfit - mmProfit
            resultTv.setTextColor(C_FOREST)
            resultTv.setTypeface(null, Typeface.BOLD)
            resultTv.text =
                "── Grade $g  ·  ${fmtQty(qty)} kg ──\n" +
                        "Total Cost:   ₹${cost.toInt()}/kg\n" +
                        "Sell Price:   ₹${sp.toInt()}/kg\n" +
                        "Margin:       $margin%\n\n" +
                        "🏪 Direct Profit:     ${fmtRs(directProfit)}\n" +
                        "🤝 Co-op Profit:      ${fmtRs(coopProfit)}\n" +
                        "🏭 Wholesale Profit:  ${fmtRs(whProfit)}\n" +
                        "⚠️ Middleman Profit: ${fmtRs(mmProfit)}\n\n" +
                        "💡 Extra by selling direct: ${fmtRs(extraVsMm)}\n" +
                        "📌 Break-even qty: ${breakEven} kg"
        }
        contentLayout.addView(calcBtn)

        // Collective profit summary
        if (batches.isNotEmpty()) {
            sectionHeader("Collective Profit Estimate")
            val defCost = 125.0 // assumed default cost
            val summary = buildCard()
            val totalDirect = batches.sumOf { (price(it.grade) - defCost) * it.quantity }
            val totalMm     = batches.sumOf { (price(it.grade) * 0.40 - defCost) * it.quantity }
            val tv = TextView(this).apply {
                text =
                    "Assuming ₹125/kg average cost:\n\n" +
                            "🏪 Direct Sale Profit:   ${fmtRs(totalDirect)}\n" +
                            "⚠️ Middleman Profit:    ${fmtRs(totalMm)}\n" +
                            "💡 Collective Gain:     ${fmtRs(totalDirect - totalMm)}"
                textSize = 14f
                setTextColor(C_FOREST)
                setTypeface(null, Typeface.BOLD)
            }
            summary.addView(tv)
            contentLayout.addView(summary)
        }
    }

    // ─────────────────────────────────────
    //  UI Component Helpers
    // ─────────────────────────────────────

    private fun buildCard(botMargin: Int = dp(12)): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = roundRectBorder(C_CARD, C_BORDER, 12f, 1.5f)
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
                setMargins(0, 0, 0, botMargin)
            }
        }
    }

    private fun kpiCard(label: String, value: String, sub: String, accent: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = roundRect(accent, 12f)
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply {
                weight = 1f; setMargins(0, 0, dp(6), dp(8))
            }
            val lbl = TextView(this@MainActivity).apply {
                text = label; textSize = 11f
                setTextColor(Color.argb(200, 255, 255, 255))
            }
            val v = TextView(this@MainActivity).apply {
                text = value; textSize = 22f
                setTextColor(C_HONEY); setTypeface(null, Typeface.BOLD)
            }
            val s = TextView(this@MainActivity).apply {
                text = sub; textSize = 11f
                setTextColor(Color.argb(180, 255, 255, 255))
            }
            addView(lbl); addView(v); addView(s)
        }
    }

    private fun labelValue(label: String, value: String, valueColor: Int): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            val l = TextView(this@MainActivity).apply {
                text = label; textSize = 12f; setTextColor(C_TXT2)
            }
            val v = TextView(this@MainActivity).apply {
                text = value; textSize = 20f
                setTextColor(valueColor); setTypeface(null, Typeface.BOLD)
            }
            addView(l); addView(v)
        }
    }

    private fun rowOf(vararg views: View): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
            views.forEach { addView(it) }
        }
    }

    private fun sectionHeader(text: String) {
        val t = TextView(this).apply {
            this.text = text
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(C_FOREST)
            setPadding(0, dp(16), 0, dp(8))
        }
        contentLayout.addView(t)
    }

    private fun addText(text: String, size: Float, color: Int, style: Int = Typeface.NORMAL,
                        topPad: Int = 0, botPad: Int = 0) {
        contentLayout.addView(TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            setTypeface(null, style); setPadding(0, topPad, 0, botPad)
        })
    }

    private fun addSpace(height: Int) {
        contentLayout.addView(View(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, height)
        })
    }

    private fun batchRow(h: HoneyBatch) {
        val c = buildCard(botMargin = dp(8))
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val id = TextView(this).apply {
            text = h.batchId; textSize = 13f
            setTextColor(C_FOREST); setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
        }
        val g = gradeBadge(h.grade)
        val v = TextView(this).apply {
            text = fmtRs(h.quantity * price(h.grade))
            textSize = 13f; setTextColor(C_MOSS); setTypeface(null, Typeface.BOLD)
            setPadding(dp(8), 0, 0, 0)
        }
        top.addView(id); top.addView(g); top.addView(v)
        c.addView(top)
        val sub = TextView(this).apply {
            text = "${h.collector}  ·  ${h.location}  ·  ${h.quantity} kg  ·  ${h.floralSource}"
            textSize = 12f; setTextColor(C_TXT2); setPadding(0, dp(4), 0, 0)
        }
        c.addView(sub)
        contentLayout.addView(c)
    }

    private fun formInput(parent: LinearLayout, label: String, hint: String,
                          numeric: Boolean = false): EditText {
        val lbl = TextView(this).apply {
            text = label; textSize = 12f; setTextColor(C_TXT2)
            setPadding(0, dp(8), 0, dp(2))
        }
        val et = EditText(this).apply {
            this.hint = hint
            textSize = 14f; setTextColor(C_TXT)
            background = roundRectBorder(C_WHITE, C_BORDER, 8f, 1.5f)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            if (numeric) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        parent.addView(lbl)
        parent.addView(et)
        return et
    }

    private fun formSpinner(parent: LinearLayout, label: String, items: List<String>): Spinner {
        val lbl = TextView(this).apply {
            text = label; textSize = 12f; setTextColor(C_TXT2)
            setPadding(0, dp(8), 0, dp(2))
        }
        val sp = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item, items)
            background = roundRectBorder(C_WHITE, C_BORDER, 8f, 1.5f)
        }
        parent.addView(lbl)
        parent.addView(sp)
        return sp
    }

    private fun buildButton(text: String, bg: Int, fg: Int, action: () -> Unit): Button {
        return Button(this).apply {
            this.text = text
            setBackgroundColor(bg); setTextColor(fg)
            textSize = 15f; setTypeface(null, Typeface.BOLD)
            background = roundRect(bg, 10f)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
                setMargins(0, dp(8), 0, dp(12))
            }
            setOnClickListener { action() }
        }
    }

    private fun progressBar(pct: Int, fillColor: Int, height: Int = dp(10)): View {
        val frame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(MATCH, height).apply {
                setMargins(0, dp(2), 0, dp(4))
            }
            background = roundRect(Color.rgb(220, 215, 195), 5f)
        }
        val fill = View(this).apply {
            background = roundRect(fillColor, 5f)
        }
        val lp = FrameLayout.LayoutParams(
            (resources.displayMetrics.widthPixels * pct / 100).coerceAtLeast(dp(4)), MATCH)
        frame.addView(fill, lp)
        return frame
    }

    private fun bannerView(text: String, color: Int): TextView {
        return TextView(this).apply {
            this.text = text; textSize = 13f
            setTextColor(C_WHITE)
            background = roundRect(color, 10f)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
                setMargins(0, dp(8), 0, dp(10))
            }
        }
    }

    private fun gradeBadge(g: String): TextView {
        return TextView(this).apply {
            text = "  $g  "
            textSize = 12f; setTypeface(null, Typeface.BOLD)
            setTextColor(C_WHITE)
            background = roundRect(gradeColor(g), 6f)
        }
    }

    private fun avatarView(name: String): TextView {
        val initials = name.trim().split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("")
        return TextView(this).apply {
            text = initials; textSize = 15f
            setTextColor(C_HONEY); setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = roundRect(C_FOREST, 22f)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
        }
    }

    private fun divider(parent: LinearLayout) {
        parent.addView(View(this).apply {
            setBackgroundColor(C_BORDER)
            layoutParams = LinearLayout.LayoutParams(MATCH, 1).apply {
                setMargins(0, dp(6), 0, dp(6))
            }
        })
    }

    private fun infoRow(parent: LinearLayout, label: String, value: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
                setMargins(0, dp(2), 0, dp(2))
            }
        }
        val l = TextView(this).apply {
            text = label; textSize = 12f; setTextColor(C_TXT2)
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
        }
        val v = TextView(this).apply {
            text = value; textSize = 12f; setTextColor(C_TXT)
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
        }
        row.addView(l); row.addView(v)
        parent.addView(row)
    }

    private fun buildTable(headers: List<String>, rows: List<List<String>>): LinearLayout {
        val table = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRectBorder(C_CARD, C_BORDER, 10f, 1f)
            layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply {
                setMargins(0, 0, 0, dp(12))
            }
        }
        // Header
        val hRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(C_FOREST)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        headers.forEach { h ->
            hRow.addView(TextView(this).apply {
                text = h; textSize = 12f
                setTextColor(C_HONEY); setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
            })
        }
        table.addView(hRow)
        // Rows
        rows.forEachIndexed { idx, row ->
            val bg = if (idx % 2 == 0) C_CARD else Color.rgb(245, 242, 230)
            val rRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(bg)
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            row.forEach { cell ->
                rRow.addView(TextView(this).apply {
                    text = cell; textSize = 12f; setTextColor(C_TXT)
                    layoutParams = LinearLayout.LayoutParams(0, WRAP).apply { weight = 1f }
                })
            }
            table.addView(rRow)
        }
        return table
    }

    private fun emptyState(msg: String): TextView {
        return TextView(this).apply {
            text = msg; textSize = 14f; setTextColor(C_TXT2)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(40), dp(24), dp(40))
        }
    }

    // ─────────────────────────────────────
    //  Drawing Helpers
    // ─────────────────────────────────────
    private fun roundRect(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius.toInt()).toFloat()
        }
    }

    private fun roundRectBorder(fill: Int, stroke: Int, radius: Float, strokeWidth: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radius.toInt()).toFloat()
            setStroke(strokeWidth.toInt() + 1, stroke)
        }
    }

    // ─────────────────────────────────────
    //  Business Logic
    // ─────────────────────────────────────
    private fun grade(m: Double): String = when {
        m <= 17 -> "A+"
        m <= 18 -> "A"
        m <= 19 -> "B+"
        m <= 20 -> "B"
        m <= 22 -> "C"
        else    -> "D"
    }

    private fun price(g: String): Int = when (g.uppercase()) {
        "A+" -> 1200; "A" -> 950; "B+" -> 750; "B" -> 600; "C" -> 350; else -> 250
    }

    private fun gradeColor(g: String): Int = when (g.uppercase()) {
        "A+" -> Color.rgb(39, 174, 96)
        "A"  -> Color.rgb(41, 128, 185)
        "B+" -> Color.rgb(243, 156, 18)
        "B"  -> Color.rgb(230, 126, 34)
        "C"  -> Color.rgb(149, 165, 166)
        else -> Color.rgb(192, 57, 43)
    }

    private fun greeting(): String {
        return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11  -> "Morning"
            in 12..17 -> "Afternoon"
            else      -> "Evening"
        }
    }

    private fun batchId(): String {
        val yy = SimpleDateFormat("yy", Locale.getDefault()).format(Date())
        return "JG$yy-${(1000..9999).random()}"
    }

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun fmtQty(d: Double): String =
        if (d == d.toLong().toDouble()) d.toLong().toString() else "%.1f".format(d)

    private fun fmtD(d: Double): String = "%.1f".format(d)

    private fun fmtRs(amount: Double): String =
        "₹%,d".format(amount.toLong())

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(), resources.displayMetrics).toInt()

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    // ─────────────────────────────────────
    //  Persistence — SharedPreferences
    // ─────────────────────────────────────
    private fun saveData() {
        val arr = JSONArray()
        batches.forEach { b ->
            arr.put(JSONObject().apply {
                put("batchId", b.batchId)
                put("collector", b.collector)
                put("location", b.location)
                put("quantity", b.quantity)
                put("floralSource", b.floralSource)
                put("moisture", b.moisture)
                put("honeyColor", b.honeyColor)
                put("grade", b.grade)
                put("date", b.date)
                put("sustainable", b.sustainable)
                put("notes", b.notes)
            })
        }
        getSharedPreferences("jenu_db", Context.MODE_PRIVATE)
            .edit().putString("batches", arr.toString()).apply()
    }

    private fun loadData() {
        val raw = getSharedPreferences("jenu_db", Context.MODE_PRIVATE)
            .getString("batches", null) ?: return
        batches.clear()
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            batches.add(HoneyBatch(
                o.getString("batchId"), o.getString("collector"),
                o.getString("location"), o.getDouble("quantity"),
                o.getString("floralSource"), o.getDouble("moisture"),
                o.getString("honeyColor"), o.getString("grade"),
                o.getString("date"), o.getBoolean("sustainable"),
                o.optString("notes", "")
            ))
        }
    }

    private fun seedData() {
        batches.addAll(listOf(
            HoneyBatch("JG25-4821","Ramu","Bisle Reserve",12.0,"Coffee Blossom",17.0,"Golden","A+","2025-03-12",true,"Excellent batch"),
            HoneyBatch("JG25-3307","Siddaiah","Pushpagiri",8.0,"Forest Multiflora",16.0,"Light","A+","2025-03-18",true,""),
            HoneyBatch("JG25-5512","Lakshmi","Kudremukh",15.0,"Wildflower",19.0,"Amber","B+","2025-04-02",true,""),
            HoneyBatch("JG25-6103","Ramu","Bisle Reserve",9.0,"Coffee Blossom",18.2,"Golden","A","2025-04-15",true,"Good colour"),
            HoneyBatch("JG25-7211","Meena","Agumbe",11.0,"Cardamom",17.5,"Light","A+","2025-05-01",false,""),
        ))
        saveData()
    }

    // ─────────────────────────────────────
    companion object {
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP  = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}