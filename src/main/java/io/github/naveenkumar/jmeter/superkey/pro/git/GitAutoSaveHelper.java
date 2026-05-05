package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.apache.jmeter.gui.GuiPackage;
import org.apache.jmeter.gui.tree.JMeterTreeModel;
import org.apache.jmeter.save.SaveService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.*;
import java.io.File;
import java.io.FileOutputStream;

/**
 * Helper class to auto-save JMeter test plan before Git operations.
 * 
 * Prevents the common mistake of committing stale JMX files when users
 * forget to save their changes before running git commands.
 * 
 * This ensures that git add/commit operations always capture the current
 * state of the test plan as shown in the GUI.
 */
public class GitAutoSaveHelper {
    private static final Logger log = LoggerFactory.getLogger(GitAutoSaveHelper.class);
    
    /**
     * Check if auto-save is needed and perform it before git command.
     * 
     * Auto-save is triggered for commands that modify the repository:
     * - git add
     * - git commit
     * - git stash
     * 
     * @param command The git command about to be executed
     * @return true if ready to proceed (saved or no save needed), false if save failed
     */
    public static boolean autoSaveIfNeeded(GitCommand command) {
        if (command == null) {
            return true;
        }
        
        // Only auto-save for commands that modify the repository
        GitCommandType type = command.getType();
        if (type != GitCommandType.ADD && 
            type != GitCommandType.COMMIT && 
            type != GitCommandType.STASH) {
            return true; // No save needed for read-only commands
        }
        
        try {
            GuiPackage guiPackage = GuiPackage.getInstance();
            if (guiPackage == null) {
                log.debug("GuiPackage not available, skipping auto-save");
                return true;
            }
            
            String testPlanFile = guiPackage.getTestPlanFile();
            if (testPlanFile == null || testPlanFile.isEmpty()) {
                log.debug("No test plan file loaded, skipping auto-save");
                return true;
            }
            
            // Check if test plan has unsaved changes
            if (!guiPackage.isDirty()) {
                log.debug("Test plan has no unsaved changes, skipping auto-save");
                return true;
            }
            
            // Ask user for confirmation before auto-saving
            int result = JOptionPane.showConfirmDialog(
                guiPackage.getMainFrame(),
                "The test plan has unsaved changes.\n" +
                "Auto-save before running git " + type.toString().toLowerCase() + "?",
                "Auto-Save Test Plan",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
            );
            
            if (result == JOptionPane.CANCEL_OPTION) {
                log.info("User cancelled git operation");
                return false; // User cancelled
            }
            
            if (result == JOptionPane.NO_OPTION) {
                log.info("User chose to proceed without saving");
                return true; // User wants to proceed without saving
            }
            
            // User chose YES - perform auto-save
            log.info("Auto-saving test plan before git {}", type);
            return saveTestPlan(guiPackage, testPlanFile);
            
        } catch (Exception e) {
            log.error("Error during auto-save check", e);
            return true; // Proceed anyway to avoid blocking git operations
        }
    }
    
    /**
     * Save the current test plan to disk.
     * 
     * @param guiPackage The GUI package instance
     * @param testPlanFile The file path to save to
     * @return true if save succeeded, false otherwise
     */
    private static boolean saveTestPlan(GuiPackage guiPackage, String testPlanFile) {
        try {
            File file = new File(testPlanFile);
            
            // Get the tree model
            JMeterTreeModel treeModel = guiPackage.getTreeModel();
            if (treeModel == null) {
                log.error("Tree model is null, cannot save");
                return false;
            }
            
            // Save using JMeter's SaveService
            try (FileOutputStream fos = new FileOutputStream(file)) {
                SaveService.saveTree(treeModel.getTestPlan(), fos);
            }
            
            // Mark as not dirty
            guiPackage.setDirty(false);
            
            log.info("Test plan auto-saved successfully: {}", testPlanFile);
            
            // Show brief success message
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                    guiPackage.getMainFrame(),
                    "Test plan saved successfully",
                    "Auto-Save",
                    JOptionPane.INFORMATION_MESSAGE
                );
            });
            
            return true;
            
        } catch (Exception e) {
            log.error("Failed to auto-save test plan", e);
            
            // Show error to user
            SwingUtilities.invokeLater(() -> {
                JOptionPane.showMessageDialog(
                    guiPackage.getMainFrame(),
                    "Failed to save test plan: " + e.getMessage(),
                    "Auto-Save Error",
                    JOptionPane.ERROR_MESSAGE
                );
            });
            
            return false;
        }
    }
    
    /**
     * Check if the current test plan has unsaved changes.
     * 
     * @return true if there are unsaved changes, false otherwise
     */
    public static boolean hasUnsavedChanges() {
        try {
            GuiPackage guiPackage = GuiPackage.getInstance();
            if (guiPackage == null) {
                return false;
            }
            
            return guiPackage.isDirty();
            
        } catch (Exception e) {
            log.debug("Error checking for unsaved changes", e);
            return false;
        }
    }
}
