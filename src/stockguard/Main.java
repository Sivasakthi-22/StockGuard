package stockguard;

import java.awt.*;
import java.math.*;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;
import javax.swing.table.*;


public class Main extends JFrame {

    // ==================================================
    // 1. INSTANCE VARIABLES
    // ==================================================

    private final Inventory inventory;

    private final JLabel summary = new JLabel();

    private final JTextField search = new JTextField(20);


    // Product table model

    private final DefaultTableModel products = model(
            "ID",
            "Name",
            "Category",
            "Supplier",
            "Price (INR)",
            "Stock",
            "Alert level",
            "Status"
    );


    // Supplier table model

    private final DefaultTableModel suppliers = model(
            "ID",
            "Name",
            "Contact"
    );


    // Transaction history table model

    private final DefaultTableModel history = model(
            "Time",
            "Type",
            "Party",
            "Product",
            "Quantity",
            "Amount (INR)"
    );


    // Product table

    private final JTable productTable = new JTable(products);


    // ==================================================
    // 2. CREATE NON-EDITABLE TABLE MODEL
    // ==================================================

    static DefaultTableModel model(String... names) {

        return new DefaultTableModel(names, 0) {

            public boolean isCellEditable(int r, int c) {
                return false;
            }

        };
    }


    // ==================================================
    // 3. MAIN CONSTRUCTOR
    // ==================================================

    Main(Inventory i) {

        super("StockGuard | Inventory & Order Management");

        inventory = i;


        // Window configuration

        setDefaultCloseOperation(EXIT_ON_CLOSE);

        setSize(1050, 650);

        setLocationRelativeTo(null);


        // --------------------------------------------------
        // Dashboard header
        // --------------------------------------------------

        JPanel top = new JPanel(new BorderLayout());

        top.setBackground(new Color(23, 43, 66));

        summary.setForeground(Color.WHITE);

        summary.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        summary.setFont(
                new Font("SansSerif", Font.BOLD, 16)
        );

        top.add(summary);

        add(top, BorderLayout.NORTH);


        // --------------------------------------------------
        // Create tabbed navigation
        // --------------------------------------------------

        JTabbedPane tabs = new JTabbedPane();


        // --------------------------------------------------
        // PRODUCTS TAB
        // --------------------------------------------------

        JPanel p = new JPanel(new BorderLayout());

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );


        // Add product button

        button(actions, "Add", () -> product(false));


        // Edit product button

        button(actions, "Edit", () -> product(true));


        // Delete product button

        button(actions, "Delete", () -> {

            String id = selected();

            if (JOptionPane.showConfirmDialog(
                    this,
                    "Delete " + id + "?"
            ) == JOptionPane.YES_OPTION) {

                inventory.delete(id);
            }

        });


        // Restock product button

        button(actions, "Restock", () -> {

            String id = selected();

            String[] v = form(
                    "Restock",
                    new String[]{"Quantity"},
                    new String[]{"1"}
            );

            if (v != null) {

                inventory.restock(
                        id,
                        Integer.parseInt(v[0])
                );
            }

        });


        // Create customer order button

        button(actions, "New order", this::order);


        // Search field

        actions.add(new JLabel("Search:"));

        actions.add(search);


        // Listen for changes in the search field

        search.getDocument().addDocumentListener(

                new javax.swing.event.DocumentListener() {

                    public void insertUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        refresh();
                    }

                    public void removeUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        refresh();
                    }

                    public void changedUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        refresh();
                    }

                }

        );


        // Add components to the Products tab

        p.add(actions, BorderLayout.NORTH);

        p.add(new JScrollPane(productTable));

        tabs.addTab("Products", p);


        // --------------------------------------------------
        // SUPPLIERS TAB
        // --------------------------------------------------

        JPanel s = new JPanel(new BorderLayout());

        JPanel sa = new JPanel();


        // Add or update supplier button

        button(sa, "Add / update supplier", () -> {

            String[] v = form(
                    "Supplier",
                    new String[]{
                            "ID",
                            "Name",
                            "Contact"
                    },
                    new String[]{
                            "",
                            "",
                            ""
                    }
            );

            if (v != null) {

                inventory.supplier(
                        v[0],
                        v[1],
                        v[2]
                );
            }

        });


        // Add components to the Suppliers tab

        s.add(sa, BorderLayout.NORTH);

        s.add(new JScrollPane(new JTable(suppliers)));

        tabs.addTab("Suppliers", s);


        // --------------------------------------------------
        // TRANSACTIONS AND REPORTS TAB
        // --------------------------------------------------

        JPanel h = new JPanel(new BorderLayout());

        JPanel ha = new JPanel();


        // Export CSV reports button

        button(ha, "Export CSV reports", () -> {

            JFileChooser chooser = new JFileChooser();

            chooser.setFileSelectionMode(
                    JFileChooser.DIRECTORIES_ONLY
            );

            if (chooser.showSaveDialog(this)
                    == JFileChooser.APPROVE_OPTION) {

                inventory.export(
                        chooser.getSelectedFile().toPath()
                );

                JOptionPane.showMessageDialog(
                        this,
                        "Reports exported"
                );
            }

        });


        // Add components to the Transactions tab

        h.add(ha, BorderLayout.NORTH);

        h.add(new JScrollPane(new JTable(history)));

        tabs.addTab("Transactions & reports", h);


        // Add all tabs to the main window

        add(tabs);


        // Display the latest inventory data

        refresh();
    }


    // ==================================================
    // 4. ACTION INTERFACE
    // ==================================================

    interface Action {

        void run() throws Exception;

    }


    // ==================================================
    // 5. REUSABLE BUTTON CREATION METHOD
    // ==================================================

    void button(JPanel p, String label, Action a) {

        JButton b = new JButton(label);

        p.add(b);


        // Execute the action when the button is clicked

        b.addActionListener(e -> {

            try {

                a.run();

            } catch (Exception ex) {

                JOptionPane.showMessageDialog(
                        this,
                        ex.getMessage(),
                        "Operation failed",
                        JOptionPane.ERROR_MESSAGE
                );

            } finally {

                refresh();
            }

        });
    }


    // ==================================================
    // 6. GET SELECTED PRODUCT ID
    // ==================================================

    String selected() {

        int r = productTable.getSelectedRow();


        // Check whether a product is selected

        if (r < 0) {

            throw new BusinessException(
                    "Select a product first"
            );
        }


        // Return the selected product ID

        return products.getValueAt(
                productTable.convertRowIndexToModel(r),
                0
        ).toString();
    }


    // ==================================================
    // 7. REUSABLE INPUT FORM
    // ==================================================

    String[] form(
            String title,
            String[] labels,
            String[] defaults
    ) {

        JPanel panel = new JPanel(
                new GridLayout(0, 2, 8, 8)
        );

        JTextField[] fields = new JTextField[labels.length];


        // Dynamically create labels and input fields

        for (int j = 0; j < labels.length; j++) {

            panel.add(new JLabel(labels[j]));

            fields[j] = new JTextField(defaults[j], 20);

            panel.add(fields[j]);
        }


        // Display the input form

        if (JOptionPane.showConfirmDialog(
                this,
                panel,
                title,
                JOptionPane.OK_CANCEL_OPTION
        ) != JOptionPane.OK_OPTION) {

            return null;
        }


        // Collect all entered values

        return Arrays.stream(fields)
                .map(f -> f.getText().trim())
                .toArray(String[]::new);
    }


    // ==================================================
    // 8. ADD OR EDIT PRODUCT
    // ==================================================

    void product(boolean edit) {

        // Retrieve existing product when editing

        Product p = edit
                ? inventory.products()
                    .stream()
                    .filter(x -> x.id().equals(selected()))
                    .findFirst()
                    .orElseThrow()
                : null;


        // Display the appropriate form

        String[] v = edit

                // Edit product form

                ? form(
                    "Edit " + p.id(),

                    new String[]{
                            "Name",
                            "Supplier ID",
                            "Unit price",
                            "Threshold"
                    },

                    new String[]{
                            p.name(),
                            p.supplier(),
                            p.price().toString(),
                            "" + p.threshold()
                    }
                )

                // Add product form

                : form(
                    "Add product",

                    new String[]{
                            "ID",
                            "Name",
                            "Supplier ID",
                            "Unit price",
                            "Opening stock",
                            "Threshold",
                            "Category (General / Essential)"
                    },

                    new String[]{
                            "",
                            "",
                            "",
                            "0",
                            "0",
                            "5",
                            "General"
                    }
                );


        // Stop if the user cancels the form

        if (v == null) {
            return;
        }


        // Update existing product

        if (edit) {

            inventory.update(
                    p.id(),
                    v[0],
                    v[1],
                    new BigDecimal(v[2]),
                    Integer.parseInt(v[3])
            );

        } else {

            // Validate product category

            if (!v[6].equalsIgnoreCase("General")
                    && !v[6].equalsIgnoreCase("Essential")) {

                throw new BusinessException(
                        "Invalid category"
                );
            }


            // Add new product

            inventory.add(
                    v[0],
                    v[1],
                    v[2],
                    new BigDecimal(v[3]),
                    Integer.parseInt(v[4]),
                    Integer.parseInt(v[5]),
                    v[6].equalsIgnoreCase("Essential")
            );
        }
    }


    // ==================================================
    // 9. CREATE CUSTOMER ORDER
    // ==================================================

    void order() {

        // Display customer order form

        String[] v = form(
                "New customer order",

                new String[]{
                        "Customer",
                        "Items (ID:qty,ID:qty)"
                },

                new String[]{
                        "",
                        ""
                }
        );


        // Stop if the user cancels

        if (v == null) {
            return;
        }


        // Store product IDs and ordered quantities

        Map<String, Integer> map = new LinkedHashMap<>();


        // Process each ordered product

        for (String item : v[1].split(",")) {

            String[] pair = item.split(":");


            // Validate the input format

            if (pair.length != 2) {

                throw new BusinessException(
                        "Use ID:quantity format"
                );
            }


            // Convert quantity into an integer

            int q = Integer.parseInt(pair[1].trim());


            // Validate quantity

            if (q <= 0) {

                throw new BusinessException(
                        "Quantity must be positive"
                );
            }


            // Combine quantities if the same product appears twice

            map.merge(
                    pair[0].trim(),
                    q,
                    Math::addExact
            );
        }


        // Complete the sale

        inventory.sale(v[0], map);
    }


    // ==================================================
    // 10. REFRESH APPLICATION DATA
    // ==================================================

    void refresh() {

        // --------------------------------------------------
        // Refresh products table
        // --------------------------------------------------

        products.setRowCount(0);


        // Get search input

        String q = search.getText()
                .toLowerCase(Locale.ROOT);


        // Display matching products

        for (Product p : inventory.products()) {

            if ((p.id() + " " + p.name() + " " + p.category())
                    .toLowerCase(Locale.ROOT)
                    .contains(q)) {

                products.addRow(new Object[]{

                        p.id(),
                        p.name(),
                        p.category(),
                        p.supplier(),
                        p.price(),
                        p.stock(),
                        p.alertLevel(),

                        p.stock() == 0
                                ? "OUT OF STOCK"
                                : p.low()
                                    ? "LOW"
                                    : "OK"

                });
            }
        }


        // --------------------------------------------------
        // Refresh suppliers table
        // --------------------------------------------------

        suppliers.setRowCount(0);

        for (Supplier s : inventory.suppliers()) {

            suppliers.addRow(new Object[]{

                    s.id(),
                    s.name(),
                    s.contact()

            });
        }


        // --------------------------------------------------
        // Refresh transaction history table
        // --------------------------------------------------

        history.setRowCount(0);

        for (Transaction t : inventory.transactions()) {

            for (OrderItem i : t.items()) {

                history.addRow(new Object[]{

                        t.time(),
                        t.type(),
                        t.party(),
                        i.productId(),
                        i.quantity(),
                        i.total()

                });
            }
        }


        // --------------------------------------------------
        // Update dashboard summary
        // --------------------------------------------------

        summary.setText(

                "Products: "
                        + inventory.products().size()

                + "   |   Inventory value: INR "
                        + inventory.value()

                + "   |   Low stock: "
                        + inventory.products()
                            .stream()
                            .filter(Product::low)
                            .count()

                + "   |   Sales: INR "
                        + inventory.revenue()
        );
    }


    // ==================================================
    // 11. MAIN METHOD - APPLICATION ENTRY POINT
    // ==================================================

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {

                // Apply the operating system's UI appearance

                UIManager.setLookAndFeel(
                        UIManager.getSystemLookAndFeelClassName()
                );


                // Create and display the application

                new Main(

                        new Inventory(

                                new Store(
                                        Path.of(
                                                "data",
                                                "inventory.bin"
                                        )
                                )

                        )

                ).setVisible(true);

            } catch (Exception e) {

                JOptionPane.showMessageDialog(
                        null,
                        "Cannot start: " + e.getMessage()
                );
            }

        });
    }

}