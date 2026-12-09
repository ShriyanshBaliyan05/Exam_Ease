package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

public class Theme {
    // ExamEase Color Tokens
    public static final Color PRIMARY = new Color(37, 75, 135);        // #254B87
    public static final Color PRIMARY_DARK = new Color(27, 56, 102);   // #1B3866
    public static final Color PRIMARY_SOFT = new Color(232, 238, 247); // #E8EEF7
    public static final Color SECONDARY = new Color(71, 121, 184);     // #4779B8
    public static final Color CANVAS = new Color(245, 247, 250);       // #F5F7FA
    public static final Color SURFACE = Color.WHITE;
    public static final Color INK = new Color(31, 41, 55);             // #1F2937
    public static final Color MUTED = new Color(107, 114, 128);        // #6B7280
    public static final Color LINE = new Color(227, 231, 237);         // #E3E7ED
    public static final Color ROW_ALT = new Color(249, 250, 252);

    public static final Color SUCCESS = new Color(22, 163, 106);       // #16A36A
    public static final Color SUCCESS_SOFT = new Color(231, 246, 239); // #E7F6EF
    public static final Color SUCCESS_INK = new Color(13, 122, 79);    // #0D7A4F

    public static final Color WARNING = new Color(230, 162, 60);       // #E6A23C
    public static final Color WARNING_SOFT = new Color(253, 243, 225); // #FDF3E1
    public static final Color WARNING_INK = new Color(138, 90, 11);    // #8A5A0B

    public static final Color DANGER = new Color(220, 76, 76);         // #DC4C4C
    public static final Color DANGER_SOFT = new Color(252, 235, 235);  // #FCEBEB
    public static final Color DANGER_INK = new Color(176, 47, 47);     // #B02F2F

    // Fonts
    public static final String FONT_FAMILY = resolveFontFamily();
    public static final Font FONT_TITLE = new Font(FONT_FAMILY, Font.BOLD, 22);
    public static final Font FONT_H2 = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_H3 = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_KPI = new Font(FONT_FAMILY, Font.BOLD, 26);
    public static final Font FONT_MONO = new Font(Font.MONOSPACED, Font.BOLD, 20);

    private static String resolveFontFamily() {
        String[] preferred = {"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "SansSerif"};
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String pref : preferred) {
            for (String av : available) {
                if (av.equalsIgnoreCase(pref)) return av;
            }
        }
        return Font.SANS_SERIF;
    }

    public static void applyGlobalDefaults() {
        UIManager.put("Panel.background", CANVAS);
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("OptionPane.messageFont", FONT_BODY);
        UIManager.put("OptionPane.buttonFont", FONT_BODY_BOLD);
        UIManager.put("Label.font", FONT_BODY);
        UIManager.put("TextField.font", FONT_BODY);
        UIManager.put("PasswordField.font", FONT_BODY);
        UIManager.put("TextArea.font", FONT_BODY);
        UIManager.put("ComboBox.font", FONT_BODY);
        UIManager.put("CheckBox.font", FONT_BODY);
        UIManager.put("RadioButton.font", FONT_BODY);
        UIManager.put("TabbedPane.font", FONT_BODY_BOLD);
    }

    public static class RoundedButton extends JButton {
        private Color baseBg;
        private Color hoverBg;
        private Color fgColor;
        private Color borderColor;
        private boolean hovered = false;

        public RoundedButton(String text, Color bg, Color hover, Color fg, Color border) {
            super(text);
            this.baseBg = bg;
            this.hoverBg = hover;
            this.fgColor = fg;
            this.borderColor = border;
            setFont(FONT_BODY_BOLD);
            setForeground(fg);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMargin(new Insets(8, 16, 8, 16));
            setBorder(new EmptyBorder(8, 16, 8, 16));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        public void setColors(Color bg, Color hover, Color fg, Color border) {
            this.baseBg = bg;
            this.hoverBg = hover;
            this.fgColor = fg;
            this.borderColor = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            Color fill = !isEnabled() ? new Color(229, 231, 235) : (hovered ? hoverBg : baseBg);
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, w - 1, h - 1, 8, 8));
            if (borderColor != null) {
                g2.setColor(isEnabled() ? borderColor : LINE);
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, w - 2, h - 2, 8, 8));
            }
            g2.dispose();
            setForeground(isEnabled() ? fgColor : MUTED);
            super.paintComponent(g);
        }
    }

    public static RoundedButton primaryButton(String text) {
        return new RoundedButton(text, PRIMARY, PRIMARY_DARK, Color.WHITE, null);
    }

    public static RoundedButton secondaryButton(String text) {
        return new RoundedButton(text, SURFACE, PRIMARY_SOFT, INK, LINE);
    }

    public static RoundedButton dangerButton(String text) {
        return new RoundedButton(text, DANGER_INK, new Color(145, 32, 32), Color.WHITE, null);
    }

    public static RoundedButton dangerOutlineButton(String text) {
        return new RoundedButton(text, SURFACE, DANGER_SOFT, DANGER_INK, DANGER);
    }

    public static RoundedButton successButton(String text) {
        return new RoundedButton(text, SUCCESS, SUCCESS_INK, Color.WHITE, null);
    }

    public static class CardPanel extends JPanel {
        public CardPanel() {
            this(new BorderLayout());
        }

        public CardPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(16, 18, 16, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(SURFACE);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 12, 12));
            g2.setColor(LINE);
            g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 2, getHeight() - 2, 12, 12));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static JLabel badge(String text, Color bg, Color fg) {
        JLabel lbl = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 14, 14));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
        lbl.setForeground(fg);
        lbl.setOpaque(false);
        lbl.setBorder(new EmptyBorder(3, 10, 3, 10));
        return lbl;
    }

    public static JLabel statusBadge(String status) {
        if (status == null) status = "";
        return switch (status.toUpperCase()) {
            case "PUBLISHED", "ACTIVE", "EVALUATED", "AVAILABLE" -> badge(formatLabel(status), SUCCESS_SOFT, SUCCESS_INK);
            case "IN_PROGRESS", "AUTO_SUBMITTED", "PENDING" -> badge(formatLabel(status), WARNING_SOFT, WARNING_INK);
            case "INACTIVE" -> badge("Inactive", DANGER_SOFT, DANGER_INK);
            case "COMPLETED", "SUBMITTED", "UPCOMING" -> badge(formatLabel(status), PRIMARY_SOFT, PRIMARY);
            default -> badge(formatLabel(status), new Color(243, 244, 246), MUTED);
        };
    }

    private static String formatLabel(String s) {
        String clean = s.replace('_', ' ').toLowerCase();
        if (clean.isEmpty()) return clean;
        return Character.toUpperCase(clean.charAt(0)) + clean.substring(1);
    }

    public static JPanel statCard(String label, String value, String hint, Color accent) {
        CardPanel card = new CardPanel(new BorderLayout(0, 6));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel lbl = new JLabel(label);
        lbl.setFont(FONT_SMALL_BOLD);
        lbl.setForeground(MUTED);
        JPanel dot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillOval(0, 0, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(10, 10));
        top.add(lbl, BorderLayout.WEST);
        top.add(dot, BorderLayout.EAST);

        JLabel val = new JLabel(value);
        val.setFont(FONT_KPI);
        val.setForeground(INK);

        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);

        if (hint != null && !hint.isBlank()) {
            JLabel h = new JLabel(hint);
            h.setFont(FONT_SMALL);
            h.setForeground(MUTED);
            card.add(h, BorderLayout.SOUTH);
        }
        return card;
    }

    public static JPanel pageHeader(String title, String subtitle, JComponent... rightActions) {
        JPanel header = new JPanel(new BorderLayout(16, 4));
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel t = new JLabel(title);
        t.setFont(FONT_TITLE);
        t.setForeground(INK);
        left.add(t);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(FONT_BODY);
            s.setForeground(MUTED);
            s.setBorder(new EmptyBorder(3, 0, 0, 0));
            left.add(s);
        }
        header.add(left, BorderLayout.WEST);

        if (rightActions != null && rightActions.length > 0) {
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            right.setOpaque(false);
            for (JComponent c : rightActions) right.add(c);
            header.add(right, BorderLayout.EAST);
        }
        return header;
    }

    public static void styleTextField(JTextField field) {
        field.setFont(FONT_BODY);
        field.setForeground(INK);
        field.setBackground(SURFACE);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(209, 213, 219), 1, true),
                new EmptyBorder(7, 10, 7, 10)
        ));
    }

    public static void styleTextArea(JTextArea area) {
        area.setFont(FONT_BODY);
        area.setForeground(INK);
        area.setBackground(SURFACE);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(new EmptyBorder(8, 10, 8, 10));
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setForeground(INK);
        table.setBackground(SURFACE);
        table.setRowHeight(36);
        table.setShowGrid(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(LINE);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(PRIMARY_SOFT);
        table.setSelectionForeground(PRIMARY_DARK);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_SMALL_BOLD);
        header.setForeground(MUTED);
        header.setBackground(CANVAS);
        header.setPreferredSize(new Dimension(0, 36));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, LINE));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object val, boolean isSelected, boolean hasFocus, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, isSelected, hasFocus, row, col);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    setBackground(row % 2 == 0 ? SURFACE : ROW_ALT);
                    setForeground(INK);
                }
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, cellRenderer);
    }

    public static JScrollPane cleanScrollPane(Component comp) {
        JScrollPane sp = new JScrollPane(comp);
        sp.setBorder(BorderFactory.createLineBorder(LINE));
        sp.getViewport().setBackground(SURFACE);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    public static void showError(Component parent, Throwable ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "An unexpected error occurred.";
        JOptionPane.showMessageDialog(parent, msg, "ExamEase", JOptionPane.ERROR_MESSAGE);
    }

    // ----------------- Pure Java2D Charts -----------------

    public static class ChartSlice {
        public final String label;
        public final double value;
        public final Color color;
        public ChartSlice(String label, double value, Color color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    public static class DonutChartPanel extends JPanel {
        private final List<ChartSlice> slices;
        private final String centerLabel;

        public DonutChartPanel(List<ChartSlice> slices, String centerLabel) {
            this.slices = slices;
            this.centerLabel = centerLabel;
            setOpaque(false);
            setPreferredSize(new Dimension(280, 210));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            double total = 0;
            for (ChartSlice s : slices) total += s.value;

            int size = Math.min(getWidth() - 140, getHeight() - 24);
            size = Math.max(100, Math.min(size, 170));
            int cx = 20 + size / 2;
            int cy = getHeight() / 2;
            int x = cx - size / 2;
            int y = cy - size / 2;

            if (total <= 0) {
                g2.setColor(LINE);
                g2.fillOval(x, y, size, size);
            } else {
                double startAngle = 90.0;
                for (ChartSlice s : slices) {
                    if (s.value <= 0) continue;
                    double extent = -(s.value / total) * 360.0;
                    g2.setColor(s.color);
                    g2.fill(new Arc2D.Double(x, y, size, size, startAngle, extent, Arc2D.PIE));
                    startAngle += extent;
                }
            }

            int inner = (int) (size * 0.58);
            g2.setColor(SURFACE);
            g2.fillOval(cx - inner / 2, cy - inner / 2, inner, inner);

            // Center text
            g2.setColor(INK);
            g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 20));
            String totalStr = String.valueOf((int) Math.round(total));
            FontMetrics fm1 = g2.getFontMetrics();
            g2.drawString(totalStr, cx - fm1.stringWidth(totalStr) / 2, cy + 4);

            g2.setColor(MUTED);
            g2.setFont(FONT_SMALL);
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(centerLabel, cx - fm2.stringWidth(centerLabel) / 2, cy + 20);

            // Legend on right
            int lx = x + size + 24;
            int ly = Math.max(24, cy - (slices.size() * 24) / 2 + 12);
            for (ChartSlice s : slices) {
                g2.setColor(s.color);
                g2.fillRoundRect(lx, ly - 10, 12, 12, 3, 3);
                g2.setColor(INK);
                g2.setFont(FONT_SMALL);
                g2.drawString(s.label + ": " + (int) Math.round(s.value), lx + 18, ly);
                ly += 24;
            }
            g2.dispose();
        }
    }

    public static class BarChartPanel extends JPanel {
        private final List<ChartSlice> bars;
        private final String unit;
        private final double maxVal;

        public BarChartPanel(List<ChartSlice> bars, String unit, double maxVal) {
            this.bars = bars;
            this.unit = unit;
            this.maxVal = maxVal;
            setOpaque(false);
            setPreferredSize(new Dimension(360, 210));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            if (bars.isEmpty()) {
                g2.setColor(MUTED);
                g2.setFont(FONT_BODY);
                String msg = "No chart data available yet.";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(msg, (getWidth() - fm.stringWidth(msg)) / 2, getHeight() / 2);
                g2.dispose();
                return;
            }

            int padLeft = 38, padRight = 16, padTop = 22, padBottom = 38;
            int chartW = Math.max(100, getWidth() - padLeft - padRight);
            int chartH = Math.max(80, getHeight() - padTop - padBottom);

            double ceil = maxVal;
            if (ceil <= 0) {
                for (ChartSlice b : bars) ceil = Math.max(ceil, b.value);
                ceil = Math.max(1, Math.ceil(ceil));
            }

            // Grid lines
            g2.setFont(new Font(FONT_FAMILY, Font.PLAIN, 10));
            for (int i = 0; i <= 4; i++) {
                int gy = padTop + chartH - (int) (chartH * (i / 4.0));
                g2.setColor(LINE);
                g2.drawLine(padLeft, gy, padLeft + chartW, gy);
                g2.setColor(MUTED);
                String tick = String.valueOf((int) Math.round(ceil * i / 4.0)) + unit;
                g2.drawString(tick, 4, gy + 4);
            }

            int count = bars.size();
            int slotW = chartW / count;
            int barW = Math.max(16, Math.min(48, (int) (slotW * 0.55)));

            for (int i = 0; i < count; i++) {
                ChartSlice b = bars.get(i);
                int bh = (int) Math.round((Math.min(b.value, ceil) / ceil) * chartH);
                int bx = padLeft + i * slotW + (slotW - barW) / 2;
                int by = padTop + chartH - bh;

                g2.setColor(b.color);
                g2.fill(new RoundRectangle2D.Float(bx, by, barW, Math.max(2, bh), 6, 6));

                // Value label above bar
                g2.setColor(INK);
                g2.setFont(new Font(FONT_FAMILY, Font.BOLD, 11));
                String vLabel = (b.value == Math.rint(b.value) ? String.valueOf((int) b.value) : String.format("%.1f", b.value)) + unit;
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(vLabel, bx + (barW - fm.stringWidth(vLabel)) / 2, Math.max(12, by - 5));

                // X-axis label
                g2.setColor(MUTED);
                g2.setFont(new Font(FONT_FAMILY, Font.PLAIN, 11));
                String xLab = b.label.length() > 13 ? b.label.substring(0, 12) + ".." : b.label;
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString(xLab, bx + (barW - fm2.stringWidth(xLab)) / 2, padTop + chartH + 18);
            }
            g2.dispose();
        }
    }
}
