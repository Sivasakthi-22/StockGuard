package stockguard;

import java.io.*;
import java.nio.file.*;
import java.util.*;


// ==================================================
// 1. GENERIC REPOSITORY INTERFACE
// ==================================================

interface Repository<T extends Identified> {

    void put(T value);

    T get(String id);

    List<T> all();

    void remove(String id);

}


// ==================================================
// 2. MEMORY REPOSITORY CLASS
// ==================================================

class MemoryRepository<T extends Identified>
        implements Repository<T>, Serializable {

    private static final long serialVersionUID = 1L;


    // Store objects using their unique ID

    private final Map<String, T> data = new LinkedHashMap<>();


    // Add or update an object

    public void put(T v) {

        data.put(v.id(), v);
    }


    // Retrieve an object using its ID

    public T get(String id) {

        T v = data.get(id);

        if (v == null) {
            throw new BusinessException("Unknown ID: " + id);
        }

        return v;
    }


    // Retrieve all stored objects

    public List<T> all() {

        return List.copyOf(data.values());
    }


    // Remove an object using its ID

    public void remove(String id) {

        get(id);

        data.remove(id);
    }

}


// ==================================================
// 3. STATE CLASS
// ==================================================

class State implements Serializable {

    private static final long serialVersionUID = 1L;


    // Repository for storing products

    final MemoryRepository<Product> products =
            new MemoryRepository<>();


    // Repository for storing suppliers

    final MemoryRepository<Supplier> suppliers =
            new MemoryRepository<>();


    // Repository for storing transactions

    final MemoryRepository<Transaction> transactions =
            new MemoryRepository<>();

}


// ==================================================
// 4. STORE CLASS
// ==================================================

class Store {

    private final Path path;


    // Constructor

    Store(Path p) {

        path = p;
    }


    // Load previously saved application data

    State load() throws IOException, ClassNotFoundException {

        // Return an empty state if the file does not exist

        if (!Files.exists(path)) {
            return new State();
        }


        // Read the saved objects from the file

        try (
            var in = new ObjectInputStream(
                Files.newInputStream(path)
            )
        ) {

            return (State) in.readObject();
        }
    }


    // Save application data to a file

    void save(State s) throws IOException {

        // Get the parent directory of the file

        Path parent = path.toAbsolutePath().getParent();


        // Create the directory if it does not exist

        Files.createDirectories(parent);


        // Create a temporary file

        Path tmp = Files.createTempFile(
            parent,
            "stockguard-",
            ".tmp"
        );


        try {

            // Write the application state to the temporary file

            try (
                var out = new ObjectOutputStream(
                    Files.newOutputStream(tmp)
                )
            ) {

                out.writeObject(s);
            }


            // Replace the original file with the temporary file

            try {

                Files.move(
                    tmp,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                );

            } catch (AtomicMoveNotSupportedException e) {

                // Alternative if atomic file movement is unsupported

                Files.move(
                    tmp,
                    path,
                    StandardCopyOption.REPLACE_EXISTING
                );
            }

        } finally {

            // Delete the temporary file if it still exists

            Files.deleteIfExists(tmp);
        }
    }

}