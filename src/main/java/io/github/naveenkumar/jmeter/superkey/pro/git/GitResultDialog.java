package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;

/**
 * Dialog for displaying Git command execution results.
 * 
 * Shows command output with visual indicators for success (green) or error (red).
 * Uses monospace font for preserving formatting of Git output.
 * 
 * Requirements: 23.1, 23.2, 23.3, 23.4, 23.5
 */
public class GitResultDialog {
    private static final Logger log = LoggerFactory.getLogger(GitResultDialog.class);
    
    /**
     * Show a success result dialog.
     * 
     * @param result The command output to display
     */
    public void showSuccess(String result) {
        log.debug("Showing success dialog with result length: {}", result != null ? result.length() : 0);
        showDialog(result, "Git Command Success", true);
    }
    
    /**
     * Show an error result dialog.
     * 
     * @param errorMessage The error message to display
     */
    public void showError(String errorMessage) {
        log.debug("Showing error dialog: {}", errorMessage);
        showDialog(errorMessage, "Git Command Error", false);
    }
    
    /**
     * Internal method to show the result dialog.
     * Auto-sizes based on content for compact display.
     */
    private void showDialog(String message, String title, boolean isSuccess) {
        SwingUtilities.invokeLater(() -> {
            JDialog dialog = new JDialog((Frame) null, title, true);
            dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            dialog.setResizable(true);
            
            // Main panel
            JPanel mainPanel = new JPanel(new BorderLayout(5, 5));
            mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            // Status indicator panel
            JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JLabel statusLabel = new JLabel(isSuccess ? "✓ Success" : "✗ Error");
            statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            statusLabel.setForeground(isSuccess ? new Color(34, 139, 34) : new Color(204, 0, 0));
            statusPanel.add(statusLabel);
            mainPanel.add(statusPanel, BorderLayout.NORTH);
            
            // Result text area with monospace font
            JTextArea textArea = new JTextArea(message);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            textArea.setEditable(false);
            textArea.setLineWrap(true);
            textArea.setWrapStyleWord(true);
            textArea.setCaretPosition(0);
            
            // Apply theme colors
            Color textBg = UIManager.getColor("TextArea.background");
            Color textFg = UIManager.getColor("TextArea.foreground");
            if (textBg != null) textArea.setBackground(textBg);
            if (textFg != null) textArea.setForeground(textFg);
            
            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            mainPanel.add(scrollPane, BorderLayout.CENTER);
            
            // Close button
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton closeButton = new JButton("Close");
            closeButton.addActionListener(e -> dialog.dispose());
            buttonPanel.add(closeButton);
            mainPanel.add(buttonPanel, BorderLayout.SOUTH);
            
            // Add keyboard navigation
            // ESC or Tab to close
            dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            
            dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_TAB, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
            );
            
            // Enter to close (when close button has focus)
            closeButton.addKeyListener(new java.awt.event.KeyAdapter() {
                @Override
                public void keyPressed(java.awt.event.KeyEvent e) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER) {
                        dialog.dispose();
                    }
                }
            });
            
            // Set close button as default button (Enter key activates it)
            dialog.getRootPane().setDefaultButton(closeButton);
            
            dialog.add(mainPanel);
            
            // Calculate smart size based on content - balanced sizing
            String[] lines = message.split("\n");
            int lineCount = lines.length;
            
            // Find longest line for width calculation
            int maxLineLength = 0;
            for (String line : lines) {
                maxLineLength = Math.max(maxLineLength, line.length());
            }
            
            // Smart width: based on longest line with comfortable reading space
            // ~8 pixels per character for monospace font size 12 + margins
            int contentWidth = Math.min(650, Math.max(400, maxLineLength * 8 + 80));
            
            // Smart height: based on line count with comfortable spacing
            // ~22 pixels per line + padding for status, button, and margins
            int contentHeight = Math.min(450, Math.max(180, lineCount * 22 + 120));
            
            // Set size and prevent maximization
            dialog.setSize(contentWidth, contentHeight);
            dialog.setPreferredSize(new Dimension(contentWidth, contentHeight));
            dialog.setMinimumSize(new Dimension(300, 150));
            dialog.setMaximumSize(new Dimension(800, 600));
            
            // Center on screen AFTER setting size
            dialog.setLocationRelativeTo(null);
            
            dialog.setVisible(true);
        });
    }
}
