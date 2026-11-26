package ru.sfedu.editor.view;

import ru.sfedu.editor.model.WordFrequency;

import javax.swing.table.AbstractTableModel;
import java.util.List;

final class FrequencyTableModel extends AbstractTableModel {
    private List<WordFrequency> rows = List.of();

    void setRows(List<WordFrequency> words) {
        rows = List.copyOf(words);
        fireTableDataChanged();
    }

    WordFrequency row(int index) { return rows.get(index); }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return 2; }
    @Override public String getColumnName(int column) { return column == 0 ? "Слово" : "Частота"; }
    @Override public Class<?> getColumnClass(int column) { return column == 0 ? String.class : Integer.class; }
    @Override public Object getValueAt(int row, int column) {
        WordFrequency word = rows.get(row);
        return column == 0 ? word.word() : word.count();
    }
}
