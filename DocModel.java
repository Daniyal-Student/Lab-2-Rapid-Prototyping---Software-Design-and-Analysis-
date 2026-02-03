// DocModel.java
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DocModel {

    // ==== Inner data classes ====

    public static class Comment {
        public String id;
        public int startOffset;
        public int endOffset;
        public String text;
        public String author;

        public Comment(String id, int startOffset, int endOffset, String text, String author) {
            this.id = id;
            this.startOffset = startOffset;
            this.endOffset = endOffset;
            this.text = text;
            this.author = author;
        }
    }

    public static class UserAccount {
        public String username;
        public String password;
        public String email;

        public UserAccount(String username, String password, String email) {
            this.username = username;
            this.password = password;
            this.email = email;
        }
    }

    public static class CatalogItem {
        public String id;
        public String name;
        public String description;
        public String category;

        public CatalogItem(String id, String name, String description, String category) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.category = category;
        }

        @Override
        public String toString() {
            return id + " | " + name + " | " + category;
        }
    }

    // ==== Model state ====

    private final Map<String, UserAccount> accounts = new HashMap<>();
    private final List<Comment> comments = new ArrayList<>();
    private final List<CatalogItem> catalogItems = new ArrayList<>();
    private UserAccount currentUser;

    private static final String CATALOG_FILE = "catalog.csv";
    private static final String DOCUMENTS_FILE = "documents.csv";

    // ==== Account logic ====

    public UserAccount getCurrentUser() {
        return currentUser;
    }

    public boolean login(String username, String password) {
        UserAccount acc = accounts.get(username);
        if (acc != null && acc.password.equals(password)) {
            currentUser = acc;
            return true;
        }
        return false;
    }

    public boolean createAccount(String username, String password, String email) {
        if (accounts.containsKey(username)) return false;
        UserAccount acc = new UserAccount(username, password, email);
        accounts.put(username, acc);
        currentUser = acc;
        return true;
    }

    public void logout() {
        currentUser = null;
        comments.clear();
    }

    // ==== Comment logic ====

    public List<Comment> getComments() {
        return comments;
    }

    public void addComment(int start, int end, String text) {
        if (currentUser == null) return;
        Comment c = new Comment(
                String.valueOf(System.currentTimeMillis()),
                start,
                end,
                text.trim(),
                currentUser.username
        );
        comments.add(c);
    }

    // ==== Document creation logic ====

    public void createDocument(String documentName) throws IOException {
        if (currentUser == null) {
            throw new IllegalStateException("No user logged in");
        }
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String csvLine = String.format("\"%s\",\"%s\",\"%s\"%n",
                currentUser.username, documentName.trim(), timestamp);
        try (FileWriter csvWriter = new FileWriter(DOCUMENTS_FILE, true)) {
            csvWriter.write(csvLine);
        }
    }

    // ==== Catalog logic ====

    public List<CatalogItem> getCatalogItems() {
        return catalogItems;
    }

    public void loadCatalogFromCSV() {
        catalogItems.clear();
        File file = new File(CATALOG_FILE);
        if (!file.exists()) {
            createDefaultCatalog();
            return;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length >= 4) {
                    catalogItems.add(new CatalogItem(
                            parts[0].replace("\"", "").trim(),
                            parts[1].replace("\"", "").trim(),
                            parts[2].replace("\"", "").trim(),
                            parts[3].replace("\"", "").trim()
                    ));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void createDefaultCatalog() {
        catalogItems.add(new CatalogItem("1", "Laptop", "High-performance laptop", "Electronics"));
        catalogItems.add(new CatalogItem("2", "Mouse", "Wireless optical mouse", "Electronics"));
        catalogItems.add(new CatalogItem("3", "Desk", "Standing desk", "Furniture"));
        saveCatalogToCSV();
    }

    public void saveCatalogToCSV() {
        try (FileWriter writer = new FileWriter(CATALOG_FILE)) {
            writer.write("ID,Name,Description,Category\n");
            for (CatalogItem item : catalogItems) {
                writer.write(String.format("\"%s\",\"%s\",\"%s\",\"%s\"%n",
                        item.id, item.name, item.description, item.category));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void addCatalogItem(CatalogItem item) {
        catalogItems.add(item);
        saveCatalogToCSV();
    }

    public void updateCatalogItem(CatalogItem item) {
        // item is already in list; just save
        saveCatalogToCSV();
    }

    public void deleteCatalogItem(CatalogItem item) {
        catalogItems.remove(item);
        saveCatalogToCSV();
    }
}
