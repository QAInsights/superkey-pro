package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog for prompting user for Git credentials (username and password/token).
 * 
 * Displays a modal dialog with username and password fields for Git authentication.
 * Used when Git operations require credentials for remote repository access.
 * 
 * Requirements: 5.8, 7.5, 16.6
 */
public class GitCredentialsDialog extends JDialog {
    private static final Logger log = LoggerFactory.getLogger(GitCredentialsDialog.class);
    
    private JTextField usernameField;
    private JPasswordField passwordField;
    private boolean confirmed = false;
    
    /**
     * Create a new Git credentials dialog.
     */
    public GitCredentialsDialog() {
        super((Frame) null, "Git Authentication Required", true);
        log.debug("Creating Git credentials dialog");
        initComponents();
        setSize(450, 250);
        setLocationRelativeTo(null);
        setResizable(false);
    }
    
    /**
     * Initialize dialog components.
     */
    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        
        // Info label at top
        JLabel infoLabel = new JLabel("ℹ For GitHub, use a Personal Access Token");
        infoLabel.setForeground(new Color(99, 102, 241));
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        infoPanel.add(infoLabel);
        add(infoPanel, BorderLayout.NORTH);
        
        // Form panel with username and password fields
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        
        // Username label and field
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Username:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        usernameField = new JTextField(20);
        formPanel.add(usernameField, gbc);
        
        // Password label and field
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        formPanel.add(new JLabel("Password/Token:"), gbc);
        
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        passwordField = new JPasswordField(20);
        formPanel.add(passwordField, gbc);
        
        add(formPanel, BorderLayout.CENTER);
        
        // Button panel with Cancel and Authenticate buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        
        JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> {
            log.debug("User cancelled authentication");
            confirmed = false;
            dispose();
        });
        
        JButton authenticateButton = new JButton("Authenticate");
        authenticateButton.addActionListener(e -> {
            log.debug("User confirmed authentication");
            confirmed = true;
            dispose();
        });
        
        buttonPanel.add(cancelButton);
        buttonPanel.add(authenticateButton);
        add(buttonPanel, BorderLayout.SOUTH);
        
        // Add padding around the entire dialog
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Set default button (Enter key submits)
        getRootPane().setDefaultButton(authenticateButton);
        
        // ESC key cancels
        getRootPane().registerKeyboardAction(
            e -> {
                confirmed = false;
                dispose();
            },
            KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW
        );
    }
    
    /**
     * Check if user confirmed the dialog (clicked Authenticate).
     * 
     * @return true if user clicked Authenticate, false if cancelled
     */
    public boolean isConfirmed() {
        return confirmed;
    }
    
    /**
     * Get the entered username.
     * 
     * @return the username entered by the user
     */
    public String getUsername() {
        return usernameField.getText();
    }
    
    /**
     * Get the entered password/token.
     * 
     * @return the password/token entered by the user
     */
    public String getPassword() {
        return new String(passwordField.getPassword());
    }
}
