package xdm.app.ui

import com.formdev.flatlaf.FlatLaf
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints

/**
 * The Nakhla design tokens (ink and yellow), shared by every Nakhla tool: an ink background,
 * flat panels separated by 1 px lines, and yellow used only as a fill for the one primary action,
 * the active item's edge and progress. Text on yellow is always ink. Custom-painted components
 * take their colours from here so both themes stay consistent.
 */
object Nakhla {
    private val dark get() = FlatLaf.isLafDark()

    /** Window background. */
    val background: Color get() = if (dark) Color(0x0B0B0C) else Color(0xF3F3F0)

    /** Panels and inputs. */
    val panel: Color get() = if (dark) Color(0x141416) else Color(0xFFFFFF)

    /** Raised surfaces: buttons, the selected sidebar entry. */
    val raised: Color get() = if (dark) Color(0x1C1C1F) else Color(0xFFFFFF)

    /** A row or panel under the mouse. */
    val panelHover: Color get() = if (dark) Color(0x141416) else Color(0xEAEAE5)

    /** A button under the mouse. */
    val buttonHover: Color get() = if (dark) Color(0x232327) else Color(0xEAEAE5)

    /** Outline of buttons and inputs. */
    val outline: Color get() = if (dark) Color(0x3A3A40) else Color(0xC9C9C2)

    /** 1 px dividers between rows and around panels. */
    val border: Color get() = if (dark) Color(0x2B2B2F) else Color(0xDEDED8)

    /** A stronger line. */
    val borderStrong: Color get() = if (dark) Color(0x3A3A40) else Color(0xC9C9C2)

    val text: Color get() = if (dark) Color(0xF3F3F0) else Color(0x0B0B0C)

    /** Secondary text. */
    val muted: Color get() = if (dark) Color(0xA6A6A0) else Color(0x55554F)

    /** Hints and disabled text. */
    val faint: Color get() = if (dark) Color(0x6E6E69) else Color(0x8A8A84)

    /** The Nakhla yellow, used as a fill. */
    val accent: Color get() = Color(0xF5C518)

    /** The yellow under the mouse. */
    val accentHover: Color get() = Color(0xFFD43B)

    /** Accent-coloured text: yellow on ink, dark ochre on paper (yellow text is unreadable there). */
    val accentText: Color get() = if (dark) Color(0xF5C518) else Color(0x7A5C00)

    /** Text and glyphs drawn on a yellow fill. */
    val onAccent: Color get() = Color(0x0B0B0C)

    /** Faint yellow behind a selected item. */
    fun accentTint(alpha: Int = 38): Color = accent.let { Color(it.red, it.green, it.blue, alpha) }

    val success: Color get() = if (dark) Color(0x4CC38A) else Color(0x11804F)
    val warning: Color get() = if (dark) Color(0xFF9F1A) else Color(0xB86200)
    val danger: Color get() = if (dark) Color(0xFF5A4E) else Color(0xC9372C)

    /** Corner arc (diameter) of panels: a 4 px radius. */
    const val RADIUS = 8

    /** Corner arc (diameter) of buttons, inputs and tags: a 2 px radius. */
    const val BUTTON_ARC = 4

    /** Heading font family (Readex Pro, bundled under the SIL OFL). */
    const val HEADING_FAMILY = "Readex Pro"

    /**
     * Registers the bundled Readex Pro (headings) with AWT. Safe to call more than once and
     * headless; a missing or broken font file only means headings fall back to the body font.
     */
    fun registerFonts() {
        runCatching {
            Nakhla::class.java.getResourceAsStream("/fonts/ReadexPro.ttf")?.use {
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .registerFont(Font.createFont(Font.TRUETYPE_FONT, it))
            }
        }
    }

    /** A heading font of [size] pt in Readex Pro, falling back to [base] when it is missing. */
    fun headingFont(base: Font, size: Float, style: Int = Font.BOLD): Font {
        val f = Font(HEADING_FAMILY, style, size.toInt())
        return if (f.family == HEADING_FAMILY) f.deriveFont(style, size) else base.deriveFont(style, size)
    }

    /**
     * Paints a flat button face: a raised fill with a 1 px line, the hover fill under the mouse,
     * or solid yellow when selected.
     */
    fun paintButton(g: Graphics, x: Int, y: Int, w: Int, h: Int, selected: Boolean, hovered: Boolean = false) {
        val g2 = g.create() as Graphics2D
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2.color = when {
            selected -> accent
            hovered -> buttonHover
            else -> raised
        }
        g2.fillRoundRect(x, y, w, h, BUTTON_ARC, BUTTON_ARC)
        if (!selected) {
            g2.color = outline
            g2.drawRoundRect(x, y, w - 1, h - 1, BUTTON_ARC, BUTTON_ARC)
        }
        g2.dispose()
    }
}
