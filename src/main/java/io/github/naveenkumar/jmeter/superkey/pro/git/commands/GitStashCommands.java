package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git stash commands.
 * 
 * Supported commands:
 * - stash: Save uncommitted changes
 * - stash pop: Apply and remove most recent stash
 * - stash apply: Apply most recent stash without removing
 * - stash list: List all stashes
 * - stash drop: Remove a stash
 * - stash clear: Remove all stashes
 * 
 * Requirements: 13.1-13.12
 */
public class GitStashCommands extends GitCommandExecutorBase {
    
    public GitStashCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.STASH ||
               type == GitCommandType.STASH_POP ||
               type == GitCommandType.STASH_APPLY ||
               type == GitCommandType.STASH_LIST ||
               type == GitCommandType.STASH_DROP ||
               type == GitCommandType.STASH_CLEAR;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case STASH:
                return executeStash(git, command);
            case STASH_POP:
                return executeStashPop(git, command);
            case STASH_APPLY:
                return executeStashApply(git, command);
            case STASH_LIST:
                return executeStashList(git, command);
            case STASH_DROP:
                return executeStashDrop(git, command);
            case STASH_CLEAR:
                return executeStashClear(git, command);
            default:
                throw new GitException("Unsupported stash command: " + command.getType());
        }
    }
    
    /**
     * Execute git stash command.
     * 
     * Saves all uncommitted changes to the stash and cleans the working directory.
     * 
     * Requirements: 13.1, 13.8, 13.11
     */
    private String executeStash(Git git, GitCommand command) throws Exception {
        try {
            // Check if there are changes to stash
            var status = git.status().call();
            
            boolean hasChanges = !status.getModified().isEmpty() || 
                                !status.getAdded().isEmpty() ||
                                !status.getChanged().isEmpty() ||
                                !status.getRemoved().isEmpty() ||
                                !status.getUntracked().isEmpty();
            
            if (!hasChanges) {
                return "No local changes to save";
            }
            
            // Create stash
            var stashRef = git.stashCreate().call();
            
            if (stashRef == null) {
                return "No local changes to save";
            }
            
            return "Saved working directory and index state";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("Stash failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git stash pop command.
     * 
     * Applies the most recent stash and removes it from the stash list.
     * 
     * Requirements: 13.2, 13.9, 13.10, 13.12
     */
    private String executeStashPop(Git git, GitCommand command) throws Exception {
        try {
            // Check if there are any stashes
            var stashes = git.stashList().call();
            
            if (stashes.isEmpty()) {
                throw new GitException("No stash entries found");
            }
            
            // Apply the most recent stash
            try {
                git.stashApply().call();
            } catch (org.eclipse.jgit.api.errors.StashApplyFailureException e) {
                // Check for conflicts
                var status = git.status().call();
                if (!status.getConflicting().isEmpty()) {
                    StringBuilder conflicts = new StringBuilder();
                    for (String file : status.getConflicting()) {
                        conflicts.append("\n  ").append(file);
                    }
                    throw new GitException("Stash apply resulted in conflicts in:" + conflicts.toString());
                }
                throw new GitException("Stash apply failed: " + e.getMessage());
            }
            
            // Drop the stash after successful apply
            git.stashDrop().call();
            
            return "Dropped stash@{0}";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            if (e.getMessage() != null && e.getMessage().contains("No stash")) {
                throw new GitException("No stash entries found");
            }
            throw new GitException("Stash pop failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git stash apply command.
     * 
     * Applies the most recent stash without removing it from the stash list.
     * 
     * Requirements: 13.3, 13.9, 13.10
     */
    private String executeStashApply(Git git, GitCommand command) throws Exception {
        try {
            // Check if there are any stashes
            var stashes = git.stashList().call();
            
            if (stashes.isEmpty()) {
                throw new GitException("No stash entries found");
            }
            
            // Apply the most recent stash
            try {
                git.stashApply().call();
            } catch (org.eclipse.jgit.api.errors.StashApplyFailureException e) {
                // Check for conflicts
                var status = git.status().call();
                if (!status.getConflicting().isEmpty()) {
                    StringBuilder conflicts = new StringBuilder();
                    for (String file : status.getConflicting()) {
                        conflicts.append("\n  ").append(file);
                    }
                    throw new GitException("Stash apply resulted in conflicts in:" + conflicts.toString());
                }
                throw new GitException("Stash apply failed: " + e.getMessage());
            }
            
            return "Applied stash@{0}";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            if (e.getMessage() != null && e.getMessage().contains("No stash")) {
                throw new GitException("No stash entries found");
            }
            throw new GitException("Stash apply failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git stash list command.
     * 
     * Lists all saved stashes with their descriptions and indices.
     * 
     * Requirements: 13.4
     */
    private String executeStashList(Git git, GitCommand command) throws Exception {
        try {
            var stashes = git.stashList().call();
            
            if (stashes.isEmpty()) {
                return "No stash entries found";
            }
            
            StringBuilder result = new StringBuilder();
            int index = 0;
            
            for (var stash : stashes) {
                result.append("stash@{").append(index).append("}: ");
                result.append(stash.getShortMessage());
                result.append("\n");
                index++;
            }
            
            return result.toString().trim();
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("Stash list failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git stash drop command.
     * 
     * Removes a stash from the stash list.
     * Supports:
     * - git stash drop: remove most recent stash
     * - git stash drop stash@{n}: remove specific stash
     * 
     * Requirements: 13.5, 13.6, 13.9
     */
    private String executeStashDrop(Git git, GitCommand command) throws Exception {
        try {
            // Check if there are any stashes
            var stashes = git.stashList().call();
            
            if (stashes.isEmpty()) {
                throw new GitException("No stash entries found");
            }
            
            // Check for specific stash index
            String stashRef = command.getArgument("stashRef");
            
            if (stashRef != null && !stashRef.trim().isEmpty()) {
                // Parse stash@{n} syntax
                stashRef = stashRef.trim();
                
                if (stashRef.matches("stash@\\{\\d+\\}")) {
                    // Extract index
                    int startIdx = stashRef.indexOf('{') + 1;
                    int endIdx = stashRef.indexOf('}');
                    int index = Integer.parseInt(stashRef.substring(startIdx, endIdx));
                    
                    // Check if index is valid
                    if (index < 0 || index >= stashes.size()) {
                        throw new GitException("stash@{" + index + "} not found");
                    }
                    
                    // Drop specific stash
                    git.stashDrop()
                       .setStashRef(index)
                       .call();
                    
                    return "Dropped stash@{" + index + "}";
                } else {
                    throw new GitException("Invalid stash reference: " + stashRef);
                }
            } else {
                // Drop most recent stash (stash@{0})
                git.stashDrop().call();
                
                return "Dropped stash@{0}";
            }
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            if (e.getMessage() != null && e.getMessage().contains("No stash")) {
                throw new GitException("No stash entries found");
            }
            throw new GitException("Stash drop failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git stash clear command.
     * 
     * Removes all stashes from the stash list.
     * 
     * Requirements: 13.7
     */
    private String executeStashClear(Git git, GitCommand command) throws Exception {
        try {
            // Check if there are any stashes
            var stashes = git.stashList().call();
            
            if (stashes.isEmpty()) {
                return "No stash entries to clear";
            }
            
            int count = stashes.size();
            
            // Drop all stashes
            // JGit doesn't have a direct stashClear() method, so we drop them one by one
            for (int i = count - 1; i >= 0; i--) {
                git.stashDrop()
                   .setStashRef(0)  // Always drop the first one as the list shrinks
                   .call();
            }
            
            return "Cleared " + count + " stash entries";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("Stash clear failed: " + e.getMessage());
        }
    }
}
