// DocView.java
import java.awt.*;
import javax.swing.*;

public class DocView {

    public static class CommentCellRenderer extends JLabel implements ListCellRenderer<DocModel.Comment> {
        public CommentCellRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getListCellRendererComponent(
                JList<? extends DocModel.Comment> list,
                DocModel.Comment value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {

            String display = value.author + ": " +
                    (value.text.length() > 30 ? value.text.substring(0, 30) + "..." : value.text);
            setText(display);
            setBackground(isSelected ? new Color(220, 235, 252) : Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
            return this;
        }
    }

    private final JFrame frame;
    private final JTextPane editorPane;
    private final DefaultListModel<DocModel.Comment> commentsModel;
    private final JList<DocModel.Comment> commentsList;
    private final JLabel savedLabel;
    private final JTextField docField;
    private final JButton joinButton;
    private final JButton createDocButton;

    public DocView() {
        frame = new JFrame("elgoog scod");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 600);
        frame.setLocationRelativeTo(null);

        editorPane = new JTextPane();
        editorPane.setFont(new Font("SansSerif", Font.PLAIN, 14));

        commentsModel = new DefaultListModel<>();
        commentsList = new JList<>(commentsModel);
        commentsList.setCellRenderer(new CommentCellRenderer());

        savedLabel = new JLabel("Saved");
        savedLabel.setForeground(Color.GREEN);
        savedLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        savedLabel.setVisible(false);

        docField = new JTextField("demo-doc-1", 20);
        joinButton = new JButton("Join document");
        createDocButton = new JButton("Create Document");
    }

    // Build top bar, editor, comments and return root component
    public void buildUI(JToolBar toolbar, JPanel topBarExtraRight) {
        JPanel topBar = createTopBar(topBarExtraRight);
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.85);

        JScrollPane editorScroll = new JScrollPane(editorPane);
        JPanel editorPanel = new JPanel(new BorderLayout());
        editorPanel.add(toolbar, BorderLayout.NORTH);
        editorPanel.add(editorScroll, BorderLayout.CENTER);

        JScrollPane commentsScroll = new JScrollPane(commentsList);
        commentsScroll.setPreferredSize(new Dimension(200, 0));
        JButton addCommentButton = new JButton("+ Comment");
        addCommentButton.setFont(new Font("SansSerif", Font.PLAIN, 10));

        JPanel commentsHeader = new JPanel(new BorderLayout());
        JLabel commentsLabel = new JLabel("Comments");
        commentsLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        commentsHeader.add(commentsLabel, BorderLayout.WEST);
        commentsHeader.add(addCommentButton, BorderLayout.EAST);

        JPanel commentsPanel = new JPanel(new BorderLayout());
        commentsPanel.add(commentsHeader, BorderLayout.NORTH);
        commentsPanel.add(commentsScroll, BorderLayout.CENTER);

        splitPane.setLeftComponent(editorPanel);
        splitPane.setRightComponent(commentsPanel);

        frame.setLayout(new BorderLayout());
        frame.add(topBar, BorderLayout.NORTH);
        frame.add(splitPane, BorderLayout.CENTER);

        // Expose button via client properties so controller can attach listeners
        addCommentButton.putClientProperty("name", "addCommentButton");
    }

    private JPanel createTopBar(JPanel rightPanel) {
        JPanel topBar = new JPanel(new BorderLayout());

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JLabel userLabel = new JLabel("Not logged in");
        userLabel.setName("userLabel"); // controller can find it

        JButton logoutBtn = new JButton("Logout");
        logoutBtn.setName("logoutButton");

        leftPanel.add(userLabel);
        leftPanel.add(logoutBtn);
        leftPanel.add(Box.createHorizontalStrut(20));
        leftPanel.add(new JLabel("Document / Share code:"));
        leftPanel.add(docField);
        leftPanel.add(joinButton);
        leftPanel.add(createDocButton);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        right.add(savedLabel);
        if (rightPanel != null) right.add(rightPanel);

        topBar.add(leftPanel, BorderLayout.WEST);
        topBar.add(right, BorderLayout.EAST);
        return topBar;
    }

    // === Getters for controller ===
    public JFrame getFrame() { return frame; }
    public JTextPane getEditorPane() { return editorPane; }
    public DefaultListModel<DocModel.Comment> getCommentsModel() { return commentsModel; }
    public JList<DocModel.Comment> getCommentsList() { return commentsList; }
    public JLabel getSavedLabel() { return savedLabel; }
    public JTextField getDocField() { return docField; }
    public JButton getJoinButton() { return joinButton; }
    public JButton getCreateDocButton() { return createDocButton; }

    public void show() { frame.setVisible(true); }
}
