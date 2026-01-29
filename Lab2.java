import java.awt.*;
import java.awt.event.*;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.text.*;

public class Lab2 {

    //comment model
    static class Comment {
        String id;
        int startOffset;
        int endOffset;
        String text;
        String author;

        Comment(String id, int startOffset, int endOffset, String text, String author) {
            this.id = id;
            this.startOffset = startOffset;
            this.endOffset = endOffset;
            this.text = text;
            this.author = author;
        }
    }

    //user account
    static class UserAccount {
        String username;
        String password;
        String email;

        UserAccount(String username, String password, String email) {
            this.username = username;
            this.password = password;
            this.email = email;
        }
    }

    //Catalog item for Lab 2 requirements
    static class CatalogItem {
        String id;
        String name;
        String description;
        String category;

        CatalogItem(String id, String name, String description, String category) {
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

    private final JFrame frame;
    private final JTextPane editorPane;
    private final DefaultListModel<Comment> commentsModel;
    private final JList<Comment> commentsList;
    private final List<Comment> comments = new ArrayList<>();
    
    //Account management
    private final Map<String, UserAccount> accounts = new HashMap<>();
    private UserAccount currentUser = null;
    
    //Catalog management (Lab 2 requirement)
    private final List<CatalogItem> catalogItems = new ArrayList<>();
    private static final String CATALOG_FILE = "catalog.csv";
    private JTextField docField;
    private JButton joinButton;
    private JButton createDocButton;
    
    //Autosave indicator
    private JLabel savedLabel;
    private Timer saveTimer;
    private Timer flashTimer;

    public Lab2() {
        frame = new JFrame("Docs Clone POC (Java)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 600);
        frame.setLocationRelativeTo(null);

        //Initialize timer
        initializeSaveTimers();

        //Show login/register
        showLoginDialog();

        //Top bar: account info , doc/share code , join button
        JPanel topBar = createTopBar();

        //Main: editor + comments sidebar
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.85); // editor gets 85%, comments get 15%

        //Editor
        editorPane = new JTextPane();
        editorPane.setFont(new Font("SansSerif", Font.PLAIN, 14));

        JScrollPane editorScroll = new JScrollPane(editorPane);
        JPanel editorPanel = new JPanel(new BorderLayout());
        editorPanel.add(createToolbar(), BorderLayout.NORTH);
        editorPanel.add(editorScroll, BorderLayout.CENTER);

        //Comments
        commentsModel = new DefaultListModel<>();
        commentsList = new JList<>(commentsModel);
        commentsList.setCellRenderer(new CommentCellRenderer());
        JScrollPane commentsScroll = new JScrollPane(commentsList);
        
        //comments panel size
        commentsScroll.setPreferredSize(new Dimension(200, 0));

        JButton addCommentButton = new JButton("+ Comment");
        addCommentButton.setFont(new Font("SansSerif", Font.PLAIN, 10));
        addCommentButton.addActionListener(e -> onAddComment());

        JPanel commentsHeader = new JPanel(new BorderLayout());
        JLabel commentsLabel = new JLabel("Comments");
        commentsLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        commentsHeader.add(commentsLabel, BorderLayout.WEST);
        commentsHeader.add(addCommentButton, BorderLayout.EAST);

        JPanel commentsPanel = new JPanel(new BorderLayout());
        commentsPanel.add(commentsHeader, BorderLayout.NORTH);
        commentsPanel.add(commentsScroll, BorderLayout.CENTER);
        commentsPanel.setBorder(BorderFactory.createTitledBorder(""));

        //Jump to text from comment
        commentsList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Comment c = commentsList.getSelectedValue();
                    if (c != null) {
                        try {
                            editorPane.requestFocusInWindow();
                            editorPane.setCaretPosition(c.startOffset);
                            editorPane.select(c.startOffset, c.endOffset);
                        } catch (Exception ex) {
                            ex.printStackTrace();
                        }
                    }
                }
            }
        });

        splitPane.setLeftComponent(editorPanel);
        splitPane.setRightComponent(commentsPanel);

        frame.setLayout(new BorderLayout());
        frame.add(topBar, BorderLayout.NORTH);
        frame.add(splitPane, BorderLayout.CENTER);
    }

    // ...existing code...
    private void initializeSaveTimers() {
        //Create saved label-initially invisible
        savedLabel = new JLabel("Saved");
        savedLabel.setForeground(Color.GREEN);
        savedLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        savedLabel.setVisible(false);

        //30 sec timer for saved
        saveTimer = new Timer(30000, e -> flashSavedLabel());
        
        //saved label timeout
        flashTimer = new Timer(2000, e -> {
            savedLabel.setVisible(false);
            flashTimer.stop();
        });
        
        saveTimer.start();
    }

    private void flashSavedLabel() {
        savedLabel.setVisible(true);
        if (flashTimer.isRunning()) {
            flashTimer.restart();
        } else {
            flashTimer.start();
        }
    }

    private JPanel createTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        
        //Left - Account info and document joining
        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        
        //Account info
        JLabel userLabel = new JLabel("Not logged in");
        if (currentUser != null) {
            userLabel.setText("Logged in as: " + currentUser.username);
        }
        
        JButton logoutBtn = new JButton("Logout");
        logoutBtn.addActionListener(e -> logout());
        
        leftPanel.add(userLabel);
        leftPanel.add(logoutBtn);
        leftPanel.add(Box.createHorizontalStrut(20)); // spacer
        
        //Document joining
        leftPanel.add(new JLabel("Document / Share code:"));
        docField = new JTextField("demo-doc-1", 20);
        joinButton = new JButton("Join document");
        
        joinButton.addActionListener(e -> {
            if (currentUser == null) {
                JOptionPane.showMessageDialog(frame, "Please create an account and login first.", 
                    "Account Required", JOptionPane.WARNING_MESSAGE);
                showLoginDialog();
                return;
            }
            
            String docId = docField.getText().trim();
            if (docId.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Enter a document/share code.");
            } else {
                // For POC: just show a message. Later: connect to backend / WebSocket.
                JOptionPane.showMessageDialog(frame, "Joined document: " + docId + " (POC only)");
            }
        });
        
        //Create Document button
        createDocButton = new JButton("Create Document");
        createDocButton.addActionListener(e -> createDocument());
        
        leftPanel.add(docField);
        leftPanel.add(joinButton);
        leftPanel.add(createDocButton);
        
        //Right - Saved label
        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        rightPanel.add(savedLabel);
        
        topBar.add(leftPanel, BorderLayout.WEST);
        topBar.add(rightPanel, BorderLayout.EAST);
        
        return topBar;
    }

    private void createDocument() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(frame, "Please create an account and login first.", 
                "Account Required", JOptionPane.WARNING_MESSAGE);
            showLoginDialog();
            return;
        }
        
        String documentName = JOptionPane.showInputDialog(frame, "Enter document name:");
        if (documentName == null || documentName.trim().isEmpty()) {
            return;
        }
        
        // Write to CSV file
        try {
            FileWriter csvWriter = new FileWriter("documents.csv", true); // append mode
            
            // Format: username, document name, timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String csvLine = String.format("\"%s\",\"%s\",\"%s\"\n", 
                currentUser.username, documentName.trim(), timestamp);
            
            csvWriter.write(csvLine);
            csvWriter.close();
            
            JOptionPane.showMessageDialog(frame, 
                "Document '" + documentName + "' created successfully!\nSaved to documents.csv");
            
            // Update the document field with the new document name
            docField.setText(documentName.trim());
            
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, 
                "Error creating document: " + e.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    // ...existing code...
    private void showLoginDialog() {
        JDialog loginDialog = new JDialog(frame, "Login / Create Account", true);
        loginDialog.setSize(400, 300);
        loginDialog.setLocationRelativeTo(frame);
        loginDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);

        //Username
        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextField usernameField = new JTextField(15);
        panel.add(usernameField, gbc);

        //Password
        gbc.gridx = 0; gbc.gridy = 1; gbc.anchor = GridBagConstraints.EAST; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JPasswordField passwordField = new JPasswordField(15);
        panel.add(passwordField, gbc);

        //Email - creation
        gbc.gridx = 0; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextField emailField = new JTextField(15);
        panel.add(emailField, gbc);

        //Buttons
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.fill = GridBagConstraints.HORIZONTAL;
        JButton loginBtn = new JButton("Login");
        JButton createBtn = new JButton("Create Account");
        JButton exitBtn = new JButton("Exit Application");

        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(loginBtn);
        buttonPanel.add(createBtn);
        buttonPanel.add(exitBtn);
        panel.add(buttonPanel, gbc);

        loginBtn.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            
            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(loginDialog, "Please enter username and password.");
                return;
            }
            
            UserAccount account = accounts.get(username);
            if (account != null && account.password.equals(password)) {
                currentUser = account;
                loginDialog.dispose();
                updateTopBarAfterLogin();
                JOptionPane.showMessageDialog(frame, "Welcome back, " + username + "!");
            } else {
                JOptionPane.showMessageDialog(loginDialog, "Invalid username or password.");
            }
        });

        createBtn.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword());
            String email = emailField.getText().trim();
            
            if (username.isEmpty() || password.isEmpty() || email.isEmpty()) {
                JOptionPane.showMessageDialog(loginDialog, "Please fill in all fields.");
                return;
            }
            
            if (accounts.containsKey(username)) {
                JOptionPane.showMessageDialog(loginDialog, "Username already exists.");
                return;
            }
            
            UserAccount newAccount = new UserAccount(username, password, email);
            accounts.put(username, newAccount);
            currentUser = newAccount;
            loginDialog.dispose();
            updateTopBarAfterLogin();
            JOptionPane.showMessageDialog(frame, "Account created. Welcome, " + username);
        });

        exitBtn.addActionListener(e -> {
            System.exit(0);
        });

        loginDialog.add(panel);
        loginDialog.setVisible(true);
    }

    private void updateTopBarAfterLogin() {
        frame.remove(frame.getContentPane().getComponent(0)); //Remove old top bar
        frame.add(createTopBar(), BorderLayout.NORTH, 0); //Add new top bar
        frame.revalidate();
        frame.repaint();
    }

    private void logout() {
        currentUser = null;
        comments.clear();
        commentsModel.clear();
        editorPane.setText("");
        editorPane.getHighlighter().removeAllHighlights();
        
        if (saveTimer != null) {
            saveTimer.stop();
        }
        if (flashTimer != null) {
            flashTimer.stop();
        }
        
        showLoginDialog();
    }

    //toolbar buttons
    private JToolBar createToolbar() {
        JToolBar toolbar = new JToolBar();

        JButton viewBtn = new JButton("View");
        viewBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Bold));

        JButton sizeBtn = new JButton("Size");
        sizeBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Italic));

        JButton fontBtn = new JButton("Font");
        fontBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Underline));

        toolbar.add(viewBtn);
        toolbar.add(sizeBtn);
        toolbar.add(fontBtn);
        toolbar.addSeparator();
        
        //Catalog Manager button (Lab 2 requirement)
        JButton catalogBtn = new JButton("Catalog Manager");
        catalogBtn.addActionListener(e -> openCatalogManager());
        toolbar.add(catalogBtn);

        return toolbar;
    }

    private void toggleStyle(Object styleAttribute) {
        StyledDocument doc = editorPane.getStyledDocument();
        int start = editorPane.getSelectionStart();
        int end = editorPane.getSelectionEnd();
        if (start == end) return;

        SimpleAttributeSet attrs = new SimpleAttributeSet();
        boolean current = false;
        AttributeSet inputAttributes = editorPane.getInputAttributes();
        Object value = inputAttributes.getAttribute(styleAttribute);
        if (value instanceof Boolean) current = (Boolean) value;
        else if (value instanceof Integer) current = ((Integer) value) != 0;

        StyleConstants.setBold(attrs, StyleConstants.isBold(inputAttributes));
        StyleConstants.setItalic(attrs, StyleConstants.isItalic(inputAttributes));
        StyleConstants.setUnderline(attrs, StyleConstants.isUnderline(inputAttributes));

        if (styleAttribute == StyleConstants.CharacterConstants.Bold) {
            StyleConstants.setBold(attrs, !StyleConstants.isBold(inputAttributes));
        } else if (styleAttribute == StyleConstants.CharacterConstants.Italic) {
            StyleConstants.setItalic(attrs, !StyleConstants.isItalic(inputAttributes));
        } else if (styleAttribute == StyleConstants.CharacterConstants.Underline) {
            StyleConstants.setUnderline(attrs, !StyleConstants.isUnderline(inputAttributes));
        }

        doc.setCharacterAttributes(start, end - start, attrs, false);
    }

    private void onAddComment() {
        if (currentUser == null) {
            JOptionPane.showMessageDialog(frame, "Please login first to add comments.");
            return;
        }
        
        int start = editorPane.getSelectionStart();
        int end = editorPane.getSelectionEnd();
        if (start == end) {
            JOptionPane.showMessageDialog(frame, "Select some text first.");
            return;
        }

        String text = JOptionPane.showInputDialog(frame, "Enter your comment:");
        if (text == null || text.trim().isEmpty()) return;

        Comment c = new Comment(
                String.valueOf(System.currentTimeMillis()),
                start,
                end,
                text.trim(),
                currentUser.username
        );
        comments.add(c);
        commentsModel.addElement(c);

        highlightRange(c.startOffset, c.endOffset, new Color(255, 243, 176)); // light yellow
    }

    private void highlightRange(int start, int end, Color color) {
        Highlighter highlighter = editorPane.getHighlighter();
        try {
            highlighter.addHighlight(start, end, new DefaultHighlighter.DefaultHighlightPainter(color));
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    static class CommentCellRenderer extends JLabel implements ListCellRenderer<Comment> {
        CommentCellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends Comment> list,
                Comment value,
                int index,
                boolean isSelected,
                boolean cellHasFocus
        ) {
            // Shortened display for thinner panel
            String display = "<html><b>" + value.author + "</b><br/><font size='2'>" + 
                            (value.text.length() > 30 ? value.text.substring(0, 30) + "..." : value.text) + 
                            "</font></html>";
            setText(display);
            if (isSelected) {
                setBackground(new Color(220, 235, 252));
            } else {
                setBackground(Color.WHITE);
            }
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            return this;
        }
    }

    
    
    private void loadCatalogFromCSV() {
        catalogItems.clear();
        try {
            java.io.File file = new java.io.File(CATALOG_FILE);
            if (!file.exists()) {
                //Create default catalog file
                createDefaultCatalog();
                return;
            }
            
            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(file));
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue; //Skip header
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
            reader.close();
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
    
    private void saveCatalogToCSV() {
        try {
            FileWriter writer = new FileWriter(CATALOG_FILE);
            writer.write("ID,Name,Description,Category\n");
            for (CatalogItem item : catalogItems) {
                writer.write(String.format("\"%s\",\"%s\",\"%s\",\"%s\"\n",
                    item.id, item.name, item.description, item.category));
            }
            writer.close();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(frame, "Error saving catalog: " + e.getMessage());
        }
    }
    
    private void openCatalogManager() {
        loadCatalogFromCSV();
        
        JDialog catalogDialog = new JDialog(frame, "Catalog Management System", false);
        catalogDialog.setSize(800, 500);
        catalogDialog.setLocationRelativeTo(frame);
        
        DefaultListModel<CatalogItem> catalogModel = new DefaultListModel<>();
        for (CatalogItem item : catalogItems) {
            catalogModel.addElement(item);
        }
        
        JList<CatalogItem> catalogList = new JList<>(catalogModel);
        catalogList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(catalogList);
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        
        JButton viewBtn = new JButton("View Details");
        JButton addBtn = new JButton("Add Item");
        JButton editBtn = new JButton("Edit Item");
        JButton deleteBtn = new JButton("Delete Item");
        JButton refreshBtn = new JButton("Refresh from CSV");
        
        viewBtn.addActionListener(e -> {
            CatalogItem selected = catalogList.getSelectedValue();
            if (selected != null) {
                JOptionPane.showMessageDialog(catalogDialog,
                    "ID: " + selected.id + "\n" +
                    "Name: " + selected.name + "\n" +
                    "Description: " + selected.description + "\n" +
                    "Category: " + selected.category,
                    "Item Details", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(catalogDialog, "Please select an item first.");
            }
        });
        
        addBtn.addActionListener(e -> {
            JTextField idField = new JTextField();
            JTextField nameField = new JTextField();
            JTextField descField = new JTextField();
            JTextField categoryField = new JTextField();
            
            Object[] message = {
                "ID:", idField,
                "Name:", nameField,
                "Description:", descField,
                "Category:", categoryField
            };
            
            int option = JOptionPane.showConfirmDialog(catalogDialog, message, "Add New Item", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String id = idField.getText().trim();
                String name = nameField.getText().trim();
                String desc = descField.getText().trim();
                String category = categoryField.getText().trim();
                
                if (id.isEmpty() || name.isEmpty() || desc.isEmpty() || category.isEmpty()) {
                    JOptionPane.showMessageDialog(catalogDialog, "All fields are required!");
                    return;
                }
                
                CatalogItem newItem = new CatalogItem(id, name, desc, category);
                catalogItems.add(newItem);
                catalogModel.addElement(newItem);
                saveCatalogToCSV();
                JOptionPane.showMessageDialog(catalogDialog, "Item added successfully!");
            }
        });
        
        editBtn.addActionListener(e -> {
            CatalogItem selected = catalogList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(catalogDialog, "Please select an item first.");
                return;
            }
            
            JTextField nameField = new JTextField(selected.name);
            JTextField descField = new JTextField(selected.description);
            JTextField categoryField = new JTextField(selected.category);
            
            Object[] message = {
                "ID: " + selected.id + " (cannot change)",
                "Name:", nameField,
                "Description:", descField,
                "Category:", categoryField
            };
            
            int option = JOptionPane.showConfirmDialog(catalogDialog, message, "Edit Item", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String name = nameField.getText().trim();
                String desc = descField.getText().trim();
                String category = categoryField.getText().trim();
                
                if (name.isEmpty() || desc.isEmpty() || category.isEmpty()) {
                    JOptionPane.showMessageDialog(catalogDialog, "All fields are required!");
                    return;
                }
                
                selected.name = name;
                selected.description = desc;
                selected.category = category;
                catalogList.repaint();
                saveCatalogToCSV();
                JOptionPane.showMessageDialog(catalogDialog, "Item updated successfully!");
            }
        });
        
        deleteBtn.addActionListener(e -> {
            CatalogItem selected = catalogList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(catalogDialog, "Please select an item first.");
                return;
            }
            
            int confirm = JOptionPane.showConfirmDialog(catalogDialog,
                "Delete item: " + selected.name + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
            
            if (confirm == JOptionPane.YES_OPTION) {
                catalogItems.remove(selected);
                catalogModel.removeElement(selected);
                saveCatalogToCSV();
                JOptionPane.showMessageDialog(catalogDialog, "Item deleted successfully!");
            }
        });
        
        refreshBtn.addActionListener(e -> {
            loadCatalogFromCSV();
            catalogModel.clear();
            for (CatalogItem item : catalogItems) {
                catalogModel.addElement(item);
            }
            JOptionPane.showMessageDialog(catalogDialog, "Catalog refreshed from CSV file!");
        });
        
        buttonPanel.add(viewBtn);
        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(refreshBtn);
        
        catalogDialog.setLayout(new BorderLayout());
        catalogDialog.add(new JLabel("Catalog Items (Double-click to view, or use buttons below)", JLabel.CENTER), BorderLayout.NORTH);
        catalogDialog.add(scrollPane, BorderLayout.CENTER);
        catalogDialog.add(buttonPanel, BorderLayout.SOUTH);
        
        catalogList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    CatalogItem selected = catalogList.getSelectedValue();
                    if (selected != null) {
                        JOptionPane.showMessageDialog(catalogDialog,
                            "ID: " + selected.id + "\n" +
                            "Name: " + selected.name + "\n" +
                            "Description: " + selected.description + "\n" +
                            "Category: " + selected.category,
                            "Item Details", JOptionPane.INFORMATION_MESSAGE);
                    }
                }
            }
        });
        
        catalogDialog.setVisible(true);
    }

    public void show() {
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Lab2().show());
    }
}