package server.console.panels;

import server.console.ConsoleTheme;
import server.console.model.ConsolePlayerSummary;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/** Reusable A-Z/# plus direct-search browser for live character selectors. */
final class CharacterSelectorPanel extends JPanel {
    private final JTextField search = new JTextField(22);
    private final DefaultListModel<ConsolePlayerSummary> visibleModel = new DefaultListModel<>();
    private final JList<ConsolePlayerSummary> list = new JList<>(visibleModel);
    private final Map<String, JToggleButton> letterButtons = new LinkedHashMap<>();
    private final Consumer<ConsolePlayerSummary> selectionListener;
    private List<ConsolePlayerSummary> characters = List.of();
    private String selectedLetter = "";

    CharacterSelectorPanel(Consumer<ConsolePlayerSummary> selectionListener) {
        super(new BorderLayout(7, 7));
        this.selectionListener = selectionListener == null ? ignored -> {} : selectionListener;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

        JPanel searchRow = new JPanel(new BorderLayout(8, 0));
        searchRow.setOpaque(false);
        JLabel label = new JLabel("Character search");
        label.setForeground(ConsoleTheme.MUTED_TEXT);
        searchRow.add(label, BorderLayout.WEST);
        ConsoleTheme.styleInput(search);
        search.setToolTipText("Search the already-loaded online character list");
        searchRow.add(search, BorderLayout.CENTER);
        add(searchRow, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(7, 7));
        center.setOpaque(false);
        center.add(createLetterBar(), BorderLayout.NORTH);
        configureList();
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createLineBorder(ConsoleTheme.BORDER));
        scroll.setPreferredSize(new java.awt.Dimension(320, 90));
        center.add(scroll, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        search.getDocument().addDocumentListener(PanelModels.document(this::filter));
        list.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && list.getSelectedValue() != null) {
                selectionListener.accept(list.getSelectedValue());
            }
        });
    }

    private JPanel createLetterBar() {
        JPanel letters = new JPanel(new GridLayout(2, 14, 3, 3));
        letters.setOpaque(false);
        for (char letter = 'A'; letter <= 'Z'; letter++) {
            addLetterButton(letters, String.valueOf(letter));
        }
        addLetterButton(letters, "#");
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        letters.add(filler);
        return letters;
    }

    private void addLetterButton(JPanel parent, String label) {
        JToggleButton button = new JToggleButton(label);
        ConsoleTheme.styleToggleButton(button);
        button.addActionListener(event -> {
            if (label.equals(selectedLetter)) {
                selectedLetter = "";
                button.setSelected(false);
            } else {
                selectedLetter = label;
                letterButtons.forEach((key, value) -> value.setSelected(key.equals(label)));
            }
            filter();
        });
        letterButtons.put(label, button);
        parent.add(button);
    }

    private void configureList() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setBackground(ConsoleTheme.INPUT);
        list.setForeground(ConsoleTheme.TEXT);
        list.setSelectionBackground(ConsoleTheme.SELECTED_BLUE);
        list.setSelectionForeground(ConsoleTheme.TEXT);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(
                    JList<?> source,
                    Object value,
                    int index,
                    boolean selected,
                    boolean focused
            ) {
                super.getListCellRendererComponent(source, value, index, selected, focused);
                if (value instanceof ConsolePlayerSummary character) {
                    setText(character.name() + "  ·  Lv " + character.level()
                            + "  ·  Ch " + character.channel());
                }
                setBorder(BorderFactory.createEmptyBorder(4, 7, 4, 7));
                return this;
            }
        });
    }

    void setCharacters(List<ConsolePlayerSummary> players) {
        int previousId = selectedCharacter() == null ? -1 : selectedCharacter().characterId();
        characters = players.stream()
                .sorted(Comparator.comparing(ConsolePlayerSummary::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        filter();
        selectCharacter(previousId);
    }

    ConsolePlayerSummary selectedCharacter() {
        return list.getSelectedValue();
    }

    void selectCharacter(int characterId) {
        for (int index = 0; index < visibleModel.size(); index++) {
            if (visibleModel.get(index).characterId() == characterId) {
                list.setSelectedIndex(index);
                list.ensureIndexIsVisible(index);
                return;
            }
        }
    }

    private void filter() {
        int previousId = selectedCharacter() == null ? -1 : selectedCharacter().characterId();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        List<ConsolePlayerSummary> matches = new ArrayList<>();
        for (ConsolePlayerSummary character : characters) {
            String name = character.name();
            if (!query.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(query)) continue;
            if (!selectedLetter.isEmpty() && !matchesLetter(name, selectedLetter)) continue;
            matches.add(character);
        }
        visibleModel.clear();
        matches.forEach(visibleModel::addElement);
        selectCharacter(previousId);
        if (list.getSelectedIndex() < 0 && !visibleModel.isEmpty()) {
            list.setSelectedIndex(0);
        }
    }

    private static boolean matchesLetter(String name, String group) {
        if (name == null || name.isEmpty()) return "#".equals(group);
        char first = java.lang.Character.toUpperCase(name.charAt(0));
        if ("#".equals(group)) return first < 'A' || first > 'Z';
        return first == group.charAt(0);
    }
}
