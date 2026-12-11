package stockguard;

import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;


// ==================================================
// 1. IDENTIFIED INTERFACE
// ==================================================

interface Identified {

    String id();

}


// ==================================================
// 2. ABSTRACT PRODUCT CLASS
// ==================================================

abstract class Product implements Identified, Serializable {

    private static final long serialVersionUID = 1L;

    // Instance variables

    private final String id;
    private String name;
    private String supplier;
    private BigDecimal price;
    private int stock;
    private int threshold;


    // Constructor

    Product(
            String id,
            String name,
            String supplier,
            BigDecimal price,
            int stock,
            int threshold
    ) {

        this.id = Checks.required(id);

        update(name, supplier, price, threshold);

        if (stock < 0) {
            throw new BusinessException("Negative stock");
        }

        this.stock = stock;
    }


    // Getter methods

    public String id() {
        return id;
    }

    String name() {
        return name;
    }

    String supplier() {
        return supplier;
    }

    BigDecimal price() {
        return price;
    }

    int stock() {
        return stock;
    }

    int threshold() {
        return threshold;
    }


    // Update product details

    void update(String n, String s, BigDecimal p, int t) {

        Checks.required(n);
        Checks.required(s);

        if (p.signum() < 0 || t < 0) {
            throw new BusinessException(
                "Price and threshold must be nonnegative"
            );
        }

        name = n;
        supplier = s;
        price = p;
        threshold = t;
    }


    // Increase or decrease product stock

    void move(int delta) {

        long next = (long) stock + delta;

        if (next < 0 || next > Integer.MAX_VALUE) {
            throw new BusinessException(
                "Insufficient stock or stock overflow"
            );
        }

        stock = (int) next;
    }


    // Abstract methods

    abstract String category();

    abstract int alertLevel();


    // Check whether the product has low stock

    boolean low() {
        return stock <= alertLevel();
    }

}


// ==================================================
// 3. GENERAL PRODUCT CLASS
// ==================================================

final class GeneralProduct extends Product {

    private static final long serialVersionUID = 1L;


    // Constructor

    GeneralProduct(
            String i,
            String n,
            String s,
            BigDecimal p,
            int q,
            int t
    ) {

        super(i, n, s, p, q, t);
    }


    // Return product category

    String category() {
        return "General";
    }


    // Return low-stock alert level

    int alertLevel() {
        return threshold();
    }

}


// ==================================================
// 4. ESSENTIAL PRODUCT CLASS
// ==================================================

final class EssentialProduct extends Product {

    private static final long serialVersionUID = 1L;


    // Constructor

    EssentialProduct(
            String i,
            String n,
            String s,
            BigDecimal p,
            int q,
            int t
    ) {

        super(i, n, s, p, q, t);
    }


    // Return product category

    String category() {
        return "Essential";
    }


    // Essential products have a higher alert level

    int alertLevel() {

        return (int) Math.min(
            Integer.MAX_VALUE,
            2L * threshold()
        );
    }

}


// ==================================================
// 5. SUPPLIER RECORD
// ==================================================

record Supplier(
        String id,
        String name,
        String contact
) implements Identified, Serializable {

}


// ==================================================
// 6. ORDER ITEM RECORD
// ==================================================

record OrderItem(
        String productId,
        int quantity,
        BigDecimal unitPrice
) implements Serializable {


    // Calculate the total price of an order item

    BigDecimal total() {

        return unitPrice.multiply(
            BigDecimal.valueOf(quantity)
        );
    }

}


// ==================================================
// 7. TRANSACTION RECORD
// ==================================================

record Transaction(
        String id,
        LocalDateTime time,
        String type,
        String party,
        List<OrderItem> items
) implements Identified, Serializable {


    // Compact constructor

    Transaction {

        items = List.copyOf(items);
    }


    // Calculate the total transaction amount

    BigDecimal total() {

        return items.stream()
                .map(OrderItem::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

}


// ==================================================
// 8. CUSTOM EXCEPTION CLASS
// ==================================================

class BusinessException extends RuntimeException {


    // Constructor

    BusinessException(String m) {

        super(m);
    }

}


// ==================================================
// 9. VALIDATION UTILITY CLASS
// ==================================================

class Checks {


    // Validate required fields

    static String required(String s) {

        if (s == null || s.isBlank()) {
            throw new BusinessException(
                "Required field is empty"
            );
        }

        return s.trim();
    }

}