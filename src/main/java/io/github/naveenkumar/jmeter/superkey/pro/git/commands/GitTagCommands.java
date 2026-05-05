package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git tag commands.
 * 
 * Supported commands:
 * - tag: List all tags
 * - tag <name>: Create lightweight tag
 * - tag -a <name> -m "message": Create annotated tag
 * - tag -d <name>: Delete tag
 * 
 * Requirements: 15.1-15.8
 */
public class GitTagCommands extends GitCommandExecutorBase {
    
    public GitTagCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.TAG ||
               type == GitCommandType.TAG_DELETE;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case TAG:
                return executeTag(git, command);
            case TAG_DELETE:
                return executeTagDelete(git, command);
            default:
                throw new GitException("Unsupported tag command: " + command.getType());
        }
    }
    
    /**
     * Execute git tag command.
     * 
     * Manages tags in the repository:
     * - git tag: list all tags
     * - git tag <name>: create lightweight tag
     * - git tag -a <name> -m "message": create annotated tag
     * 
     * Requirements: 15.1, 15.2, 15.3, 15.5, 15.7
     */
    private String executeTag(Git git, GitCommand command) throws Exception {
        String tagName = command.getArgument("name");
        String message = command.getArgument("message");
        boolean annotated = command.hasFlag("annotated");
        
        try {
            if (tagName == null || tagName.trim().isEmpty()) {
                // List all tags
                var tags = git.tagList().call();
                
                if (tags.isEmpty()) {
                    return "No tags found";
                }
                
                StringBuilder result = new StringBuilder();
                for (var tag : tags) {
                    String name = tag.getName();
                    // Remove refs/tags/ prefix
                    if (name.startsWith("refs/tags/")) {
                        name = name.substring("refs/tags/".length());
                    }
                    result.append(name).append("\n");
                }
                
                return result.toString().trim();
            } else {
                // Create tag
                tagName = tagName.trim();
                
                // Check if tag already exists
                var existingTags = git.tagList().call();
                for (var tag : existingTags) {
                    String name = tag.getName();
                    if (name.startsWith("refs/tags/")) {
                        name = name.substring("refs/tags/".length());
                    }
                    if (name.equals(tagName)) {
                        throw new GitException("tag '" + tagName + "' already exists");
                    }
                }
                
                var tagCmd = git.tag().setName(tagName);
                
                // Create annotated tag if -a flag is present
                if (annotated && message != null && !message.trim().isEmpty()) {
                    tagCmd.setAnnotated(true);
                    tagCmd.setMessage(message.trim());
                } else if (annotated) {
                    throw new GitException("Annotated tag requires a message. Use: git tag -a <name> -m \"message\"");
                }
                
                tagCmd.call();
                
                return "Created tag '" + tagName + "'";
            }
            
        } catch (org.eclipse.jgit.api.errors.RefAlreadyExistsException e) {
            throw new GitException("tag '" + tagName + "' already exists");
        } catch (org.eclipse.jgit.api.errors.InvalidTagNameException e) {
            throw new GitException("Invalid tag name: '" + tagName + "'");
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("Tag operation failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git tag -d command for deleting tags.
     * 
     * Requirements: 15.4, 15.6, 15.8
     */
    private String executeTagDelete(Git git, GitCommand command) throws Exception {
        String tagName = command.getArgument("name");
        
        if (tagName == null || tagName.trim().isEmpty()) {
            throw new GitException("Tag name is required for delete command");
        }
        
        tagName = tagName.trim();
        
        try {
            // Check if tag exists
            var existingTags = git.tagList().call();
            boolean tagExists = false;
            for (var tag : existingTags) {
                String name = tag.getName();
                if (name.startsWith("refs/tags/")) {
                    name = name.substring("refs/tags/".length());
                }
                if (name.equals(tagName)) {
                    tagExists = true;
                    break;
                }
            }
            
            if (!tagExists) {
                throw new GitException("tag '" + tagName + "' not found");
            }
            
            // Delete the tag
            git.tagDelete()
               .setTags(tagName)
               .call();
            
            return "Deleted tag '" + tagName + "'";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            if (e.getMessage() != null && e.getMessage().contains("not found")) {
                throw new GitException("tag '" + tagName + "' not found");
            }
            throw new GitException("Tag delete failed: " + e.getMessage());
        }
    }
}
