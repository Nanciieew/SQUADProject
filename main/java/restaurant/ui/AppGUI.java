package restaurant.ui;

import restaurant.common.NeighborhoodReport;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.RenderingHints;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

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
    private static final String[] RESTAURANT_COLUMNS = {
            "Restaurant", "Street", "ZIP", "Cuisine", "Review rating", "Price level", "Inspection grade", "Score"
    };
    private static final String[] GROUPED_RESTAURANT_COLUMNS = {
            "Neighborhood", "Restaurant", "Street", "ZIP", "Cuisine", "Review rating",
            "Price level", "Inspection grade", "Score"
    };

    private final RestaurantProcessor processor;
    private final List<String> neighborhoodSuggestions;
    private final List<String> cuisineSuggestions;

    public AppGUI(RestaurantProcessor processor) {
        this(processor, readNeighborhoodSuggestions(), readCuisineSuggestions());
    }

    private AppGUI(RestaurantProcessor processor, List<String> neighborhoods, List<String> cuisines) {
        super("NYC Restaurant Finder");
        if (processor == null) {
            throw new IllegalArgumentException("Restaurant processor must not be null.");
        }
        this.processor = processor;
        this.neighborhoodSuggestions = neighborhoods;
        this.cuisineSuggestions = cuisines;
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
        header.add(Box.createVerticalStrut(12));
        header.add(createFloralBand());
        return header;
    }

    private JPanel createFloralBand() {
        JPanel band = new JPanel() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(java.awt.Graphics graphics) {
                super.paintComponent(graphics);
                java.awt.Graphics2D g = (java.awt.Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(155, 26, 49));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setStroke(new BasicStroke(1.2f));

                for (int x = -28; x < getWidth() + 78; x += 78) {
                    g.setColor(new Color(105, 151, 76));
                    Path2D.Double vine = new Path2D.Double();
                    vine.moveTo(x, 22);
                    vine.curveTo(x + 22, 8, x + 45, 31, x + 78, 16);
                    g.draw(vine);

                    drawLeaf(g, x + 12, 14, -0.65);
                    drawLeaf(g, x + 24, 26, 0.7);
                    drawLeaf(g, x + 57, 12, -0.7);
                    drawLeaf(g, x + 67, 26, 0.7);
                    drawFlower(g, x + 42, 19, 8);
                    drawFlower(g, x + 2, 31, 4);
                }
                g.dispose();
            }
        };
        band.setOpaque(true);
        band.setPreferredSize(new Dimension(700, 38));
        band.setMinimumSize(new Dimension(80, 38));
        band.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        band.setBorder(BorderFactory.createLineBorder(new Color(207, 113, 127)));
        return band;
    }

    private void drawLeaf(java.awt.Graphics2D g, int x, int y, double angle) {
        AffineTransform original = g.getTransform();
        g.rotate(angle, x, y);
        g.setColor(new Color(47, 112, 59));
        g.fillOval(x - 3, y - 7, 6, 13);
        g.setColor(new Color(154, 187, 102));
        g.drawLine(x, y - 5, x, y + 4);
        g.setTransform(original);
    }

    private void drawFlower(java.awt.Graphics2D g, int x, int y, int radius) {
        Color[] petals = {
                new Color(245, 105, 147), new Color(222, 67, 111), new Color(255, 154, 177)
        };
        for (int petal = 0; petal < 8; petal++) {
            double angle = petal * Math.PI / 4.0;
            int petalX = x + (int) Math.round(Math.cos(angle) * radius / 2.0);
            int petalY = y + (int) Math.round(Math.sin(angle) * radius / 2.0);
            g.setColor(petals[petal % petals.length]);
            g.fillOval(petalX - radius / 2, petalY - radius / 2, radius, radius);
            g.setColor(new Color(255, 196, 206));
            g.drawOval(petalX - radius / 2, petalY - radius / 2, radius, radius);
        }
        g.setColor(new Color(255, 220, 150));
        g.fillOval(x - 2, y - 2, 4, 4);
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
        JTextField neighborhood = createInputField("e.g., Central Harlem", neighborhoodSuggestions);
        JTextField cuisine = createInputField("e.g., Pizza", cuisineSuggestions);
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Cuisine type", cuisine, 1);
        addButton(form, "Search restaurants", 2, () -> {
            try {
                List<RestaurantSummary> restaurants = processor.getRestaurantsByNeighborhoodAndCuisine(
                        neighborhood.getText().trim(), cuisine.getText().trim());
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showMessage(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Search by Neighborhood and Cuisine",
                "Find restaurants serving a cuisine in one neighborhood.", form, output);
    }

    private JPanel buildCuisineSearch() {
        JTextField cuisine = createInputField("e.g., Pizza", cuisineSuggestions);
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Cuisine type", cuisine, 0);
        addButton(form, "Search all neighborhoods", 1, () -> {
            try {
                Map<String, List<RestaurantSummary>> grouped =
                        processor.getRestaurantsByCuisine(cuisine.getText().trim());
                showGroupedRestaurants(output, grouped);
            } catch (IllegalArgumentException e) {
                showMessage(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Restaurants by Cuisine",
                "Find this cuisine across neighborhoods; results are grouped by neighborhood.", form, output);
    }

    private JPanel buildBestByCuisine() {
        JTextField neighborhood = createInputField("e.g., Central Harlem", neighborhoodSuggestions);
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addButton(form, "Find best restaurants", 1, () -> {
            try {
                List<RestaurantSummary> restaurants =
                        processor.getBestRestaurantsByCuisine(neighborhood.getText().trim());
                showRestaurants(output, restaurants);
            } catch (IllegalArgumentException e) {
                showMessage(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Best Restaurants by Cuisine in Neighborhood",
                "Show the highest-rated restaurant for each cuisine, including ties.", form, output);
    }

    private JPanel buildNeighborhoodReport() {
        JTextField neighborhood = createInputField("e.g., Central Harlem", neighborhoodSuggestions);
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addButton(form, "Create report", 1, () -> {
            try {
                Optional<NeighborhoodReport> report =
                        processor.getNeighborhoodReport(neighborhood.getText().trim());
                if (report.isPresent()) {
                    showReport(output, report.get());
                } else {
                    showMessage(output, NO_RESTAURANTS);
                }
            } catch (IllegalArgumentException e) {
                showMessage(output, NO_RESTAURANTS);
            }
        });
        return createFeatureView("Neighborhood Report",
                "View restaurant counts, averages, and the most common cuisine.", form, output);
    }

    private JPanel buildPriceLevelSearch() {
        JTextField neighborhood = createInputField("e.g., Central Harlem", neighborhoodSuggestions);
        JTextField priceLevel = createInputField("e.g., 3", Arrays.asList("1", "2", "3", "4"));
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Maximum price level (1-4)", priceLevel, 1);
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
        JTextField neighborhood = createInputField("e.g., Central Harlem", neighborhoodSuggestions);
        JTextField minimumRating = createInputField("e.g., 4.0",
                Arrays.asList("0", "1", "2", "3", "4", "4.5", "5"));
        JTextField minimumGrade = createInputField("e.g., B", Arrays.asList("A", "B", "C"));
        JTextField maximumCount = createInputField("e.g., 10",
                Arrays.asList("1", "2", "3", "5", "10", "20"));
        JTable output = createOutputTable();
        JPanel form = createForm();
        addField(form, "Neighborhood", neighborhood, 0);
        addField(form, "Minimum rating (0-5.0)", minimumRating, 1);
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

    private JPanel createFeatureView(String title, String description, JPanel form, JTable output) {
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

        JScrollPane scrollPane = new JScrollPane(output,
                JScrollPane.VERTICAL_SCROLLBAR_ALWAYS, JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(222, 228, 233)));
        JScrollBar verticalScrollBar = scrollPane.getVerticalScrollBar();
        verticalScrollBar.setUI(new BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = new Color(133, 145, 156);
                trackColor = new Color(232, 236, 240);
            }
        });
        verticalScrollBar.setPreferredSize(new Dimension(16, 0));
        verticalScrollBar.setUnitIncrement(output.getRowHeight());
        verticalScrollBar.setOpaque(true);
        verticalScrollBar.setBackground(new Color(232, 236, 240));
        scrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                resizeColumnsToViewport(output);
            }
        });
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
            if (Boolean.TRUE.equals(field.getClientProperty("hintVisible"))
                    || field.getText().trim().isEmpty()) {
                ready = false;
                break;
            }
        }
        button.setEnabled(ready);
        button.setBackground(ready ? ACCENT : DISABLED_BUTTON);
        button.setForeground(ready ? Color.WHITE : MUTED);
    }

    private JTextField createInputField(String example, List<String> suggestions) {
        JTextField field = new JTextField(24);
        field.putClientProperty("hintText", example);
        field.putClientProperty("hintVisible", Boolean.TRUE);
        field.setForeground(new Color(145, 151, 158));
        field.setText(example);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                if (Boolean.TRUE.equals(field.getClientProperty("hintVisible"))) {
                    field.putClientProperty("hintVisible", Boolean.FALSE);
                    field.setText("");
                    field.setForeground(INK);
                }
            }

            @Override
            public void focusLost(FocusEvent event) {
                if (field.getText().trim().isEmpty()) {
                    field.putClientProperty("hintVisible", Boolean.TRUE);
                    field.setText(example);
                    field.setForeground(new Color(145, 151, 158));
                }
            }
        });
        installSuggestions(field, suggestions);
        return field;
    }

    private JTable createOutputTable() {
        JTable table = new JTable() {
            private static final long serialVersionUID = 1L;

            @Override
            public String getToolTipText(MouseEvent event) {
                Point point = event.getPoint();
                int row = rowAtPoint(point);
                int column = columnAtPoint(point);
                if (row < 0 || column < 0) {
                    return null;
                }
                Object value = getValueAt(convertRowIndexToModel(row), convertColumnIndexToModel(column));
                return value == null ? null : "<html><div style='width:420px'>"
                        + escapeHtml(value.toString()) + "</div></html>";
            }

            @Override
            public JToolTip createToolTip() {
                JToolTip tooltip = super.createToolTip();
                tooltip.setBackground(new Color(238, 238, 238));
                tooltip.setForeground(INK);
                tooltip.setOpaque(true);
                tooltip.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(190, 196, 202)),
                        BorderFactory.createEmptyBorder(5, 8, 5, 8)));
                return tooltip;
            }
        };
        table.setToolTipText("");
        ToolTipManager.sharedInstance().setInitialDelay(1000);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        table.setForeground(INK);
        table.setBackground(Color.WHITE);
        table.setGridColor(new Color(230, 234, 238));
        table.setRowHeight(27);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setBackground(new Color(249, 231, 235));
        table.getTableHeader().setForeground(new Color(119, 37, 56));
        table.getTableHeader().setOpaque(true);
        setTableData(table, new String[]{"Results"}, Collections.singletonList(
                new Object[]{"Enter search values to see results."}));
        return table;
    }

    private void showRestaurants(JTable output, List<RestaurantSummary> restaurants) {
        if (restaurants.isEmpty()) {
            showMessage(output, NO_RESTAURANTS);
            return;
        }

        List<Object[]> rows = new ArrayList<>();
        for (RestaurantSummary restaurant : restaurants) {
            rows.add(restaurantRow(restaurant));
        }
        setTableData(output, RESTAURANT_COLUMNS, rows);
    }

    private void showGroupedRestaurants(JTable output,
            Map<String, List<RestaurantSummary>> restaurantsByNeighborhood) {
        if (restaurantsByNeighborhood.isEmpty()) {
            showMessage(output, NO_RESTAURANTS);
            return;
        }

        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<String, List<RestaurantSummary>> entry : restaurantsByNeighborhood.entrySet()) {
            for (RestaurantSummary restaurant : entry.getValue()) {
                Object[] restaurantRow = restaurantRow(restaurant);
                Object[] groupedRow = new Object[restaurantRow.length + 1];
                groupedRow[0] = entry.getKey();
                System.arraycopy(restaurantRow, 0, groupedRow, 1, restaurantRow.length);
                rows.add(groupedRow);
            }
        }
        setTableData(output, GROUPED_RESTAURANT_COLUMNS, rows);
    }

    private Object[] restaurantRow(RestaurantSummary restaurant) {
        return new Object[]{restaurant.restaurant, restaurant.street, restaurant.zip, restaurant.cuisine,
                restaurant.rating, restaurant.priceLevel, restaurant.inspectionGrade, restaurant.inspectionScore};
    }

    private void showReport(JTable output, NeighborhoodReport report) {
        List<Object[]> rows = Arrays.asList(
                new Object[]{"Number of restaurants", report.restaurantCount},
                new Object[]{"Average review rating", String.format("%.2f", report.averageRating)},
                new Object[]{"Average inspection score", String.format("%.2f", report.averageInspectionScore)},
                new Object[]{"Average price level", String.format("%.2f", report.averagePriceLevel)},
                new Object[]{"Most common cuisine", String.join(", ", report.mostCommonCuisines)});
        setTableData(output, new String[]{"Statistic", "Value"}, rows);
    }

    private void showInvalidSelection(JTable output, String guidance) {
        showMessage(output, INVALID_SELECTION + ": " + guidance);
    }

    private void showMessage(JTable output, String message) {
        setTableData(output, new String[]{"Message"}, Collections.singletonList(new Object[]{message}));
    }

    private void setTableData(JTable table, String[] columns, List<Object[]> rows) {
        DefaultTableModel model = new DefaultTableModel(rows.toArray(new Object[0][]), columns) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table.setModel(model);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.getTableHeader().setReorderingAllowed(false);
        for (int column = 0; column < columns.length; column++) {
            int width = columnWidth(columns[column]);
            table.getColumnModel().getColumn(column).setPreferredWidth(width);
            table.getColumnModel().getColumn(column).setWidth(width);
        }
        SwingUtilities.invokeLater(() -> {
            resizeColumnsToViewport(table);
            scrollToTop(table);
        });
    }

    // Scrolls back to the first row, so a new result is not hidden when the previous one was scrolled down.
    private void scrollToTop(JTable table) {
        Container parent = table.getParent();
        if (parent instanceof JViewport) {
            ((JViewport) parent).setViewPosition(new Point(0, 0));
        }
    }

    private void resizeColumnsToViewport(JTable table) {
        Container parent = table.getParent();
        if (!(parent instanceof JViewport)) {
            return;
        }
        int availableWidth = ((JViewport) parent).getExtentSize().width;
        if (availableWidth <= 0 || table.getColumnCount() == 0) {
            return;
        }

        int preferredWidth = 0;
        for (int column = 0; column < table.getColumnCount(); column++) {
            preferredWidth += table.getColumnModel().getColumn(column).getPreferredWidth();
        }
        int extraWidth = Math.max(0, availableWidth - preferredWidth);
        int baseExtra = extraWidth / table.getColumnCount();
        int remainingExtra = extraWidth % table.getColumnCount();
        int totalWidth = 0;
        for (int column = 0; column < table.getColumnCount(); column++) {
            int width = table.getColumnModel().getColumn(column).getPreferredWidth();
            if (extraWidth > 0) {
                width += baseExtra + (column < remainingExtra ? 1 : 0);
            }
            table.getColumnModel().getColumn(column).setWidth(width);
            totalWidth += width;
        }
        // The height comes from the current rows only. The table's preferred size cannot be used here:
        // it still holds the height that was set for an earlier, longer result.
        int tableHeight = table.getRowCount() * table.getRowHeight();
        table.setPreferredSize(new Dimension(totalWidth, tableHeight));
        table.revalidate();
    }

    private int columnWidth(String column) {
        switch (column) {
            case "Restaurant": return 190;
            case "Street": return 190;
            case "Neighborhood": return 150;
            case "Cuisine": return 150;
            case "Message": return 700;
            case "Statistic": return 210;
            case "Value": return 240;
            case "ZIP": return 80;
            default: return 120;
        }
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\n", "<br>");
    }

    private void installSuggestions(JTextField field, List<String> choices) {
        JPopupMenu popup = new JPopupMenu();
        popup.setFocusable(false);
        popup.setRequestFocusEnabled(false);
        popup.setLightWeightPopupEnabled(true);
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshSuggestions(field, choices, popup);
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshSuggestions(field, choices, popup);
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshSuggestions(field, choices, popup);
            }
        };
        field.getDocument().addDocumentListener(listener);
    }

    private void refreshSuggestions(JTextField field, List<String> choices, JPopupMenu popup) {
        popup.setVisible(false);
        popup.removeAll();
        String query = field.getText().trim();
        if (Boolean.TRUE.equals(field.getClientProperty("hintVisible"))
                || query.isEmpty() || !field.isShowing()) {
            return;
        }

        List<String> matches = findSuggestions(query, choices);
        if (matches.isEmpty()) {
            JMenuItem noMatch = new JMenuItem("No result matched.");
            noMatch.setEnabled(false);
            popup.add(noMatch);
        } else {
            for (String match : matches) {
                JMenuItem item = new JMenuItem(match);
                item.addActionListener(event -> {
                    field.setText(match);
                    field.setCaretPosition(match.length());
                    popup.setVisible(false);
                    field.requestFocusInWindow();
                });
                popup.add(item);
            }
        }
        popup.show(field, 0, field.getHeight());
    }

    private List<String> findSuggestions(String query, List<String> choices) {
        String normalizedQuery = query.toLowerCase(Locale.ROOT);
        List<String> startsWith = new ArrayList<>();
        List<String> contains = new ArrayList<>();
        for (String choice : choices) {
            String normalizedChoice = choice.toLowerCase(Locale.ROOT);
            if (normalizedChoice.startsWith(normalizedQuery)) {
                startsWith.add(choice);
            } else if (normalizedChoice.contains(normalizedQuery)) {
                contains.add(choice);
            }
        }

        List<String> matches = new ArrayList<>(5);
        for (String choice : startsWith) {
            matches.add(choice);
            if (matches.size() == 5) {
                return matches;
            }
        }
        for (String choice : contains) {
            matches.add(choice);
            if (matches.size() == 5) {
                break;
            }
        }
        return matches;
    }

    private static List<String> readNeighborhoodSuggestions() {
        Path dataDirectory = findDataDirectory();
        List<String> names = new ArrayList<>();
        for (ZipCode zipCode : new ZipCodeReader(
                dataDirectory.resolve("nyc-zip-codes.csv").toString()).readZipCodes()) {
            names.add(zipCode.neighborhood);
        }
        return uniqueSorted(names);
    }

    private static List<String> readCuisineSuggestions() {
        Path dataDirectory = findDataDirectory();
        List<String> names = new ArrayList<>();
        for (Rating rating : new RatingReader(dataDirectory.resolve("ratings.csv").toString()).readRatings()) {
            names.add(rating.cuisine);
        }
        return uniqueSorted(names);
    }

    private static List<String> uniqueSorted(List<String> values) {
        Map<String, String> unique = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                String trimmed = value.trim();
                unique.putIfAbsent(trimmed, trimmed);
            }
        }
        return new ArrayList<>(unique.values());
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
