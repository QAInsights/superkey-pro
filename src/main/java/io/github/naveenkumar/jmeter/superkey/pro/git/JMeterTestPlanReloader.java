package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.apache.jmeter.gui.GuiPackage;
import org.apache.jmeter.gui.tree.JMeterTreeModel;
import org.apache.jmeter.gui.tree.JMeterTreeNode;
import org.apache.jmeter.save.SaveService;
import org.apache.jorphan.collections.HashTree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.TreePath;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles silent reloading of JMeter test plans from disk.
 * 
 * This class is responsible for reloading the current test plan file after
 * Git operations (like checkout/switch) that modify the file on disk.
 * 
 * Key features:
 * - Silent reload without file chooser dialogs
 * - Preserves expanded/collapsed tree state
 * - Preserves selected node
 * - Safety checks for running tests
 * - Asynchronous EDT execution
 * 
 * Requirements: Bugfix for git-command-support feature
 */
public class JMeterTestPlanReloader {
    private static final Logger log = LoggerFactory.getLogger(JMeterTestPlanReloader.class);
    
    /**
     * Reloads the current test plan from disk silently without any dialogs.
     * Preserves the expanded/collapsed state of the tree view.
     * 
     * This method:
     * 1. Validates that GUI mode is active and a test plan is loaded
     * 2. Checks if a test is currently running (skips reload if so)
     * 3. Saves the current tree state (expanded nodes, selection)
     * 4. Loads the test plan from disk
     * 5. Clears and replaces the tree in the GUI
     * 6. Restores the saved tree state
     * 
     * The reload happens asynchronously on the EDT to avoid blocking.
     * If any errors occur, they are logged but do not throw exceptions.
     */
    public void reloadTestPlan() {
        try {
            GuiPackage guiPackage = GuiPackage.getInstance();
            if (guiPackage == null) {
                log.debug("No GuiPackage instance - not in GUI mode, skipping reload");
                return;
            }
            
            String filePath = guiPackage.getTestPlanFile();
            if (filePath == null || filePath.isEmpty()) {
                log.debug("No test plan file loaded, skipping reload");
                return;
            }
            
            File file = new File(filePath);
            if (!file.exists()) {
                log.warn("Test plan file does not exist: {}, skipping reload", filePath);
                return;
            }
            
            // Check if test plan has unsaved changes
            if (guiPackage.isDirty()) {
                log.warn("Test plan has unsaved changes - skipping auto-reload to prevent data loss. Please save or discard changes first.");
                return;
            }
            
            log.info("Silently reloading test plan from: {}", filePath);
            
            // Pre-flight check: if a test is currently running, FileServer will have open
            // files.
            // clearTestPlan() will crash if files are open, wiping the UI without
            // reloading.
            // We safely test this by attempting to set the base dir to its current value.
            try {
                String currentBase = org.apache.jmeter.services.FileServer.getFileServer().getBaseDir();
                org.apache.jmeter.services.FileServer.getFileServer().setBasedir(currentBase);
            } catch (IllegalStateException ex) {
                log.info("Skipping auto-reload because a test is actively running (FileServer has open files).");
                return;
            }
            
            // Schedule the reload on the EDT - do ALL work there including file loading
            // to avoid blocking the background Git thread
            SwingUtilities.invokeLater(() -> {
                try {
                    log.debug("Starting test plan reload on EDT");
                    
                    // Load the tree from the file (on EDT)
                    HashTree tree = SaveService.loadTree(file);
                    log.debug("Test plan tree loaded from disk");
                    
                    JTree jTree = guiPackage.getTreeListener().getJTree();
                    
                    // Save expanded paths before reload
                    List<TreePath> expandedPaths = new ArrayList<>();
                    int rowCount = jTree.getRowCount();
                    for (int i = 0; i < rowCount; i++) {
                        TreePath path = jTree.getPathForRow(i);
                        if (jTree.isExpanded(path)) {
                            expandedPaths.add(path);
                        }
                    }
                    
                    // Save the selected path
                    TreePath selectedPath = jTree.getSelectionPath();
                    String selectedNodeName = null;
                    if (selectedPath != null) {
                        Object lastComponent = selectedPath.getLastPathComponent();
                        if (lastComponent instanceof JMeterTreeNode) {
                            selectedNodeName = ((JMeterTreeNode) lastComponent).getName();
                        }
                    }
                    
                    // Save expanded node names (path of names from root to node)
                    List<List<String>> expandedNodePaths = new ArrayList<>();
                    for (TreePath path : expandedPaths) {
                        List<String> nodeNames = new ArrayList<>();
                        for (Object component : path.getPath()) {
                            if (component instanceof JMeterTreeNode) {
                                nodeNames.add(((JMeterTreeNode) component).getName());
                            }
                        }
                        expandedNodePaths.add(nodeNames);
                    }
                    
                    log.debug("Clearing existing test plan");
                    // Clear the existing test plan from the model to prevent appending duplicates
                    guiPackage.clearTestPlan();
                    
                    log.debug("Adding reloaded tree to GUI");
                    // Add the reloaded tree to the cleared model
                    guiPackage.addSubTree(tree);
                    
                    // Restore the file path, as clearTestPlan() sets it to null
                    guiPackage.setTestPlanFile(filePath);
                    
                    // Mark as not dirty since we just loaded from disk
                    guiPackage.setDirty(false);
                    
                    JMeterTreeModel newTreeModel = guiPackage.getTreeModel();
                    JMeterTreeNode root = (JMeterTreeNode) newTreeModel.getRoot();
                    newTreeModel.nodeStructureChanged(root);
                    
                    log.debug("Restoring tree state");
                    // Restore expanded paths by matching node names
                    for (List<String> nodeNames : expandedNodePaths) {
                        restoreExpandedPath(jTree, newTreeModel, nodeNames);
                    }
                    
                    // Restore selection
                    if (selectedNodeName != null) {
                        restoreSelection(jTree, newTreeModel, selectedNodeName);
                    }
                    
                    // Force complete UI refresh
                    jTree.updateUI();
                    guiPackage.getMainFrame().repaint();
                    guiPackage.getMainFrame().revalidate();
                    
                    log.info("Test plan silently reloaded with tree state preserved");
                } catch (Exception e) {
                    log.error("Failed to update tree after reload", e);
                }
            });
            
        } catch (Exception e) {
            log.error("Failed to reload test plan", e);
        }
    }
    
    /**
     * Restores an expanded path in the tree by matching node names.
     * 
     * @param jTree The JTree to restore the path in
     * @param treeModel The tree model
     * @param nodeNames List of node names from root to the node to expand
     */
    private void restoreExpandedPath(JTree jTree, JMeterTreeModel treeModel, List<String> nodeNames) {
        if (nodeNames.isEmpty()) {
            return;
        }
        
        JMeterTreeNode currentNode = (JMeterTreeNode) treeModel.getRoot();
        List<Object> pathComponents = new ArrayList<>();
        pathComponents.add(currentNode);
        
        // Skip the root name and traverse the tree
        for (int i = 1; i < nodeNames.size(); i++) {
            String targetName = nodeNames.get(i);
            boolean found = false;
            
            for (int j = 0; j < currentNode.getChildCount(); j++) {
                JMeterTreeNode child = (JMeterTreeNode) currentNode.getChildAt(j);
                if (child.getName().equals(targetName)) {
                    currentNode = child;
                    pathComponents.add(currentNode);
                    found = true;
                    break;
                }
            }
            
            if (!found) {
                // Node not found in new tree, stop traversing
                return;
            }
        }
        
        // Expand the path
        TreePath path = new TreePath(pathComponents.toArray());
        jTree.expandPath(path);
    }
    
    /**
     * Restores the selection in the tree by finding a node with the given name.
     * 
     * @param jTree The JTree to restore selection in
     * @param treeModel The tree model
     * @param nodeName The name of the node to select
     */
    private void restoreSelection(JTree jTree, JMeterTreeModel treeModel, String nodeName) {
        JMeterTreeNode root = (JMeterTreeNode) treeModel.getRoot();
        JMeterTreeNode targetNode = findNodeByName(root, nodeName);
        
        if (targetNode != null) {
            TreePath path = new TreePath(treeModel.getPathToRoot(targetNode));
            jTree.setSelectionPath(path);
            jTree.scrollPathToVisible(path);
        }
    }
    
    /**
     * Recursively searches for a node with the given name.
     * 
     * @param node The node to start searching from
     * @param name The name to search for
     * @return The found node, or null if not found
     */
    private JMeterTreeNode findNodeByName(JMeterTreeNode node, String name) {
        if (node.getName().equals(name)) {
            return node;
        }
        
        for (int i = 0; i < node.getChildCount(); i++) {
            JMeterTreeNode child = (JMeterTreeNode) node.getChildAt(i);
            JMeterTreeNode result = findNodeByName(child, name);
            if (result != null) {
                return result;
            }
        }
        
        return null;
    }
}
