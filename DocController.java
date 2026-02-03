// DocController.java
import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.text.*;

public class DocController {

    private DocModel model;
    private DocView view;
    private Timer saveTimer;
    private Timer flashTimer;

    public DocController(DocModel model, DocView view) {
        this.model = model;
        this.view = view;

        JToolBar toolbar = createToolbar();
        JPanel rightPanel = new JPanel(); // you can add extra stuff if needed
        view.buildUI(toolbar, rightPanel);

        initTimers();
        attachListeners();
    }

    private void initTimers() {
        JLabel savedLabel = view.getSavedLabel();
        saveTimer = new Timer(30000, e -> flashSaved());
        flashTimer = new Timer(2000, e -> {
            savedLabel.setVisible(false);
            flashTimer.stop();
        });
        saveTimer.start();
    }

    private void flashSaved() {
        JLabel savedLabel = view.getSavedLabel();
        savedLabel.setVisible(true);
        if (flashTimer.isRunning()) flashTimer.restart();
        else flashTimer.start();
    }

    private JToolBar createToolbar() {
        JToolBar toolbar = new JToolBar();

        JButton viewBtn = new JButton("View");
        viewBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Bold));

        JButton sizeBtn = new JButton("Size");
        sizeBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Italic));

        JButton fontBtn = new JButton("Font");
        fontBtn.addActionListener(e -> toggleStyle(StyleConstants.CharacterConstants.Underline));

        JButton catalogBtn = new JButton("Catalog Manager");
        catalogBtn.addActionListener(e -> openCatalogManager());

        toolbar.add(viewBtn);
        toolbar.add(sizeBtn);
        toolbar.add(fontBtn);
        toolbar.addSeparator();
        toolbar.add(catalogBtn);
        return toolbar;
    }

    private void toggleStyle(Object attr) {
        JTextPane editor = view.getEditorPane();
        StyledDocument doc = editor.getStyledDocument();
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start == end) return;

        AttributeSet input = editor.getInputAttributes();
        SimpleAttributeSet attrs = new SimpleAttributeSet();

        StyleConstants.setBold(attrs, StyleConstants.isBold(input));
        StyleConstants.setItalic(attrs, StyleConstants.isItalic(input));
        StyleConstants.setUnderline(attrs, StyleConstants.isUnderline(input));

        if (attr == StyleConstants.CharacterConstants.Bold) {
            StyleConstants.setBold(attrs, !StyleConstants.isBold(input));
        } else if (attr == StyleConstants.CharacterConstants.Italic) {
            StyleConstants.setItalic(attrs, !StyleConstants.isItalic(input));
        } else if (attr == StyleConstants.CharacterConstants.Underline) {
            StyleConstants.setUnderline(attrs, !StyleConstants.isUnderline(input));
        }
        doc.setCharacterAttributes(start, end - start, attrs, false);
    }

    private void attachListeners() {
        // Comments: double-click to jump
        view.getCommentsList().addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    DocModel.Comment c = view.getCommentsList().getSelectedValue();
                    if (c != null) {
                        JTextPane editor = view.getEditorPane();
                        editor.requestFocusInWindow();
                        editor.setCaretPosition(c.startOffset);
                        editor.select(c.startOffset, c.endOffset);
                    }
                }
            }
        });

        // Join doc
        view.getJoinButton().addActionListener(e -> {
            if (model.getCurrentUser() == null) {
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Please create an account and login first.",
                        "Account Required",
                        JOptionPane.WARNING_MESSAGE);
                showLoginDialog();
                return;
            }
            String docId = view.getDocField().getText().trim();
            if (docId.isEmpty()) {
                JOptionPane.showMessageDialog(view.getFrame(), "Enter a document/share code.");
            } else {
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Joined document: " + docId + " (POC only)");
            }
        });

        // Create doc
        view.getCreateDocButton().addActionListener(e -> {
            if (model.getCurrentUser() == null) {
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Please create an account and login first.",
                        "Account Required",
                        JOptionPane.WARNING_MESSAGE);
                showLoginDialog();
                return;
            }
            String name = JOptionPane.showInputDialog(view.getFrame(), "Enter document name:");
            if (name == null || name.trim().isEmpty()) return;
            try {
                model.createDocument(name);
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Document '" + name + "' created successfully!\nSaved to documents.csv");
                view.getDocField().setText(name.trim());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(view.getFrame(),
                        "Error creating document: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // Add comment button – we stored name earlier; you can look it up if you want,
        // or just re-create as in original code.
        // For brevity, here we just attach a generic key binding:
        view.getFrame().getRootPane().registerKeyboardAction(e -> onAddComment(),
                KeyStroke.getKeyStroke("ctrl SHIFT C"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    private void onAddComment() {
        if (model.getCurrentUser() == null) {
            JOptionPane.showMessageDialog(view.getFrame(), "Please login first to add comments.");
            return;
        }
        JTextPane editor = view.getEditorPane();
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start == end) {
            JOptionPane.showMessageDialog(view.getFrame(), "Select some text first.");
            return;
        }
        String text = JOptionPane.showInputDialog(view.getFrame(), "Enter your comment:");
        if (text == null || text.trim().isEmpty()) return;

        model.addComment(start, end, text);
        DocModel.Comment c = model.getComments().get(model.getComments().size() - 1);
        view.getCommentsModel().addElement(c);
        highlightRange(c.startOffset, c.endOffset, new Color(255, 243, 176));
    }

    private void highlightRange(int start, int end, Color color) {
        Highlighter highlighter = view.getEditorPane().getHighlighter();
        try {
            highlighter.addHighlight(start, end,
                    new DefaultHighlighter.DefaultHighlightPainter(color));
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    // ==== Login / account dialogs ====

    private void showLoginDialog() {
        JDialog loginDialog = new JDialog(view.getFrame(), "Login / Create Account", true);
        loginDialog.setSize(400, 300);
        loginDialog.setLocationRelativeTo(view.getFrame());
        loginDialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);

        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.EAST;
        panel.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextField usernameField = new JTextField(15);
        panel.add(usernameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.anchor = GridBagConstraints.EAST; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JPasswordField passwordField = new JPasswordField(15);
        panel.add(passwordField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.anchor = GridBagConstraints.EAST; gbc.fill = GridBagConstraints.NONE;
        panel.add(new JLabel("Email:"), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
        JTextField emailField = new JTextField(15);
        panel.add(emailField, gbc);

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
            if (model.login(username, password)) {
                loginDialog.dispose();
                JOptionPane.showMessageDialog(view.getFrame(), "Welcome back, " + username + "!");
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
            if (!model.createAccount(username, password, email)) {
                JOptionPane.showMessageDialog(loginDialog, "Username already exists.");
                return;
            }
            loginDialog.dispose();
            JOptionPane.showMessageDialog(view.getFrame(), "Account created. Welcome, " + username);
        });

        exitBtn.addActionListener(e -> System.exit(0));

        loginDialog.add(panel);
        loginDialog.setVisible(true);
    }

    // ==== Catalog dialog (uses model, updates view only) ====

    private void openCatalogManager() {
        model.loadCatalogFromCSV();
        JDialog catalogDialog = new JDialog(view.getFrame(), "Catalog Management System", false);
        catalogDialog.setSize(800, 500);
        catalogDialog.setLocationRelativeTo(view.getFrame());

        DefaultListModel<DocModel.CatalogItem> catalogModel = new DefaultListModel<>();
        for (DocModel.CatalogItem item : model.getCatalogItems()) {
            catalogModel.addElement(item);
        }
        JList<DocModel.CatalogItem> catalogList = new JList<>(catalogModel);
        catalogList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(catalogList);

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton viewBtn = new JButton("View Details");
        JButton addBtn = new JButton("Add Item");
        JButton editBtn = new JButton("Edit Item");
        JButton deleteBtn = new JButton("Delete Item");
        JButton refreshBtn = new JButton("Refresh from CSV");

        viewBtn.addActionListener(e -> {
            DocModel.CatalogItem selected = catalogList.getSelectedValue();
            if (selected != null) {
                JOptionPane.showMessageDialog(catalogDialog,
                        "ID: " + selected.id + "\n" +
                        "Name: " + selected.name + "\n" +
                        "Description: " + selected.description + "\n" +
                        "Category: " + selected.category,
                        "Item Details",
                        JOptionPane.INFORMATION_MESSAGE);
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
            int option = JOptionPane.showConfirmDialog(
                    catalogDialog, message, "Add New Item", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String id = idField.getText().trim();
                String name = nameField.getText().trim();
                String desc = descField.getText().trim();
                String category = categoryField.getText().trim();
                if (id.isEmpty() || name.isEmpty() || desc.isEmpty() || category.isEmpty()) {
                    JOptionPane.showMessageDialog(catalogDialog, "All fields are required!");
                    return;
                }
                DocModel.CatalogItem newItem =
                        new DocModel.CatalogItem(id, name, desc, category);
                model.addCatalogItem(newItem);
                catalogModel.addElement(newItem);
                JOptionPane.showMessageDialog(catalogDialog, "Item added successfully!");
            }
        });

        editBtn.addActionListener(e -> {
            DocModel.CatalogItem selected = catalogList.getSelectedValue();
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
            int option = JOptionPane.showConfirmDialog(
                    catalogDialog, message, "Edit Item", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                selected.name = nameField.getText().trim();
                selected.description = descField.getText().trim();
                selected.category = categoryField.getText().trim();
                model.updateCatalogItem(selected);
                catalogList.repaint();
                JOptionPane.showMessageDialog(catalogDialog, "Item updated successfully!");
            }
        });

        deleteBtn.addActionListener(e -> {
            DocModel.CatalogItem selected = catalogList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(catalogDialog, "Please select an item first.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(
                    catalogDialog,
                    "Delete item: " + selected.name + "?",
                    "Confirm Delete",
                    JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                model.deleteCatalogItem(selected);
                catalogModel.removeElement(selected);
                JOptionPane.showMessageDialog(catalogDialog, "Item deleted successfully!");
            }
        });

        refreshBtn.addActionListener(e -> {
            model.loadCatalogFromCSV();
            catalogModel.clear();
            for (DocModel.CatalogItem item : model.getCatalogItems()) {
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
        catalogDialog.add(
                new JLabel("Catalog Items (Double-click to view, or use buttons below)", JLabel.CENTER),
                BorderLayout.NORTH);
        catalogDialog.add(scrollPane, BorderLayout.CENTER);
        catalogDialog.add(buttonPanel, BorderLayout.SOUTH);

        catalogList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) viewBtn.doClick();
            }
        });

        catalogDialog.setVisible(true);
    }

    public void show() { 
        showLoginDialog();
        view.show(); 
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            DocModel model = new DocModel();
            DocView view = new DocView();
            DocController controller = new DocController(model, view);
            controller.show();
        });
    }
}
