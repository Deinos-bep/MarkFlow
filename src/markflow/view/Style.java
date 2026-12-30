package markflow.view;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.plaf.basic.*;
import markflow.view.Icons.Glyph;

final class Style {
    final boolean dark;
    final boolean media;
    final Color bg, card, ink, muted, border, accent, soft, primary, success, error;
    final Font font = new Font("Segoe UI", Font.PLAIN, 14);

    Style(boolean dark) {
        this(dark, false);
    }

    Style(boolean dark, boolean media) {
        this.dark = dark;
        this.media = media;
        bg = color(0xF5F6FA, 0x171820);
        card = color(0xFFFFFF, 0x21232E);
        ink = color(0x1C2034, 0xF1F2FA);
        muted = color(0x646C80, 0xADB1C5);
        border = color(0xDFE2EB, 0x373A4A);
        accent = media ? color(0xA83817, 0xFF9676) : color(0x5944D9, 0xA79AFF);
        primary = media ? new Color(0xF37651) : color(0x6049E7, 0x7057EC);
        soft = media ? color(0xFFE9E2, 0x452D2B) : color(0xEEEBFF, 0x34304F);
        success = color(0x168063, 0x61D3AF);
        error = color(0xBC3E53, 0xFF8A99);
        if (media) return;
        for (String key : new String[]{"Panel", "Label", "TextField", "TextArea", "EditorPane", "Button",
                "Table", "TableHeader", "ComboBox", "CheckBox", "OptionPane", "List", "Spinner", "MenuItem"}) {
            UIManager.put(key + ".font", font);
            UIManager.put(key + ".background", card);
            UIManager.put(key + ".foreground", ink);
        }
        UIManager.put("OptionPane.messageForeground", ink);
        UIManager.put("TextField.caretForeground", ink);
        UIManager.put("TextArea.caretForeground", ink);
        UIManager.put("ComboBox.selectionBackground", soft);
        UIManager.put("ComboBox.selectionForeground", accent);
        UIManager.put("List.selectionBackground", soft);
        UIManager.put("List.selectionForeground", ink);
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
        UIManager.put("FileChooser.lookInLabelText", "Buscar en");
        UIManager.put("FileChooser.folderNameLabelText", "Carpeta");
        UIManager.put("FileChooser.fileNameLabelText", "Nombre del archivo");
        UIManager.put("FileChooser.filesOfTypeLabelText", "Tipo de archivo");
        UIManager.put("FileChooser.acceptAllFileFilterText", "Todos los archivos");
        UIManager.put("FileChooser.cancelButtonText", "Cancelar");
        UIManager.put("FileChooser.cancelButtonToolTipText", "Cancelar la selección");
        UIManager.put("FileChooser.openButtonToolTipText", "Abrir el archivo seleccionado");
        UIManager.put("FileChooser.upFolderToolTipText", "Subir un nivel");
        UIManager.put("FileChooser.homeFolderToolTipText", "Carpeta de inicio");
        UIManager.put("FileChooser.newFolderToolTipText", "Crear carpeta");
        UIManager.put("FileChooser.listViewButtonToolTipText", "Lista");
        UIManager.put("FileChooser.detailsViewButtonToolTipText", "Detalles");
        UIManager.put("FileChooser.listViewActionLabelText", "Lista");
        UIManager.put("FileChooser.detailsViewActionLabelText", "Detalles");
        UIManager.put("FileChooser.newFolderActionLabelText", "Crear carpeta");
        UIManager.put("FileChooser.refreshActionLabelText", "Actualizar");
        UIManager.put("FileChooser.viewMenuLabelText", "Vista");
        UIManager.put("FileChooser.fileNameHeaderText", "Nombre");
        UIManager.put("FileChooser.fileSizeHeaderText", "Tamaño");
        UIManager.put("FileChooser.fileTypeHeaderText", "Tipo");
        UIManager.put("FileChooser.fileDateHeaderText", "Fecha de modificación");
        UIManager.put("FileChooser.fileAttrHeaderText", "Atributos");
    }

    private Color color(int light, int darkValue) { return new Color(dark ? darkValue : light); }

    static Border padding(int top, int side) { return new EmptyBorder(top, side, top, side); }

    static JPanel panel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel row(Component... components) {
        JPanel p = panel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        for (Component component : components) p.add(component);
        return p;
    }

    static JPanel stack(Component... components) {
        JPanel p = panel(null);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (Component component : components) {
            if (component instanceof JComponent c) c.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(component);
        }
        return p;
    }

    static JPanel horizontal(Component left, Component right) {
        JPanel p = panel(new BorderLayout(12, 0));
        p.add(left, BorderLayout.CENTER);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    static Component gap(int size) { return Box.createRigidArea(new Dimension(size, size)); }

    JLabel label(String text, int size, boolean bold, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font.deriveFont(bold ? Font.BOLD : Font.PLAIN, (float) size));
        label.setForeground(color);
        return label;
    }

    JLabel title(String text) { return label(text, 27, true, ink); }
    JLabel heading(String text) { return label(text, 16, true, ink); }
    JLabel hint(String text) {
        JLabel hint = label(text, 13, false, muted);
        hint.setBorder(new EmptyBorder(0, 0, 0, 10));
        return hint;
    }

    JPanel card(LayoutManager layout, int inset) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics source) {
                Graphics2D g = (Graphics2D) source.create();
                Icons.smooth(g);
                g.setColor(card);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g.setColor(border);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(padding(inset, inset));
        return p;
    }

    JButton button(String text, Glyph glyph, boolean filled, Runnable action) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics source) {
                Graphics2D g = (Graphics2D) source.create();
                Icons.smooth(g);
                boolean hover = getModel().isRollover() || getModel().isPressed();
                boolean selected = isSelected();
                Color fill = filled ? (isEnabled() ? primary : border) : selected || hover ? soft : card;
                if (filled && hover && isEnabled()) fill = media ? new Color(0xFF926F) : primary.darker();
                g.setColor(fill);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (!filled && !Boolean.TRUE.equals(getClientProperty("flat")) || hasFocus()) {
                    g.setColor(hasFocus() ? accent : border);
                    g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                g.dispose();
                Color foreground = filled ? (media ? new Color(0x321910) : Color.WHITE) : selected || hover ? accent : ink;
                setForeground(isEnabled() ? foreground : muted);
                super.paintComponent(source);
            }
        };
        b.setName(text);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setBorder(padding(9, 14));
        b.setFont(font.deriveFont(Font.BOLD, 13f));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setIconTextGap(8);
        if (glyph != null) b.setIcon(Icons.icon(glyph, 17, null));
        b.addActionListener(e -> action.run());
        return b;
    }

    JButton iconButton(Glyph glyph, String tooltip, Runnable action) {
        JButton b = button("", glyph, false, action);
        b.setName(tooltip);
        b.setToolTipText(tooltip);
        b.getAccessibleContext().setAccessibleName(tooltip);
        b.setBorder(padding(9, 10));
        return b;
    }

    JTextField field(int columns) {
        JTextField field = new JTextField(columns);
        field.setBorder(new CompoundBorder(new LineBorder(border, 1, true), padding(8, 10)));
        field.setSelectionColor(soft);
        field.setSelectedTextColor(ink);
        return field;
    }

    <T> JComboBox<T> combo(T[] values) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton arrow = new JButton(Icons.icon(Glyph.DOWN, 16, muted));
                arrow.setBorder(padding(0, 8));
                arrow.setContentAreaFilled(false);
                return arrow;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
                g.setColor(card);
                g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            }
            @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
                if (comboBox.isEnabled()) {
                    super.paintCurrentValue(g, bounds, hasFocus);
                } else if (comboBox.getSelectedItem() != null) {
                    g.setFont(font);
                    g.setColor(muted);
                    g.drawString(comboBox.getSelectedItem().toString(), bounds.x + 3,
                            bounds.y + (bounds.height + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
                }
            }
        });
        box.setBorder(new CompoundBorder(new LineBorder(border, 1, true), padding(6, 7)));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setBackground(selected ? soft : card);
                setForeground(selected ? accent : ink);
                return this;
            }
        });
        return box;
    }

    JScrollPane scroll(JComponent view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(new EmptyBorder(0, 0, 0, 0));
        scroll.setViewportBorder(null);
        scroll.getViewport().setBackground(card);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        for (JScrollBar bar : new JScrollBar[]{scroll.getVerticalScrollBar(), scroll.getHorizontalScrollBar()}) {
            bar.setUI(new BasicScrollBarUI() {
                @Override protected void configureScrollBarColors() { thumbColor = muted; trackColor = card; }
                @Override protected JButton createDecreaseButton(int orientation) { return empty(); }
                @Override protected JButton createIncreaseButton(int orientation) { return empty(); }
                private JButton empty() {
                    JButton b = new JButton();
                    b.setPreferredSize(new Dimension());
                    return b;
                }
                @Override protected void paintThumb(Graphics source, JComponent c, Rectangle r) {
                    Graphics2D g = (Graphics2D) source.create();
                    Icons.smooth(g);
                    g.setColor(border);
                    g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 7, 7);
                    g.dispose();
                }
            });
            bar.setPreferredSize(new Dimension(11, 11));
        }
        return scroll;
    }

    JCheckBox check(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setOpaque(false);
        box.setBorder(padding(6, 0));
        box.setIconTextGap(10);
        box.setIcon(new Icon() {
            public int getIconWidth() { return 18; }
            public int getIconHeight() { return 18; }
            public void paintIcon(Component c, Graphics source, int x, int y) {
                Graphics2D g = (Graphics2D) source.create();
                Icons.smooth(g);
                g.setColor(box.isSelected() ? primary : muted);
                if (box.isSelected()) {
                    g.fillRoundRect(x, y, 18, 18, 6, 6);
                    Icons.icon(Glyph.CHECK, 16, media ? new Color(0x321910) : Color.WHITE).paintIcon(c, g, x + 1, y + 1);
                } else g.drawRoundRect(x, y, 17, 17, 6, 6);
                g.dispose();
            }
        });
        return box;
    }
}
