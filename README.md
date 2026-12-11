# StockGuard
A dependency-free Core Java desktop inventory and order manager for small businesses. Java 17+ (tested with JDK 21).

## Run on Windows
Extract the ZIP, open a terminal in the StockGuard folder, verify `java -version` and `javac -version`, then run `./run.bat` in PowerShell. Alternatively:
```
javac -d out src/stockguard/*.java
java -cp out stockguard.Main
```
On Linux/macOS use `sh run.sh`. A graphical desktop is required.

## Demo
1. Suppliers: add ID S001, name Local Wholesale, contact 9000000000.
2. Products: add P001, Rice, S001, price 60, opening stock 20, threshold 5, Essential.
3. Add P002, Soap, S001, price 30, opening stock 10, threshold 3, General.
4. New order: customer Demo Customer, items `P001:12,P002:2`. Revenue becomes INR 780; rice stock becomes 8 and triggers a low-stock alert.
5. Try ordering P001:99; stock and revenue remain unchanged.
6. Select Rice and restock 20. Open Transactions & reports and export to an empty folder. Restart to verify persistence.

## Architecture
Swing UI (`Main`) -> business service (`Inventory`) -> generic repository (`Repository`, `MemoryRepository`) -> local persistence (`Store`, `State`). `Model.java` contains domain types. GeneralProduct and EssentialProduct override alertLevel: essential products trigger alerts at twice their configured threshold. Transaction composes immutable order items with historical unit prices. BigDecimal avoids floating-point money errors. Multi-item orders validate all lines before modifying stock. CSV exports include transaction line items.

## Tests
```
javac -d out src/stockguard/*.java tests/stockguard/*.java
java -cp out stockguard.InventoryTest
```
Tests exercise multi-item sales, rejection without partial deduction, restocking, updates, persistence, polymorphism, CSV export and deletion.

## Limitations
Single-user local prototype, no authentication, no concurrent instances, no database, no purchase-cost accounting (inventory value uses selling price). Serialized data is intended only for trusted local files; never load files from strangers. Product category is fixed at creation. Supplier IDs can be updated by re-entering the same ID. UI needs manual desktop verification; automated tests cover business logic, not GUI interactions.
