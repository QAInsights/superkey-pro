package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog for showing progress during long-running Git operations.
 * 
 * Displays an indeterminate progress bar and status message while Git commands
 * are executing. Allows user to cancel the operation.
 * 
 * Requirements: 28.2, 28.4
 */
public class GitProgressDialog extends JDialog {
    private static final Logger log = LoggerFactory.getLogger(GitProgressDialog.class);
    
    private JProgressBar progressBar;
    private JLabel statusLabel;
    private JButton cancelButton;
    private volatile boolean cancelled = false;
    
    /**
     * Create a new Git progress dialog.
     * 
     * @param parent the parent frame (can be null)
     * @param operation the operation name to display (e.g., "Pushing to remote repository")
     */
    public GitProgressDialog(Frame parent, String operation) {
        super(parent, "Executing Git Command...", true);
        log.debug("Creating progress dialog for operation: {}", operation);
        initComponents(operation);
        setSize(400, 150);
        setLocationRelativeTo(parent);
        setResizable(false);
    }
    
    /**
     * Initialize dialog components.
     * 
     * @param operation the operation name to display
     */
    private void initComponents(String operation) {
        setLayout(new BorderLayout(10, 10));
        
        // Status label with spinning icon
        statusLabel = new JLabel("⟳ " + operation + "...");
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        add(statusLabel, BorderLayout.NORTH);
        
        // Indeterminate progress bar
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        add(progressBar, BorderLayout.CENTER);
        
        // Cancel button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> {
            log.debug("User cancelled Git operation");
            cancelled = true;
            dispose();
        });
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);
        
        // Add padding around the entire dialog
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // ESC key cancels
        getRootPane().registerKeyboardAction(
            e -> {
                cancelled = true;
                dispose();
            },
            KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
        
        // Prevent closing via window close button (must use Cancel button)
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
    }
    
    /**
     * Check if user cancelled the operation.
     * 
     * @return true if user clicked Cancel, false otherwise
     */
    public boolean isCancelled() {
        return cancelled;
    }
    
    /**
     * Update the status message displayed in the dialog.
     * Thread-safe - can be called from any thread.
     * 
     * @param status the new status message to display
     */
    public void updateStatus(String status) {
        log.debug("Updating progress status: {}", status);
        SwingUtilities.invokeLater(() -> statusLabel.setText("⟳ " + status + "..."));
    }
}
