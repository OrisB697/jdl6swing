package ru.sfedu.editor.view;

import javax.swing.*;
import java.awt.*;
import java.util.function.Predicate;

final class FragmentDialog extends JDialog {
    FragmentDialog(JFrame owner, Predicate<String> insert) {
        super(owner, "Добавить фрагмент", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        var field = new JTextArea(4, 32);
        field.setLineWrap(true);
        field.setWrapStyleWord(true);
        var label = new JLabel("Текст для вставки");
        label.setLabelFor(field);
        var add = new JButton("Вставить");
        add.addActionListener(e -> {
            if (insert.test(field.getText())) {
                dispose();
            }
        });
        var cancel = new JButton("Отмена");
        cancel.addActionListener(e -> dispose());
        var actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        actions.add(add);
        actions.add(cancel);
        var panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(label, BorderLayout.NORTH);
        panel.add(new JScrollPane(field), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        setContentPane(panel);
        getRootPane().setDefaultButton(add);
        pack();
        setLocationRelativeTo(owner);
    }
}
