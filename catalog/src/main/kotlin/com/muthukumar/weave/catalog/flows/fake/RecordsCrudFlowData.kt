package com.muthukumar.weave.catalog.flows.fake

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/** One household bill in the records flow: its words, what it costs, when it is due and whether it is paid. */
@Immutable
internal data class Bill(
    val id: Int,
    val title: String,
    val payee: String,
    val amountMinor: Long,
    val due: LocalDate,
    val section: String,
    val category: String,
    val paid: Boolean,
    val note: String,
)

/** The bills the records flow starts with, newest month first. Amounts are in paise, as money should be. */
internal val sampleBills: List<Bill> = listOf(
    Bill(1, "Rent", "Meena", 1_850_000L, LocalDate.of(2026, 12, 1), "December 2026", "Home", false, "Paid by UPI on the 1st · 98765 43210"),
    Bill(2, "School fees", "DAV School", 420_000L, LocalDate.of(2026, 12, 5), "December 2026", "Family", false, "Term 3 fees"),
    Bill(3, "दवाई", "Apollo Pharmacy", 34_000L, LocalDate.of(2026, 12, 10), "December 2026", "Health", true, "दवाई लेनी है · before 9 PM"),
    Bill(4, "Phone recharge", "Jio", 29_900L, LocalDate.of(2026, 12, 15), "December 2026", "Bills", true, "98765 43210"),
    Bill(5, "பால் மற்றும் மளிகை", "Sri Store", 86_000L, LocalDate.of(2026, 12, 20), "December 2026", "Food", false, "வெள்ளிக்கிழமை வாங்க வேண்டும்"),
    Bill(6, "Electricity bill ₹1,240", "TNEB", 124_000L, LocalDate.of(2026, 12, 28), "December 2026", "Home", false, "Pay from the UPI app"),
    Bill(7, "Train ticket", "IRCTC", 115_000L, LocalDate.of(2026, 11, 9), "November 2026", "Family", true, "Madurai window seat · coach S4"),
    Bill(8, "Gas cylinder", "HP Gas", 92_000L, LocalDate.of(2026, 11, 18), "November 2026", "Home", true, "Delivered on 18 Nov"),
    Bill(9, "Water bill", "Chennai Metrowater", 54_000L, LocalDate.of(2026, 11, 28), "November 2026", "Home", true, "Bill pasted from the office noticeboard"),
)

/** Which bills the filter sheet shows. */
internal enum class BillFilter(val label: String) {
    All("All bills"),
    Due("Due"),
    Paid("Paid"),
}

/** How the bills inside one month are ordered; months always stay newest first, so sections never split. */
internal enum class BillSort(val label: String) {
    DueFirst("Due date first"),
    AmountHigh("Amount: high to low"),
    AmountLow("Amount: low to high"),
    NameAZ("Name A to Z"),
}

/** Every screen in the records flow, root first. */
internal enum class RecordsRoute {
    RecordsList,
    BillDetail,
    BillEdit,
}

/** What one Undo can bring back: the removed bills, where each one stood, and until when Undo is still honest. */
@Immutable
internal data class PendingUndo(
    val token: Int,
    val message: String,
    val bills: List<Bill>,
    val indices: List<Int>,
    val expiresAtMillis: Long,
)

/**
 * Everything the records flow remembers, in one small holder with plain functions: no ViewModel and no library,
 * so the file can be copied into an app as it is. The stack, the bills, the search, the filter and the sort survive
 * rotation and process death (see [saver]); a save that was running is asked for again, and an Undo that was showing
 * comes back with the time it had left, checked against [now] — after its moment, Undo refuses instead of quietly
 * restoring a bill nobody was offered any more.
 *
 * Removing is one-way in the holder: deleting or archiving a bill that is already gone does nothing, so two quick
 * taps (or a tap and a queued second tap) remove it once. Only the newest removal can be undone: a second delete
 * replaces the first Undo, and the first bill stays deleted.
 */
@Stable
internal class RecordsCrudState(
    private val now: () -> Instant = { Instant.now() },
) {
    var stack: List<RecordsRoute> by mutableStateOf(listOf(RecordsRoute.RecordsList))

    /** The screen on top. */
    val current: RecordsRoute get() = stack.last()

    var bills: List<Bill> by mutableStateOf(sampleBills)

    var detailId: Int? by mutableStateOf(null)

    var query: String by mutableStateOf("")

    var filter: BillFilter by mutableStateOf(BillFilter.All)

    var sort: BillSort by mutableStateOf(BillSort.DueFirst)

    /** True while an edit save is running; a second save ask does nothing. */
    var saving: Boolean by mutableStateOf(false)

    /** The Undo on offer, or null when there is nothing to bring back. */
    var pendingUndo: PendingUndo? by mutableStateOf(null)

    private var undoToken: Int = 0
    private var saveId: Int? = null
    private var saveTitle: String = ""
    private var savePayee: String = ""
    private var saveNote: String = ""

    /** The state's clock, in epoch milliseconds, for whoever shows the Undo snackbar. */
    internal fun nowMillis(): Long = now().toEpochMilli()

    /** The bill the detail and edit screens show, or null when there is none. */
    val detailBill: Bill? get() = bills.firstOrNull { it.id == detailId }

    /** The bills the list shows: searched (title, payee, category or note, in any script), filtered, then sorted. */
    fun visibleBills(): List<Bill> {
        val needle = query.trim()
        val searched = bills.filter { bill ->
            needle.isEmpty() ||
                bill.title.contains(needle, ignoreCase = true) ||
                bill.payee.contains(needle, ignoreCase = true) ||
                bill.category.contains(needle, ignoreCase = true) ||
                bill.note.contains(needle, ignoreCase = true)
        }
        val filtered = when (filter) {
            BillFilter.All -> searched
            BillFilter.Due -> searched.filter { !it.paid }
            BillFilter.Paid -> searched.filter { it.paid }
        }
        val bySort: Comparator<Bill> = when (sort) {
            BillSort.DueFirst -> compareBy<Bill> { it.due }
            BillSort.AmountHigh -> compareByDescending<Bill> { it.amountMinor }
            BillSort.AmountLow -> compareBy<Bill> { it.amountMinor }
            BillSort.NameAZ -> compareBy<Bill> { it.title.lowercase() }
        }
        // Months stay newest first whatever the sort inside them is, so one month is one section.
        return filtered.sortedWith(compareByDescending<Bill> { YearMonth.from(it.due) }.then(bySort))
    }

    /** Goes back one screen; the edit screen is settled by its form, not here. False at the root. */
    fun goBack(): Boolean {
        if (stack.size <= 1 || current == RecordsRoute.BillEdit) return false
        stack = stack.dropLast(1)
        if (current == RecordsRoute.RecordsList) detailId = null
        return true
    }

    /** Opens a bill's detail; opening the bill already open (a second tap) does nothing. */
    fun openBill(id: Int) {
        if (saving || bills.none { it.id == id }) return
        if (current == RecordsRoute.BillDetail && detailId == id) return
        detailId = id
        if (current == RecordsRoute.RecordsList) stack = stack + RecordsRoute.BillDetail
    }

    /** Opens the edit form for the bill on the detail screen. */
    fun openEdit() {
        if (saving || current != RecordsRoute.BillDetail || detailBill == null) return
        stack = stack + RecordsRoute.BillEdit
    }

    /** Leaves the edit form without saving; refused while a save runs. */
    fun cancelEdit() {
        if (saving || current != RecordsRoute.BillEdit) return
        stack = stack.dropLast(1)
    }

    /**
     * Asks to save the edit form's words, trimmed at the ends; the words are captured now, so nothing the form
     * does later sneaks into this save. A second ask while the save runs does nothing, and a blank title never
     * reaches here from the form's own validation — and is refused here too.
     */
    fun requestSave(title: String, payee: String, note: String) {
        val bill = detailBill ?: return
        if (saving || title.isBlank()) return
        saveId = bill.id
        saveTitle = title.trim()
        savePayee = payee.trim()
        saveNote = note.trim()
        saving = true
    }

    /** Ends the running save: the bill takes the captured words and the detail screen shows them. */
    fun finishSave() {
        if (!saving) return
        saving = false
        val id = saveId ?: return
        bills = bills.map { bill ->
            if (bill.id == id) bill.copy(title = saveTitle, payee = savePayee, note = saveNote) else bill
        }
        saveId = null
        if (current == RecordsRoute.BillEdit) stack = stack.dropLast(1)
    }

    /** Removes one bill and offers it back; a bill already gone does nothing. False when nothing was removed. */
    fun deleteBill(id: Int, undoWindowMillis: Long = 8_000L): Boolean =
        removeBills(listOf(id), undoWindowMillis) { "Deleted “${it.title}”" }

    /** Deletes the open bill and returns to the list, where its Undo is showing. */
    fun deleteBillAndLeave(id: Int, undoWindowMillis: Long = 8_000L) {
        if (deleteBill(id, undoWindowMillis)) stack = listOf(RecordsRoute.RecordsList)
    }

    /** Archives bills (the selection, or the one open bill) and offers them back. None present does nothing. */
    fun archiveBills(ids: Collection<Int>, undoWindowMillis: Long = 8_000L): Boolean {
        val wanted = ids.toSet()
        if (wanted.isEmpty()) return false
        val removed = removeBills(wanted, undoWindowMillis) { bill ->
            if (wanted.size == 1) "Archived “${bill.title}”" else "Archived ${wanted.size} bills"
        }
        if (removed && detailId in wanted) stack = listOf(RecordsRoute.RecordsList)
        return removed
    }

    private inline fun removeBills(
        ids: Collection<Int>,
        undoWindowMillis: Long,
        message: (Bill) -> String,
    ): Boolean {
        val wanted = ids.toSet()
        val removed = bills.withIndex().filter { it.value.id in wanted }
        if (removed.isEmpty()) return false
        val first = removed.first().value
        bills = bills.filterNot { it.id in wanted }
        undoToken++
        pendingUndo = PendingUndo(
            token = undoToken,
            message = message(first),
            bills = removed.map { it.value },
            indices = removed.map { it.index },
            expiresAtMillis = now().toEpochMilli() + undoWindowMillis,
        )
        return true
    }

    /**
     * Brings the offered bills back where they stood. After the Undo moment has passed it refuses and offers
     * nothing, however the tap arrived. False when there was nothing to bring back.
     */
    fun undoPending(): Boolean {
        val pending = pendingUndo ?: return false
        pendingUndo = null
        if (now().toEpochMilli() > pending.expiresAtMillis) return false
        val restored = bills.toMutableList()
        pending.bills.zip(pending.indices).sortedBy { it.second }.forEach { (bill, index) ->
            if (restored.none { it.id == bill.id }) restored.add(index.coerceIn(0, restored.size), bill)
        }
        bills = restored
        return true
    }

    /** Ends the Undo with this token (its snackbar timed out or was swiped away); a newer Undo is untouched. */
    fun dismissUndo(token: Int) {
        if (pendingUndo?.token == token) pendingUndo = null
    }

    internal companion object {
        /** The most title letters the edit form accepts; pasted letters past this never land. */
        const val TITLE_MAX_LENGTH: Int = 80

        /** The most note letters the edit form accepts. */
        const val NOTE_MAX_LENGTH: Int = 240

        /**
         * Saves the stack, bills, search, filter, sort, a running save and the Undo on offer. [now] is the clock
         * of the restored state, so an Undo restored after its moment refuses instead of restoring.
         */
        fun saver(now: () -> Instant): Saver<RecordsCrudState, Any> = Saver(
            save = { state ->
                ArrayList<Any>(
                    listOf(
                        ArrayList(state.stack.map { it.name }),
                        state.detailId ?: -1,
                        ArrayList(
                            state.bills.map { bill ->
                                ArrayList<Any>(
                                    listOf(
                                        bill.id, bill.title, bill.payee, bill.amountMinor,
                                        bill.due.toEpochDay(), bill.section, bill.category, bill.paid, bill.note,
                                    ),
                                )
                            },
                        ),
                        state.query,
                        state.filter.name,
                        state.sort.name,
                        state.saving,
                        state.saveId ?: -1,
                        state.saveTitle,
                        state.savePayee,
                        state.saveNote,
                        state.undoToken,
                        state.pendingUndo?.let { pending ->
                            ArrayList<Any>(
                                listOf(
                                    pending.token,
                                    pending.message,
                                    pending.expiresAtMillis,
                                    ArrayList(pending.bills.map { it.id }),
                                    ArrayList(pending.indices),
                                    ArrayList(
                                        pending.bills.map { bill ->
                                            ArrayList<Any>(
                                                listOf(
                                                    bill.id, bill.title, bill.payee, bill.amountMinor,
                                                    bill.due.toEpochDay(), bill.section, bill.category, bill.paid, bill.note,
                                                ),
                                            )
                                        },
                                    ),
                                ),
                            )
                        } ?: ArrayList<Any>(),
                    ),
                )
            },
            restore = { saved ->
                val parts = saved as List<*>
                fun billFrom(entry: Any?): Bill? {
                    val bill = entry as? List<*> ?: return null
                    val id = bill.getOrNull(0) as? Int ?: return null
                    return Bill(
                        id = id,
                        title = bill.getOrNull(1) as? String ?: "",
                        payee = bill.getOrNull(2) as? String ?: "",
                        amountMinor = bill.getOrNull(3) as? Long ?: 0L,
                        due = (bill.getOrNull(4) as? Long)?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.of(2026, 12, 1),
                        section = bill.getOrNull(5) as? String ?: "",
                        category = bill.getOrNull(6) as? String ?: "",
                        paid = bill.getOrNull(7) as? Boolean ?: false,
                        note = bill.getOrNull(8) as? String ?: "",
                    )
                }
                RecordsCrudState(now).apply {
                    val billsPart = (parts.getOrNull(2) as? List<*>)?.mapNotNull { billFrom(it) }
                    bills = billsPart?.ifEmpty { sampleBills } ?: sampleBills
                    detailId = (parts.getOrNull(1) as? Int)?.takeIf { it >= 0 }
                    stack = (parts.getOrNull(0) as? List<*>)?.mapNotNull { entry ->
                        (entry as? String)?.let { name -> RecordsRoute.entries.firstOrNull { it.name == name } }
                    }?.filter { route ->
                        route == RecordsRoute.RecordsList || bills.any { it.id == detailId }
                    }?.ifEmpty { listOf(RecordsRoute.RecordsList) } ?: listOf(RecordsRoute.RecordsList)
                    if (current == RecordsRoute.RecordsList) detailId = null
                    query = parts.getOrNull(3) as? String ?: ""
                    filter = (parts.getOrNull(4) as? String)?.let { name ->
                        BillFilter.entries.firstOrNull { it.name == name }
                    } ?: BillFilter.All
                    sort = (parts.getOrNull(5) as? String)?.let { name ->
                        BillSort.entries.firstOrNull { it.name == name }
                    } ?: BillSort.DueFirst
                    saving = parts.getOrNull(6) as? Boolean ?: false
                    saveId = (parts.getOrNull(7) as? Int)?.takeIf { it >= 0 }
                    saveTitle = parts.getOrNull(8) as? String ?: ""
                    savePayee = parts.getOrNull(9) as? String ?: ""
                    saveNote = parts.getOrNull(10) as? String ?: ""
                    if (!saving) saveId = null
                    undoToken = parts.getOrNull(11) as? Int ?: 0
                    val pending = parts.getOrNull(12) as? List<*>
                    val pendingBills = (pending?.getOrNull(5) as? List<*>)?.mapNotNull { billFrom(it) }
                    if (pending != null && !pendingBills.isNullOrEmpty()) {
                        pendingUndo = PendingUndo(
                            token = pending.getOrNull(0) as? Int ?: 0,
                            message = pending.getOrNull(1) as? String ?: "",
                            expiresAtMillis = pending.getOrNull(2) as? Long ?: 0L,
                            bills = pendingBills,
                            indices = (pending.getOrNull(4) as? List<*>)?.mapNotNull { it as? Int }
                                ?: pendingBills.map { 0 },
                        )
                        if (pendingUndo!!.token > undoToken) undoToken = pendingUndo!!.token
                    }
                }
            },
        )
    }
}