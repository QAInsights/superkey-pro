package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.apache.jmeter.gui.GuiPackage;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Git status bar component that displays repository information in JMeter's UI.
 * 
 * Shows:
 * - Current branch name
 * - Number of modified files
 * - Number of staged files
 * - Number of untracked files
 * 
 * Similar to VS Code's Git status bar.
 * 
 * Requirements: Pro feature for Git integration
 */
public class GitStatusBar extends JPanel {
    private static final Logger log = LoggerFactory.getLogger(GitStatusBar.class);
    private static GitStatusBar instance;
    
    private JLabel branchLabel;
    private JLabel changesLabel;
    private Timer updateTimer;
    private File currentRepoPath;
    
    private GitStatusBar() {
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 2));
        setBorder(BorderFactory.createEmptyBorder(2, 5, 2, 5));
        
        // Branch icon and label
        branchLabel = new JLabel("⎇ main");
        branchLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        branchLabel.setToolTipText("Current Git branch");
        
        // Changes label
        changesLabel = new JLabel("");
        changesLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        changesLabel.setToolTipText("Git changes");
        
        add(branchLabel);
        add(changesLabel);
        
        // Make clickable to open git status dialog
        branchLabel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        branchLabel.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                showGitStatus();
            }
        });
        
        // Start periodic updates (every 5 seconds)
        startPeriodicUpdates();
    }
    
    /**
     * Get singleton instance of the status bar.
     */
    public static synchronized GitStatusBar getInstance() {
        if (instance == null) {
            instance = new GitStatusBar();
        }
        return instance;
    }
    
    /**
     * Inject the status bar into JMeter's main frame.
     */
    public static void inject() {
        SwingUtilities.invokeLater(() -> {
            try {
                GuiPackage guiPackage = GuiPackage.getInstance();
                if (guiPackage == null) {
                    log.debug("GuiPackage not available yet");
                    return;
                }
                
                JFrame mainFrame = guiPackage.getMainFrame();
                if (mainFrame == null) {
                    log.debug("Main frame not available yet");
                    return;
                }
                
                // Check if status bar already exists
                Container contentPane = mainFrame.getContentPane();
                if (contentPane.getLayout() instanceof BorderLayout) {
                    Component south = ((BorderLayout) contentPane.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
                    if (south instanceof GitStatusBar) {
                        log.debug("Git status bar already injected");
                        return;
                    }
                }
                
                // Add status bar to bottom of main frame
                GitStatusBar statusBar = GitStatusBar.getInstance();
                contentPane.add(statusBar, BorderLayout.SOUTH);
                mainFrame.revalidate();
                mainFrame.repaint();
                
                log.info("Git status bar injected into JMeter UI");
                
                // Initial update
                statusBar.updateStatus();
                
            } catch (Exception e) {
                log.error("Failed to inject Git status bar", e);
            }
        });
    }
    
    /**
     * Start periodic status updates.
     */
    private void startPeriodicUpdates() {
        updateTimer = new Timer("GitStatusBar-Update-Timer", true);
        updateTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                updateStatus();
            }
        }, 2000, 5000); // Initial delay 2s, then every 5s
    }
    
    /**
     * Update the status bar with current Git information.
     */
    public void updateStatus() {
        SwingUtilities.invokeLater(() -> {
            try {
                // Check for unsaved changes first
                boolean hasUnsaved = GitAutoSaveHelper.hasUnsavedChanges();
                
                // Detect repository
                GitRepositoryDetector detector = new GitRepositoryDetector();
                File repoPath = detector.detectRepository();
                
                if (repoPath == null) {
                    // No repository found
                    branchLabel.setText("⎇ No Git");
                    branchLabel.setForeground(Color.GRAY);
                    changesLabel.setText("");
                    currentRepoPath = null;
                    setVisible(false);
                    return;
                }
                
                currentRepoPath = repoPath;
                setVisible(true);
                
                // Open repository and get status
                Repository repository = new FileRepositoryBuilder()
                    .setGitDir(new File(repoPath, ".git"))
                    .readEnvironment()
                    .findGitDir()
                    .build();
                
                Git git = new Git(repository);
                
                // Get branch name
                String branch = repository.getBranch();
                if (branch != null) {
                    // Add unsaved indicator to branch name if needed
                    String branchText = "⎇ " + branch;
                    if (hasUnsaved) {
                        branchText += " ●"; // Dot indicator for unsaved changes
                    }
                    branchLabel.setText(branchText);
                    branchLabel.setForeground(new Color(0, 122, 204)); // VS Code blue
                    
                    if (hasUnsaved) {
                        branchLabel.setToolTipText("Current Git branch (unsaved changes in test plan)");
                    } else {
                        branchLabel.setToolTipText("Current Git branch");
                    }
                } else {
                    branchLabel.setText("⎇ HEAD");
                    branchLabel.setForeground(Color.ORANGE);
                }
                
                // Get status
                Status status = git.status().call();
                
                int modified = status.getModified().size() + status.getChanged().size();
                int staged = status.getAdded().size();
                int untracked = status.getUntracked().size();
                int deleted = status.getMissing().size() + status.getRemoved().size();
                
                // Build changes text
                StringBuilder changes = new StringBuilder();
                if (modified > 0) {
                    changes.append("✎ ").append(modified).append(" ");
                }
                if (staged > 0) {
                    changes.append("✓ ").append(staged).append(" ");
                }
                if (untracked > 0) {
                    changes.append("+ ").append(untracked).append(" ");
                }
                if (deleted > 0) {
                    changes.append("✗ ").append(deleted).append(" ");
                }
                
                if (changes.length() > 0) {
                    changesLabel.setText(changes.toString().trim());
                    changesLabel.setForeground(new Color(255, 140, 0)); // Orange for changes
                } else {
                    changesLabel.setText("✓ Clean");
                    changesLabel.setForeground(new Color(34, 139, 34)); // Green
                }
                
                git.close();
                repository.close();
                
            } catch (Exception e) {
                log.debug("Failed to update Git status: {}", e.getMessage());
                branchLabel.setText("⎇ Error");
                branchLabel.setForeground(Color.RED);
                changesLabel.setText("");
            }
        });
    }
    
    /**
     * Show git status dialog when user clicks on the status bar.
     */
    private void showGitStatus() {
        if (currentRepoPath == null) {
            return;
        }
        
        try {
            GitCommandExecutor executor = new GitCommandExecutor();
            GitCommand statusCommand = new GitCommand(GitCommandType.STATUS);
            
            String result = executor.execute(statusCommand, currentRepoPath);
            
            GitResultDialog dialog = new GitResultDialog();
            dialog.showSuccess(result);
            
        } catch (GitException e) {
            GitResultDialog dialog = new GitResultDialog();
            dialog.showError(e.getUserFriendlyMessage());
        }
    }
    
    /**
     * Stop periodic updates and cleanup.
     */
    public void dispose() {
        if (updateTimer != null) {
            updateTimer.cancel();
            updateTimer = null;
        }
    }
}
