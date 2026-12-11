package stockguard;

import java.io.*;
import java.math.*;
import java.nio.file.*;
import java.time.*;
import java.util.*;


class Inventory {

    // ==================================================
    // 1. INSTANCE VARIABLES
    // ==================================================

    private State state;

    private final Store store;


    // ==================================================
    // 2. CONSTRUCTOR
    // ==================================================

    Inventory(Store s) throws Exception {

        store = s;

        state = s.load();
    }


    // ==================================================
    // 3. GETTER METHODS
    // ==================================================

    // Retrieve all products

    List<Product> products() {

        return state.products.all();
    }


    // Retrieve all suppliers

    List<Supplier> suppliers() {

        return state.suppliers.all();
    }


    // Retrieve all transactions

    List<Transaction> transactions() {

        return state.transactions.all();
    }


    // ==================================================
    // 4. COMMIT AND RECOVERY MECHANISM
    // ==================================================

    private void commit(Runnable action) {

        try {

            // Execute the requested operation

            action.run();


            // Save the updated application state

            store.save(state);

        } catch (Exception e) {

            try {

                // Recover previously saved data

                state = store.load();

            } catch (Exception recovery) {

                throw new BusinessException(
                        "Storage recovery failed; restart application"
                );
            }

            throw new BusinessException(e.getMessage());
        }
    }


    // ==================================================
    // 5. ADD OR UPDATE SUPPLIER
    // ==================================================

    void supplier(String id, String name, String contact) {

        // Validate supplier details

        String i = Checks.required(id);

        String n = Checks.required(name);

        String c = Checks.required(contact);


        // Store supplier details

        commit(() -> {

            state.suppliers.put(
                    new Supplier(i, n, c)
            );

        });
    }


    // ==================================================
    // 6. ADD NEW PRODUCT
    // ==================================================

    void add(
            String id,
            String name,
            String supplier,
            BigDecimal price,
            int stock,
            int threshold,
            boolean essential
    ) {

        // Validate product ID

        id = Checks.required(id);


        // Check whether the supplier exists

        state.suppliers.get(supplier);


        // Store product ID for use inside lambda

        String key = id;


        // Check for duplicate product ID

        if (products().stream()
                .anyMatch(p -> p.id().equals(key))) {

            throw new BusinessException(
                    "Duplicate product ID"
            );
        }


        // Create the appropriate product object

        Product p = essential

                ? new EssentialProduct(
                        id,
                        name,
                        supplier,
                        price,
                        stock,
                        threshold
                )

                : new GeneralProduct(
                        id,
                        name,
                        supplier,
                        price,
                        stock,
                        threshold
                );


        // Save the new product

        commit(() -> state.products.put(p));
    }


    // ==================================================
    // 7. UPDATE EXISTING PRODUCT
    // ==================================================

    void update(
            String id,
            String name,
            String supplier,
            BigDecimal price,
            int threshold
    ) {

        // Check whether the supplier exists

        state.suppliers.get(supplier);


        // Update product details and save changes

        commit(() -> {

            state.products.get(id).update(
                    name,
                    supplier,
                    price,
                    threshold
            );

        });
    }


    // ==================================================
    // 8. DELETE PRODUCT
    // ==================================================

    void delete(String id) {

        // Only products with zero stock can be deleted

        if (state.products.get(id).stock() != 0) {

            throw new BusinessException(
                    "Only zero-stock products can be deleted"
            );
        }


        // Remove the product and save changes

        commit(() -> state.products.remove(id));
    }


    // ==================================================
    // 9. PROCESS CUSTOMER SALE
    // ==================================================

    void sale(
            String customer,
            Map<String, Integer> quantities
    ) {

        // Validate customer name

        String party = Checks.required(customer);


        // Check whether the order is empty

        if (quantities.isEmpty()) {

            throw new BusinessException("Empty order");
        }


        // Create a list to store ordered items

        List<OrderItem> items = new ArrayList<>();


        // Validate each ordered product

        quantities.forEach((id, q) -> {

            Product p = state.products.get(id);


            // Check whether sufficient stock is available

            if (q <= 0 || q > p.stock()) {

                throw new BusinessException(
                        "Invalid or insufficient quantity for " + id
                );
            }


            // Add the validated product to the order

            items.add(
                    new OrderItem(
                            id,
                            q,
                            p.price()
                    )
            );

        });


        // Process the sale and save changes

        commit(() -> {

            // Reduce the stock of each ordered product

            items.forEach(i -> {

                state.products
                        .get(i.productId())
                        .move(-i.quantity());

            });


            // Record the sale transaction

            record("SALE", party, items);

        });
    }


    // ==================================================
    // 10. RESTOCK PRODUCT
    // ==================================================

    void restock(String id, int q) {

        // Retrieve the product

        Product p = state.products.get(id);


        // Validate restock quantity

        if (q <= 0) {

            throw new BusinessException(
                    "Quantity must be positive"
            );
        }


        // Increase stock and record the transaction

        commit(() -> {

            p.move(q);

            record(
                    "RESTOCK",
                    p.supplier(),

                    List.of(
                            new OrderItem(
                                    id,
                                    q,
                                    p.price()
                            )
                    )
            );

        });
    }


    // ==================================================
    // 11. RECORD TRANSACTION
    // ==================================================

    private void record(
            String type,
            String party,
            List<OrderItem> items
    ) {

        state.transactions.put(

                new Transaction(

                        UUID.randomUUID().toString(),

                        LocalDateTime.now(),

                        type,

                        party,

                        items
                )
        );
    }


    // ==================================================
    // 12. CALCULATE TOTAL INVENTORY VALUE
    // ==================================================

    BigDecimal value() {

        return products()
                .stream()

                .map(p -> p.price().multiply(
                        BigDecimal.valueOf(p.stock())
                ))

                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }


    // ==================================================
    // 13. CALCULATE TOTAL SALES REVENUE
    // ==================================================

    BigDecimal revenue() {

        return transactions()
                .stream()

                .filter(t -> t.type().equals("SALE"))

                .map(Transaction::total)

                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }


    // ==================================================
    // 14. FORMAT CSV VALUES
    // ==================================================

    static String csv(String s) {

        // Protect against common CSV formula injection

        if (!s.isEmpty()
                && "=+-@\t\r\n".indexOf(s.charAt(0)) >= 0) {

            s = "'" + s;
        }


        // Escape double quotation marks

        return "\"" + s.replace("\"", "\"\"") + "\"";
    }


    // ==================================================
    // 15. EXPORT CSV REPORTS
    // ==================================================

    void export(Path dir) throws IOException {

        // Create the destination directory

        Files.createDirectories(dir);


        // --------------------------------------------------
        // Export inventory report
        // --------------------------------------------------

        try (
                var w = Files.newBufferedWriter(
                        dir.resolve("inventory.csv")
                )
        ) {

            // Write column headings

            w.write(
                    "ID,Name,Category,Supplier,"
                    + "Price,Stock,Alert level\n"
            );


            // Write product details

            for (Product p : products()) {

                w.write(

                        csv(p.id()) + ","

                        + csv(p.name()) + ","

                        + p.category() + ","

                        + csv(p.supplier()) + ","

                        + p.price() + ","

                        + p.stock() + ","

                        + p.alertLevel() + "\n"
                );
            }
        }


        // --------------------------------------------------
        // Export transaction report
        // --------------------------------------------------

        try (
                var w = Files.newBufferedWriter(
                        dir.resolve("transactions.csv")
                )
        ) {

            // Write column headings

            w.write(
                    "ID,Time,Type,Party,Product,"
                    + "Quantity,Unit price,Total\n"
            );


            // Write transaction details

            for (Transaction t : transactions()) {

                for (OrderItem i : t.items()) {

                    w.write(

                            t.id() + ","

                            + t.time() + ","

                            + t.type() + ","

                            + csv(t.party()) + ","

                            + csv(i.productId()) + ","

                            + i.quantity() + ","

                            + i.unitPrice() + ","

                            + i.total() + "\n"
                    );
                }
            }
        }
    }

}