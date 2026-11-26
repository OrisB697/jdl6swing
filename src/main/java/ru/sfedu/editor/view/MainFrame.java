package ru.sfedu.editor.view;

import ru.sfedu.editor.model.TextFile;
import ru.sfedu.editor.model.WordAnalyzer;
import ru.sfedu.editor.model.WordFrequency;
import ru.sfedu.editor.presenter.EditorPresenter;
import ru.sfedu.editor.presenter.EditorView;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

final class MainFrame extends JFrame implements EditorView {
    private final EditorPresenter presenter = new EditorPresenter(this);
    private final JLabel status = new JLabel();
    private final JLabel position = new JLabel("Стр. 1   Столб. 1");
    private final JLabel wordCount = new JLabel();
    private final DocumentPane document = new DocumentPane(presenter, position::setText);
    private final FrequencyPanel frequencies = new FrequencyPanel(presenter::filter);
    private final JTabbedPane tabs = new JTabbedPane();
    private final JTextField query = new JTextField(18);
    private final JButton analyze = new JButton("Анализировать");
    private final JProgressBar progress = new JProgressBar(0, 100);
    private final JButton cancel = new JButton("Отмена");
    private final JMenu fileMenu = new JMenu("Файл");
    private final JMenu editMenu = new JMenu("Правка");
    private final JFileChooser chooser = new JFileChooser(".");
    private SwingWorker<?, ?> worker;
    private boolean fileBusy;

    MainFrame() {
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exit(); }
        });
        chooser.setFileFilter(new FileNameExtensionFilter("Текст UTF-8 (*.txt)", "txt"));
        setJMenuBar(menu());
        var root = new JPanel(new BorderLayout(0, 8));
        root.setBorder(BorderFactory.createEmptyBorder(10, 10, 8, 10));
        root.add(searchBar(), BorderLayout.NORTH);
        tabs.addTab("Документ", document);
        tabs.addTab("Топ-20 слов", frequencies);
        root.add(tabs, BorderLayout.CENTER);
        root.add(statusBar(), BorderLayout.SOUTH);
        setContentPane(root);
        setMinimumSize(new Dimension(590, 340));
        setSize(820, 520);
        setLocationRelativeTo(null);
        presenter.newDocument();
    }

    private JMenuBar menu() {
        var bar = new JMenuBar();
        item(fileMenu, "Создать", () -> {
            if (presenter.mayDiscard()) {
                presenter.newDocument();
                tabs.setSelectedIndex(0);
            }
        });
        item(fileMenu, "Открыть…", this::open);
        item(fileMenu, "Сохранить как…", this::save);
        fileMenu.addSeparator();
        item(fileMenu, "Выход", this::exit);
        item(editMenu, "Добавить фрагмент…", this::addFragment);
        item(editMenu, "Удалить", this::delete);
        var help = new JMenu("Справка");
        item(help, "О программе", () -> JOptionPane.showMessageDialog(this,
                "Текстовый редактор UTF-8\nЧастоты слов и поиск подстроки\nПрактическая работа № 14",
                "О программе", JOptionPane.INFORMATION_MESSAGE));
        bar.add(fileMenu);
        bar.add(editMenu);
        bar.add(help);
        return bar;
    }

    private static void item(JMenu menu, String name, Runnable action) {
        var item = new JMenuItem(name);
        item.addActionListener(e -> action.run());
        menu.add(item);
    }

    private JPanel searchBar() {
        var panel = new JPanel(new BorderLayout(8, 0));
        var label = new JLabel("Подстрока поиска");
        label.setLabelFor(query);
        query.setToolTipText("С учётом регистра. Пустое поле — только частоты слов.");
        analyze.addActionListener(e -> analyze());
        query.addActionListener(e -> analyze.doClick());
        panel.add(label, BorderLayout.WEST);
        panel.add(query, BorderLayout.CENTER);
        panel.add(analyze, BorderLayout.EAST);
        return panel;
    }

    private JPanel statusBar() {
        var counters = new JPanel(new FlowLayout(FlowLayout.LEADING, 8, 0));
        counters.add(position);
        counters.add(wordCount);
        var job = new JPanel(new FlowLayout(FlowLayout.TRAILING, 6, 0));
        progress.setStringPainted(true);
        progress.setVisible(false);
        cancel.setVisible(false);
        cancel.addActionListener(e -> cancelAnalysis());
        job.add(progress);
        job.add(cancel);
        var panel = new JPanel(new BorderLayout(8, 2));
        panel.add(status, BorderLayout.CENTER);
        panel.add(job, BorderLayout.EAST);
        panel.add(counters, BorderLayout.SOUTH);
        return panel;
    }

    private void addFragment() {
        tabs.setSelectedIndex(0);
        int start = document.area.getSelectionStart();
        int end = document.area.getSelectionEnd();
        new FragmentDialog(this, text -> presenter.insert(start, end, text)).setVisible(true);
    }

    private void delete() {
        if (tabs.getSelectedIndex() == 0) {
            presenter.deleteRange(document.area.getSelectionStart(), document.area.getSelectionEnd());
        } else {
            presenter.deleteOccurrence(frequencies.selected());
        }
    }

    private void open() {
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION || !presenter.mayDiscard()) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        runTask("Открытие файла", false, (stop, percent) -> TextFile.read(path), file -> {
            presenter.open(path, file);
            document.area.setCaretPosition(0);
            tabs.setSelectedIndex(0);
        });
    }

    private void save() {
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path path = chooser.getSelectedFile().toPath();
        if (Files.exists(path) && !confirm("Заменить файл «" + path.getFileName() + "»?")) {
            return;
        }
        TextFile file = presenter.fileToSave();
        runTask("Сохранение файла", false, (stop, percent) -> {
            file.write(path);
            return path;
        }, presenter::saved);
    }

    private void analyze() {
        long revision = presenter.revision();
        String text = presenter.text();
        String needle = query.getText();
        runTask("Анализ документа", true,
                (stop, percent) -> WordAnalyzer.analyze(text, needle, stop, percent),
                result -> {
                    if (presenter.analyzed(revision, result)) {
                        tabs.setSelectedIndex(1);
                    }
                });
    }

    @FunctionalInterface
    private interface Job<T> {
        T run(BooleanSupplier cancelled, IntConsumer progress) throws Exception;
    }

    private <T> void runTask(String name, boolean cancellable, Job<T> job, Consumer<T> success) {
        if (worker != null) {
            return;
        }
        var task = new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return job.run(this::isCancelled, this::setProgress);
            }
            @Override protected void done() {
                if (worker != this) {
                    return;
                }
                busy(false, false);
                worker = null;
                try {
                    success.accept(get());
                } catch (CancellationException e) {
                    showStatus("Анализ отменён");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("Операция прервана.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String reason = cause instanceof MalformedInputException
                            ? "Требуется текстовый файл в кодировке UTF-8." : cause.getLocalizedMessage();
                    showError(name + ". " + reason);
                }
            }
        };
        task.addPropertyChangeListener(e -> {
            if (worker == task && "progress".equals(e.getPropertyName())) {
                progress.setValue((Integer) e.getNewValue());
            }
        });
        worker = task;
        busy(true, cancellable);
        showStatus(name + "…");
        task.execute();
    }

    private void busy(boolean active, boolean cancellable) {
        fileBusy = active && !cancellable;
        fileMenu.setEnabled(!active);
        editMenu.setEnabled(!fileBusy);
        document.area.setEditable(!fileBusy);
        analyze.setEnabled(!active);
        progress.setValue(0);
        progress.setIndeterminate(fileBusy);
        progress.setVisible(active);
        cancel.setVisible(active && cancellable);
    }

    private void exit() {
        if (!fileBusy && presenter.mayDiscard()) {
            cancelAnalysis();
            dispose();
        }
    }

    private void cancelAnalysis() {
        if (worker != null && worker.cancel(true)) {
            worker = null;
            busy(false, false);
            showStatus("Анализ отменён");
        }
    }

    @Override public void replaceText(int start, int end, String text) {
        document.replace(start, end, text);
    }

    @Override public void showDocument(String title, int words) {
        setTitle(title + " — Текстовый редактор");
        wordCount.setText("Слов: " + words);
    }

    @Override public void showFrequencies(List<WordFrequency> words, String message) {
        frequencies.showRows(words, message);
    }

    @Override public void showStatus(String message) {
        status.setText(message);
    }

    @Override public void showError(String message) {
        showStatus(message);
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        JOptionPane.showMessageDialog(active == null ? this : active, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    @Override public boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(this, question, "Подтверждение",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
