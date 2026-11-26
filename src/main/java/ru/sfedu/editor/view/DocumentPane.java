package ru.sfedu.editor.view;

import ru.sfedu.editor.presenter.EditorPresenter;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.util.function.Consumer;

final class DocumentPane extends JScrollPane {
    final JTextArea area = new JTextArea();
    private boolean fromPresenter;

    DocumentPane(EditorPresenter presenter, Consumer<String> showPosition) {
        area.setFont(new Font(Font.DIALOG, Font.PLAIN, 16));
        area.setMargin(new Insets(10, 12, 10, 12));
        area.setTabSize(4);
        setViewportView(area);
        ((AbstractDocument) area.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                    throws BadLocationException {
                replace(fb, offset, 0, text, attrs);
            }
            @Override public void remove(FilterBypass fb, int offset, int length) throws BadLocationException {
                replace(fb, offset, length, "", null);
            }
            @Override public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                String inserted = text == null ? "" : text;
                fb.replace(offset, length, inserted, attrs);
                if (!fromPresenter) {
                    presenter.typed(offset, offset + length, inserted);
                }
            }
        });
        area.addCaretListener(e -> {
            Element lines = area.getDocument().getDefaultRootElement();
            int row = lines.getElementIndex(e.getDot());
            int column = e.getDot() - lines.getElement(row).getStartOffset() + 1;
            showPosition.accept("Стр. " + (row + 1) + "   Столб. " + column);
        });
    }

    void replace(int start, int end, String text) {
        fromPresenter = true;
        try {
            area.replaceRange(text, start, end);
            area.setCaretPosition(start + text.length());
        } finally {
            fromPresenter = false;
        }
    }
}
