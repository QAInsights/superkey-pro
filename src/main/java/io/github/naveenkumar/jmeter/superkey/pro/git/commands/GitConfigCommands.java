package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git configuration and utility commands.
 * 
 * Supported commands:
 * - config: View and set Git configuration
 * - ls-files: List tracked files
 * 
 * Requirements: 19.1-19.7, 22.1-22.3
 */
public class GitConfigCommands extends GitCommandExecutorBase {
    
    public GitConfigCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.CONFIG ||
               type == GitCommandType.LS_FILES;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case CONFIG:
                return executeConfig(git, command);
            case LS_FILES:
                return executeLsFiles(git);
            default:
                throw new GitException("Unsupported config command: " + command.getType());
        }
    }
    
    /**
     * Execute git config command.
     * 
     * Views and sets Git configuration:
     * - git config --list: list all config
     * - git config <key>: read config value
     * - git config <key> <value>: set config value
     * 
     * Requirements: 19.1, 19.2, 19.3, 19.4, 19.5, 19.6, 19.7
     */
    private String executeConfig(Git git, GitCommand command) throws Exception {
        boolean list = command.hasFlag("list");
        String key = command.getArgument("key");
        String value = command.getArgument("value");
        
        try {
            var config = git.getRepository().getConfig();
            
            if (list) {
                // List all configuration
                StringBuilder result = new StringBuilder();
                
                for (String section : config.getSections()) {
                    for (String subsection : config.getSubsections(section)) {
                        for (String name : config.getNames(section, subsection)) {
                            String configValue = config.getString(section, subsection, name);
                            result.append(section).append(".").append(subsection)
                                  .append(".").append(name).append("=")
                                  .append(configValue).append("\n");
                        }
                    }
                    
                    // Also get names without subsection
                    for (String name : config.getNames(section)) {
                        String configValue = config.getString(section, null, name);
                        if (configValue != null) {
                            result.append(section).append(".").append(name)
                                  .append("=").append(configValue).append("\n");
                        }
                    }
                }
                
                if (result.length() == 0) {
                    return "No configuration found";
                }
                
                return result.toString().trim();
                
            } else if (key != null && !key.trim().isEmpty()) {
                key = key.trim();
                
                if (value != null && !value.trim().isEmpty()) {
                    // Set configuration value
                    value = value.trim();
                    
                    // Parse key into section and name
                    String[] parts = key.split("\\.", 2);
                    if (parts.length != 2) {
                        throw new GitException("Invalid config key format. Use: section.name");
                    }
                    
                    String section = parts[0];
                    String name = parts[1];
                    
                    config.setString(section, null, name, value);
                    config.save();
                    
                    return "Configuration updated: " + key + " = " + value;
                    
                } else {
                    // Read configuration value
                    String[] parts = key.split("\\.", 2);
                    if (parts.length != 2) {
                        throw new GitException("Invalid config key format. Use: section.name");
                    }
                    
                    String section = parts[0];
                    String name = parts[1];
                    
                    String configValue = config.getString(section, null, name);
                    
                    if (configValue == null) {
                        return "Configuration key not found";
                    }
                    
                    return configValue;
                }
            } else {
                throw new GitException("Config command requires --list flag or a key");
            }
            
        } catch (Exception e) {
            if (e instanceof GitException) {
                throw e;
            }
            throw new GitException("Config operation failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git ls-files command.
     * 
     * Lists all tracked files in the repository.
     * 
     * Requirements: 22.1, 22.2, 22.3
     */
    private String executeLsFiles(Git git) throws Exception {
        try {
            var repository = git.getRepository();
            var headId = repository.resolve("HEAD^{tree}");
            
            if (headId == null) {
                return "No tracked files";
            }
            
            StringBuilder result = new StringBuilder();
            int fileCount = 0;
            
            // Walk the tree and list all files
            try (var treeWalk = new org.eclipse.jgit.treewalk.TreeWalk(repository)) {
                treeWalk.addTree(headId);
                treeWalk.setRecursive(true);
                
                while (treeWalk.next()) {
                    result.append(treeWalk.getPathString()).append("\n");
                    fileCount++;
                }
            }
            
            if (fileCount == 0) {
                return "No tracked files";
            }
            
            return result.toString().trim();
            
        } catch (org.eclipse.jgit.errors.MissingObjectException e) {
            return "No tracked files";
        } catch (Exception e) {
            throw new GitException("Ls-files failed: " + e.getMessage());
        }
    }
}
