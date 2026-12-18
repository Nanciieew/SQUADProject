package restaurant.ui;

import restaurant.common.NeighborhoodReport;
import restaurant.common.RestaurantSummary;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Swing interface for the six restaurant search and analysis features. */
public class AppGUI extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final Color INK = new Color(30, 43, 58);
    private static final Color MUTED = new Color(99, 114, 130);
    private static final Color ACCENT = new Color(36, 105, 135);
    private static final Color DISABLED_BUTTON = new Color(190, 198, 205);
    private static final Color PAGE = new Color(246, 248, 250);
    private static final String NO_RESTAURANTS = "No restaurants found";
    private static final String INVALID_SELECTION = "Invalid selection";

    private final RestaurantProcessor processor;

    public AppGUI(RestaurantProcessor processor) {
        super("NYC Restaurant Finder");
        if (processor == null) {
            throw new IllegalArgumentException("Restaurant processor must not be null.");
        }
        this.processor = processor;
        buildWindow();
    }

    private void buildWindow() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(850, 620));
        setSize(1100, 740);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(PAGE);
        root.setBorder(BorderFactory.createEmptyBorder(22, 28, 24, 28));
        root.add(buildHeader(), BorderLayout.NORTH);
        root.add(buildPages(), BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("NYC Restaurant Finder");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 27));
        title.setForeground(INK);
        JLabel subtitle = new JLabel("Explore restaurant ratings, cuisines, prices, and inspections");
        subtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        subtitle.setForeground(MUTED);
        subtitle.setBorder(BorderFactory.createEmptyBorder(5, 1, 0, 0));

        header.add(title);
        header.add(subtitle);
        return header;
    }

    private JTabbedPane buildPages() {
        JTabbedPane pages = new JTabbedPane();
        pages.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        pages.addTab("Cuisine Search", buildCuisinePage());
        pages.addTab("Neighborhood Insights", buildNeighborhoodPage());
        pages.addTab("Filters & Rankings", buildFiltersPage());
        return pages;
    }

    private JTabbedPane buildCuisinePage() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Neighborhood + Cuisine", buildNeighborhoodCuisineSearch());
        tabs.addTab("Cuisine Across Neighborhoods", buildCuisineSearch());
        return tabs;
    }

    private JTabbedPane buildNeighborhoodPage() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Best by Cuisine", buildBestByCuisine());
        tabs.addTab("Neighborhood Report", buildNeighborhoodReport());
        return tabs;
    }

    private JTabbedPane buildFiltersPage() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Price Level", buildPriceLevelSearch());
        tabs.addTab("Top Restaurants", buildTopRestaurantsSearch());
        return tabs;
    }

    private JPanel buildNeighborhoodCuisineSearch() {
        JTextField neighborhood = new JTextField(24);
        JTextField cuisine = new JTextField(24);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Cuisine type", cuisine, 1);
        addButton(form, "Search restaurants", 2, () -> {
            try {
                List<RestaurantSummary> restaurants = processor.getRestaurantsByNeighborhoodAndCuisine(
                        neighborhood.getText().trim(), cuisine.getText().trim());
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showResult(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Search by Neighborhood and Cuisine",
                "Find restaurants serving a cuisine in one neighborhood.", form, output);
    }

    private JPanel buildCuisineSearch() {
        JTextField cuisine = new JTextField(24);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Cuisine type", cuisine, 0);
        addButton(form, "Search all neighborhoods", 1, () -> {
            try {
                Map<String, List<RestaurantSummary>> grouped =
                        processor.getRestaurantsByCuisine(cuisine.getText().trim());
                if (grouped.isEmpty()) {
                    showResult(output, NO_RESTAURANTS);
                    return;
                }

                StringBuilder result = new StringBuilder();
                for (Map.Entry<String, List<RestaurantSummary>> entry : grouped.entrySet()) {
                    result.append(entry.getKey()).append('\n');
                    for (RestaurantSummary restaurant : entry.getValue()) {
                        result.append("  ").append(restaurant).append('\n');
                    }
                    result.append('\n');
                }
                showResult(output, result.toString().trim());
            } catch (IllegalArgumentException e) {
                showResult(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Restaurants by Cuisine",
                "Find this cuisine across neighborhoods; results are grouped by neighborhood.", form, output);
    }

    private JPanel buildBestByCuisine() {
        JTextField neighborhood = new JTextField(24);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addButton(form, "Find best restaurants", 1, () -> {
            try {
                List<RestaurantSummary> restaurants =
                        processor.getBestRestaurantsByCuisine(neighborhood.getText().trim());
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showResult(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Best Restaurants by Cuisine in Neighborhood",
                "Show the highest-rated restaurant for each cuisine, including ties.", form, output);
    }

    private JPanel buildNeighborhoodReport() {
        JTextField neighborhood = new JTextField(24);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addButton(form, "Create report", 1, () -> {
            try {
                Optional<NeighborhoodReport> report =
                        processor.getNeighborhoodReport(neighborhood.getText().trim());
                if (report.isPresent()) {
                    showResult(output, report.get().toString());
                } else {
                    showResult(output, NO_RESTAURANTS);
                }
            } catch (IllegalArgumentException e) {
                showResult(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Neighborhood Report",
                "View restaurant counts, averages, and the most common cuisine.", form, output);
    }

    private JPanel buildPriceLevelSearch() {
        JTextField neighborhood = new JTextField(24);
        JTextField priceLevel = new JTextField(8);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Maximum price level (1–4)", priceLevel, 1);
        addButton(form, "Filter restaurants", 2, () -> {
            try {
                int maximumLevel = Integer.parseInt(priceLevel.getText().trim());
                List<RestaurantSummary> restaurants = processor.getRestaurantsByPriceLevel(
                        neighborhood.getText().trim(), maximumLevel);
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showInvalidSelection(output, "Enter a neighborhood and a whole-number price level from 1 to 4.");
            }
        });
        return createFeatureView("Restaurants by Price Level",
                "Show restaurants at or below the selected price level, highest level first.", form, output);
    }

    private JPanel buildTopRestaurantsSearch() {
        JTextField neighborhood = new JTextField(24);
        JTextField minimumRating = new JTextField(8);
        JTextField minimumGrade = new JTextField(8);
        JTextField maximumCount = new JTextField(8);
        JTextArea output = createOutputArea();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Minimum rating (0–5.0)", minimumRating, 1);
        addField(form, "Minimum inspection grade (A, B, or C)", minimumGrade, 2);
        addField(form, "Number of restaurants (N)", maximumCount, 3);
        addButton(form, "Find top restaurants", 4, () -> {
            try {
                double rating = Double.parseDouble(minimumRating.getText().trim());
                int count = Integer.parseInt(maximumCount.getText().trim());
                List<RestaurantSummary> restaurants = processor.getTopRestaurantsByGradeAndRating(
                        neighborhood.getText().trim(), rating, minimumGrade.getText().trim(), count);
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showInvalidSelection(output,
                        "Enter a neighborhood, a rating from 0 to 5.0, grade A, B, or C, and a positive whole-number N.");
            }
        });
        return createFeatureView("Top N by Inspection Grade and Rating",
                "Filter by minimum review rating and inspection grade, then limit the number shown.", form, output);
    }

    private JPanel createFeatureView(String title, String description, JPanel form, JTextArea output) {
        JPanel page = new JPanel(new BorderLayout(14, 14));
        page.setBackground(PAGE);
        page.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
        titleLabel.setForeground(INK);
        JLabel descriptionLabel = new JLabel(description);
        descriptionLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        descriptionLabel.setForeground(MUTED);
        descriptionLabel.setBorder(BorderFactory.createEmptyBorder(4, 1, 0, 0));
        heading.add(titleLabel);
        heading.add(descriptionLabel);
        page.add(heading, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.setOpaque(false);
        content.add(form, BorderLayout.NORTH);

        JPanel results = new JPanel(new BorderLayout(0, 7));
        results.setOpaque(false);
        JLabel resultLabel = new JLabel("RESULTS");
        resultLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        resultLabel.setForeground(MUTED);
        results.add(resultLabel, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(output);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(222, 228, 233)));
        results.add(scrollPane, BorderLayout.CENTER);
        content.add(results, BorderLayout.CENTER);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private JPanel createForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(222, 228, 233)),
                BorderFactory.createEmptyBorder(13, 15, 13, 15)));
        return form;
    }

    private void addField(JPanel form, String label, JTextField field, int row) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.insets = new Insets(5, 5, 5, 12);
        constraints.anchor = GridBagConstraints.WEST;

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setForeground(INK);
        fieldLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        fieldLabel.setPreferredSize(new Dimension(235, 30));
        constraints.gridx = 0;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        form.add(fieldLabel, constraints);

        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setPreferredSize(new Dimension(310, 34));
        field.setToolTipText("Enter a value; matching is case-insensitive.");
        constraints.gridx = 1;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(5, 0, 5, 5);
        form.add(field, constraints);
    }

    private void addButton(JPanel form, String text, int row, Runnable action) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 1;
        constraints.gridy = row;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(7, 0, 4, 5);

        JButton button = new JButton(text);
        button.setUI(new BasicButtonUI());
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(ACCENT);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder(9, 14, 9, 14));
        button.addActionListener(event -> action.run());
        form.add(button, constraints);

        List<JTextField> fields = new ArrayList<>();
        for (Component component : form.getComponents()) {
            if (component instanceof JTextField) {
                JTextField field = (JTextField) component;
                fields.add(field);
                field.addActionListener(event -> button.doClick());
            }
        }

        DocumentListener inputListener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateButtonState(button, fields);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateButtonState(button, fields);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateButtonState(button, fields);
            }
        };
        for (JTextField field : fields) {
            field.getDocument().addDocumentListener(inputListener);
        }
        updateButtonState(button, fields);
    }

    private void updateButtonState(JButton button, List<JTextField> fields) {
        boolean ready = !fields.isEmpty();
        for (JTextField field : fields) {
            if (field.getText().trim().isEmpty()) {
                ready = false;
                break;
            }
        }
        button.setEnabled(ready);
        button.setBackground(ready ? ACCENT : DISABLED_BUTTON);
        button.setForeground(ready ? Color.WHITE : MUTED);
    }

    private JTextArea createOutputArea() {
        JTextArea output = new JTextArea("Your results will appear here.");
        output.setEditable(false);
        output.setLineWrap(true);
        output.setWrapStyleWord(true);
        output.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        output.setForeground(INK);
        output.setBackground(Color.WHITE);
        output.setBorder(BorderFactory.createEmptyBorder(12, 13, 12, 13));
        output.setCaretPosition(0);
        return output;
    }

    private void showRestaurants(JTextArea output, List<RestaurantSummary> restaurants) {
        if (restaurants.isEmpty()) {
            showResult(output, NO_RESTAURANTS);
            return;
        }

        StringBuilder result = new StringBuilder();
        for (RestaurantSummary restaurant : restaurants) {
            result.append(restaurant).append('\n');
        }
        showResult(output, result.toString().trim());
    }

    private void showInvalidSelection(JTextArea output, String guidance) {
        showResult(output, INVALID_SELECTION + "\n" + guidance);
    }

    private void showResult(JTextArea output, String text) {
        output.setText(text);
        output.setCaretPosition(0);
    }

    private static Path findDataDirectory() {
        Set<Path> searchStarts = new LinkedHashSet<>();
        searchStarts.add(Paths.get(System.getProperty("user.dir")).toAbsolutePath().normalize());

        try {
            URI codeLocation = AppGUI.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path codePath = Paths.get(codeLocation).toAbsolutePath().normalize();
            if (Files.isRegularFile(codePath)) {
                codePath = codePath.getParent();
            }
            searchStarts.add(codePath);
        } catch (Exception ignored) {
            // Continue searching from the working directory if the code location is unavailable.
        }

        for (Path start : searchStarts) {
            for (Path directory = start; directory != null; directory = directory.getParent()) {
                if (hasRestaurantDataFiles(directory)) {
                    return directory;
                }
            }
        }
        throw new IllegalStateException(
                "Could not find ratings.csv, inspections.csv, and nyc-zip-codes.csv.");
    }

    private static boolean hasRestaurantDataFiles(Path directory) {
        return Files.isRegularFile(directory.resolve("ratings.csv"))
                && Files.isRegularFile(directory.resolve("inspections.csv"))
                && Files.isRegularFile(directory.resolve("nyc-zip-codes.csv"));
    }

    public static void main(String[] args) {
        try {
            Path dataDirectory = findDataDirectory();
            RestaurantProcessor processor = new RestaurantProcessor(
                    new RatingReader(dataDirectory.resolve("ratings.csv").toString()),
                    new InspectionReader(dataDirectory.resolve("inspections.csv").toString()),
                    new ZipCodeReader(dataDirectory.resolve("nyc-zip-codes.csv").toString()));
            SwingUtilities.invokeLater(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ignored) {
                    // Use Swing's default look and feel if the system style is unavailable.
                }
                new AppGUI(processor).setVisible(true);
            });
        } catch (RuntimeException e) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "Could not load restaurant data. Keep all three CSV files together in the project root.\n"
                            + e.getMessage(),
                    "Unable to start",
                    JOptionPane.ERROR_MESSAGE));
        }
    }
}
