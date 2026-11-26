package ru.sfedu.editor.view;

import ru.sfedu.editor.model.WordFrequency;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;

final class FrequencyPanel extends JPanel {
    private final FrequencyTableModel model = new FrequencyTableModel();
    private final JTable table = new JTable(model);
    private final JLabel summary = new JLabel();

    FrequencyPanel(Consumer<String> onFilter) {
        super(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        var filter = new JTextField(18);
        var label = new JLabel("Фильтр слов");
        label.setLabelFor(filter);
        var tools = new JPanel(new FlowLayout(FlowLayout.LEADING, 6, 0));
        tools.add(label);
        tools.add(filter);
        filter.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() { onFilter.accept(filter.getText()); }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });
        table.setRowSorter(new TableRowSorter<>(model));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        add(tools, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(summary, BorderLayout.SOUTH);
    }

    void showRows(List<WordFrequency> rows, String message) {
        model.setRows(rows);
        summary.setText(message);
    }

    WordFrequency selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.row(table.convertRowIndexToModel(row));
    }
}
