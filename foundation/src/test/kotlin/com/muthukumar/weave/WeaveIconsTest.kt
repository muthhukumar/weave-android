package com.muthukumar.weave

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The icon contract (F-ICONS): every role has a drawing, the five filled variants are drawings of their own, and a
 * theme's own set that leaves the filled variants out falls back to the outline ones.
 */
class WeaveIconsTest {
    @Test
    fun theSetHasEveryRoleInOrder() {
        // A role added here without a drawing in tools/icons/build.mjs, or one dropped from the set, fails this.
        assertEquals(140, roleNames().size)
        assertEquals(
            listOf("heartFilled", "starFilled", "bookmarkFilled", "thumbsUpFilled", "thumbsDownFilled"),
            roleNames().takeLast(5),
        )
    }

    @Test
    fun everyRoleHasADrawing() {
        val icons = WeaveIcons.Default
        for (name in roleNames()) {
            assertTrue("Weave.icons.$name has no paths", iconNamed(icons, name).root.size > 0)
        }
    }

    @Test
    fun filledVariantsAreDrawnSolid() {
        val icons = WeaveIcons.Default
        val pairs = listOf(
            "heart" to (icons.heart to icons.heartFilled),
            "star" to (icons.star to icons.starFilled),
            "bookmark" to (icons.bookmark to icons.bookmarkFilled),
            "thumbsUp" to (icons.thumbsUp to icons.thumbsUpFilled),
            "thumbsDown" to (icons.thumbsDown to icons.thumbsDownFilled),
        )
        for ((name, pair) in pairs) {
            val (outline, filled) = pair
            assertFalse("Weave.icons.$name is drawn solid, not outlined", outline.fills().any { it })
            assertTrue("Weave.icons.${name}Filled is only the outline drawing", filled.fills().any { it })
        }
    }

    @Test
    fun aSetWithoutTheFilledVariantsFallsBackToTheOutline() {
        // A theme with its own icon set writes this: every role it knows, and none of the filled ones.
        val own = outlineOnlySet(WeaveIcons.Default)
        assertSame(own.heart, own.heartFilled)
        assertSame(own.star, own.starFilled)
        assertSame(own.bookmark, own.bookmarkFilled)
        assertSame(own.thumbsUp, own.thumbsUpFilled)
        assertSame(own.thumbsDown, own.thumbsDownFilled)
    }

    /**
     * Every role of a theme's own set, none of the filled variants — the constructor call a theme with custom icons
     * makes. It is written out in full so that removing a filled variant's default no longer compiles.
     */
    private fun outlineOnlySet(d: WeaveIcons): WeaveIcons = WeaveIcons(
        add = d.add, minus = d.minus, close = d.close, back = d.back,
        check = d.check, more = d.more, search = d.search, delete = d.delete,
        edit = d.edit, chevron = d.chevron, chevronDown = d.chevronDown, sort = d.sort,
        share = d.share, copy = d.copy, settings = d.settings, info = d.info,
        warning = d.warning, external = d.external, lock = d.lock, globe = d.globe,
        calendar = d.calendar, clock = d.clock, mic = d.mic, send = d.send,
        stop = d.stop, attach = d.attach, camera = d.camera, photo = d.photo,
        file = d.file, pin = d.pin, archive = d.archive, refresh = d.refresh,
        link = d.link, menu = d.menu, thumbsUp = d.thumbsUp, thumbsDown = d.thumbsDown,
        chevronUp = d.chevronUp, forward = d.forward, filter = d.filter, tag = d.tag,
        folder = d.folder, star = d.star, bell = d.bell, history = d.history,
        restore = d.restore, user = d.user, signOut = d.signOut, mail = d.mail,
        visible = d.visible, hidden = d.hidden, download = d.download, upload = d.upload,
        offline = d.offline, heart = d.heart, bookmark = d.bookmark, comment = d.comment,
        reply = d.reply, repost = d.repost, mention = d.mention, hash = d.hash,
        reaction = d.reaction, image = d.image, video = d.video, play = d.play,
        pause = d.pause, volume = d.volume, mapPin = d.mapPin, qrCode = d.qrCode,
        fingerprint = d.fingerprint, face = d.face, key = d.key, shield = d.shield,
        wallet = d.wallet, card = d.card, receipt = d.receipt, trendUp = d.trendUp,
        trendDown = d.trendDown, incoming = d.incoming, outgoing = d.outgoing, chartBar = d.chartBar,
        chartPie = d.chartPie, list = d.list, grid = d.grid, board = d.board,
        timer = d.timer, flag = d.flag, success = d.success, error = d.error,
        alert = d.alert, pending = d.pending, cloud = d.cloud, cloudOff = d.cloudOff,
        sun = d.sun, moon = d.moon, system = d.system, terminal = d.terminal,
        code = d.code, bot = d.bot, sparkles = d.sparkles, users = d.users,
        userPlus = d.userPlus, signIn = d.signIn, plug = d.plug, sliders = d.sliders,
        dragHandle = d.dragHandle, expand = d.expand, collapse = d.collapse, zoomIn = d.zoomIn,
        zoomOut = d.zoomOut, undo = d.undo, redo = d.redo, bold = d.bold,
        italic = d.italic, strikethrough = d.strikethrough, listOrdered = d.listOrdered, listChecks = d.listChecks,
        quote = d.quote, heading = d.heading, keyboard = d.keyboard, command = d.command,
        help = d.help, award = d.award, flame = d.flame, target = d.target,
        layers = d.layers, inbox = d.inbox, phone = d.phone, arrowUp = d.arrowUp,
        arrowDown = d.arrowDown, panel = d.panel, diff = d.diff, crop = d.crop,
        rotate = d.rotate, palette = d.palette, backspace = d.backspace,
    )

    private fun roleNames(): List<String> =
        WeaveIcons::class.java.declaredFields
            .filter { it.type == ImageVector::class.java }
            .map { it.name }

    /** One flag per path: whether the path is filled as well as stroked. */
    private fun ImageVector.fills(): List<Boolean> =
        (0 until root.size).map { (root[it] as VectorPath).fill != null }

    private fun iconNamed(icons: WeaveIcons, name: String): ImageVector =
        WeaveIcons::class.java.getDeclaredField(name).run { isAccessible = true; get(icons) as ImageVector }
}
