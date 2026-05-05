package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.apache.jmeter.gui.GuiPackage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;

/**
 * Detects Git repositories by traversing parent directories from the JMeter test plan location.
 * 
 * This class implements the repository detection logic for Git command execution in SuperKey.
 * It searches for a .git directory starting from the current JMeter test plan's directory,
 * falling back to the working directory if no test plan is open, and traversing up the
 * directory tree until a repository is found or the file system root is reached.
 * 
 * Detection algorithm:
 * 1. Determine starting directory:
 *    - If JMeter test plan is open, use its parent directory
 *    - Otherwise, use current working directory (user.dir)
 * 2. Search for .git directory:
 *    - Check if current directory contains .git folder
 *    - If not found, move to parent directory
 *    - Repeat until .git is found or root is reached
 * 3. Return repository root or null if not found
 * 
 * Example usage:
 * <pre>
 * GitRepositoryDetector detector = new GitRepositoryDetector();
 * File repoRoot = detector.detectRepository();
 * if (repoRoot != null) {
 *     System.out.println("Found repository at: " + repoRoot.getAbsolutePath());
 * } else {
 *     System.out.println("No Git repository found");
 * }
 * </pre>
 * 
 * Requirements: 2.1, 2.2, 2.3, 2.4, 2.5
 */
public class GitRepositoryDetector {
    private static final Logger log = LoggerFactory.getLogger(GitRepositoryDetector.class);
    
    /**
     * Detect Git repository starting from JMeter test plan directory.
     * 
     * This method implements the complete repository detection algorithm:
     * 1. Determines the starting directory (test plan location or working directory)
     * 2. Traverses parent directories looking for .git folder
     * 3. Returns the repository root directory or null if not found
     * 
     * The method is deterministic - given the same JMeter state and file system,
     * it will always return the same result.
     * 
     * @return Repository root directory (containing .git folder) or null if not found
     * 
     * Requirements: 2.1, 2.3, 2.5
     */
    public File detectRepository() {
        File startDir = getStartDirectory();
        if (startDir == null) {
            log.debug("No start directory found, using current working directory");
            startDir = new File(System.getProperty("user.dir"));
        }
        
        log.debug("Starting repository detection from: {}", startDir.getAbsolutePath());
        return findGitRepository(startDir);
    }
    
    /**
     * Get the starting directory for repository search.
     * 
     * This method determines where to begin searching for a Git repository:
     * 1. First priority: JMeter test plan file location (if a test plan is open)
     * 2. Fallback: Current working directory
     * 
     * The method safely handles cases where:
     * - No GUI is available (headless mode)
     * - No test plan is open
     * - Test plan file path is not set
     * 
     * @return Starting directory for repository search, or null if JMeter test plan location unavailable
     * 
     * Requirements: 2.1, 2.2
     */
    private File getStartDirectory() {
        try {
            GuiPackage guiPackage = GuiPackage.getInstance();
            if (guiPackage != null) {
                String testPlanFile = guiPackage.getTestPlanFile();
                if (testPlanFile != null && !testPlanFile.isEmpty()) {
                    File file = new File(testPlanFile);
                    File parentDir = file.getParentFile();
                    if (parentDir != null && parentDir.exists()) {
                        log.debug("Using test plan directory: {}", parentDir.getAbsolutePath());
                        return parentDir;
                    }
                }
            }
        } catch (Exception e) {
            log.debug("Could not determine test plan directory: {}", e.getMessage());
        }
        return null;
    }
    
    /**
     * Recursively search for .git directory in parent directories.
     * 
     * This method implements the directory traversal algorithm:
     * 1. Check if current directory contains .git folder
     * 2. If found, return current directory as repository root
     * 3. If not found, move to parent directory
     * 4. Repeat until .git is found or root is reached (parent is null)
     * 
     * The .git folder must be a directory (not a file) to be considered valid.
     * 
     * @param directory Starting directory for search
     * @return Repository root directory or null if .git not found
     * 
     * Requirements: 2.3, 2.4
     */
    private File findGitRepository(File directory) {
        File current = directory;
        while (current != null) {
            File gitDir = new File(current, ".git");
            if (gitDir.exists() && gitDir.isDirectory()) {
                log.debug("Found Git repository at: {}", current.getAbsolutePath());
                return current;
            }
            current = current.getParentFile();
        }
        
        log.debug("No Git repository found in directory tree starting from: {}", 
                  directory.getAbsolutePath());
        return null;
    }
}
