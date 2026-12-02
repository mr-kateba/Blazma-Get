package xdm.app.ui.components

import xdm.app.ui.Nakhla
import java.awt.Color
import java.awt.Component
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.swing.JLabel
import javax.swing.JList
import javax.swing.ListCellRenderer
import javax.swing.SwingConstants
import javax.swing.border.EmptyBorder

/**
 * Sidebar entries as a plain text list: the selected one sits on a raised fill with a 3 px yellow
 * edge on its leading side. The hover fill is painted by [HoverPillList] underneath, so it can
 * slide between rows.
 */
class FilterListRenderer : ListCellRenderer<FilterItem> {
    companion object {
        /** Hover fill behind an entry (drawn by [HoverPillList]). */
        fun pillColor(): Color = Nakhla.buttonHover

        const val ROW_HEIGHT = 40
        const val GAP = 1

        /** The resting face of an unselected entry: nothing, the sidebar shows through. */
        fun paintRest(g: Graphics2D, x: Int, y: Int, w: Int, h: Int) {}
    }

    private val label = NavLabel().apply {
        iconTextGap = 10
        border = EmptyBorder(0, 14, 0, 14)
        horizontalAlignment = SwingConstants.LEADING
    }

    override fun getListCellRendererComponent(
        list: JList<out FilterItem>,
        value: FilterItem,
        index: Int,
        isSelected: Boolean,
        cellHasFocus: Boolean
    ): Component {
        label.apply {
            text = value.text
            selected = isSelected
            font = list.font.deriveFont(if (isSelected) Font.BOLD else Font.PLAIN, list.font.size2D + 1f)
            foreground = if (isSelected) Nakhla.text else Nakhla.muted
            icon = if (isSelected) value.selectedIcon else value.icon
            componentOrientation = list.componentOrientation
        }
        return label
    }

    private class NavLabel : JLabel() {
        var selected = false

        override fun paintComponent(g: Graphics) {
            if (selected) {
                val g2 = g.create() as Graphics2D
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g2.color = Nakhla.raised
                g2.fillRoundRect(0, GAP, width, height - GAP * 2, Nakhla.BUTTON_ARC, Nakhla.BUTTON_ARC)
                g2.color = Nakhla.accent
                val ltr = componentOrientation.isLeftToRight
                g2.fillRect(if (ltr) 0 else width - 3, GAP, 3, height - GAP * 2)
                g2.dispose()
            }
            super.paintComponent(g)
        }
    }
}
