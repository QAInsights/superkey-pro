package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles JMeter-specific Git preset commands.
 * 
 * Supported commands:
 * - jmeter-init: Initialize repository with JMeter .gitignore
 * - jmeter-snapshot: Stage all .jmx files and create snapshot commit
 * - jmeter-tag-baseline: Create baseline tag with timestamp
 * 
 * Requirements: 21.1-21.6
 */
public class GitJMeterCommands extends GitCommandExecutorBase {
    
    public GitJMeterCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.JMETER_INIT ||
               type == GitCommandType.JMETER_SNAPSHOT ||
               type == GitCommandType.JMETER_TAG_BASELINE;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case JMETER_INIT:
                return executeJMeterInit(repoPath);
            case JMETER_SNAPSHOT:
                return executeJMeterSnapshot(git);
            case JMETER_TAG_BASELINE:
                return executeJMeterTagBaseline(git);
            default:
                throw new GitException("Unsupported JMeter command: " + command.getType());
        }
    }
    
    /**
     * Execute git jmeter-init command.
     * 
     * Initializes a Git repository with JMeter-specific .gitignore.
     * 
     * Requirements: 21.1, 21.4
     */
    private String executeJMeterInit(File repoPath) throws Exception {
        if (repoPath == null || !repoPath.exists()) {
            throw new GitException("Repository path does not exist: " + repoPath);
        }
        
        try {
            // Initialize repository
            Git git = Git.init()
                .setDirectory(repoPath)
                .setInitialBranch("main")
                .call();
            
            // Create .gitignore with JMeter-specific patterns
            File gitignoreFile = new File(repoPath, ".gitignore");
            String gitignoreContent = 
                "# JMeter\n" +
                "*.log\n" +
                "*.jtl\n" +
                "jmeter.log\n" +
                "*.csv\n" +
                "*.xml\n" +
                "!*.jmx\n" +
                "target/\n" +
                "results/\n";
            
            java.nio.file.Files.write(gitignoreFile.toPath(), 
                gitignoreContent.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            
            // Stage .gitignore
            git.add()
               .addFilepattern(".gitignore")
               .call();
            
            // Create initial commit
            git.commit()
               .setMessage("Initial commit: JMeter project setup")
               .call();
            
            git.close();
            
            return "Initialized JMeter Git repository with .gitignore";
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("JMeter init failed: " + e.getMessage());
        } catch (java.io.IOException e) {
            throw new GitException("Failed to create .gitignore: " + e.getMessage());
        }
    }
    
    /**
     * Execute git jmeter-snapshot command.
     * 
     * Stages all .jmx files and creates a snapshot commit.
     * 
     * Requirements: 21.2, 21.5
     */
    private String executeJMeterSnapshot(Git git) throws Exception {
        try {
            // Stage all .jmx files
            git.add()
               .addFilepattern("*.jmx")
               .call();
            
            // Check if there are any staged changes
            var status = git.status().call();
            if (status.getAdded().isEmpty() && status.getChanged().isEmpty()) {
                return "No .jmx files to snapshot";
            }
            
            // Create commit with timestamp
            String timestamp = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                .format(new java.util.Date());
            String message = "Snapshot: " + timestamp;
            
            var commit = git.commit()
                .setMessage(message)
                .call();
            
            return "Created snapshot commit: " + commit.abbreviate(7).name();
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("JMeter snapshot failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git jmeter-tag-baseline command.
     * 
     * Creates an annotated tag for baseline tracking.
     * 
     * Requirements: 21.3, 21.6
     */
    private String executeJMeterTagBaseline(Git git) throws Exception {
        try {
            // Create tag name with timestamp
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss")
                .format(new java.util.Date());
            String tagName = "baseline-" + timestamp;
            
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
            
            // Create annotated tag
            git.tag()
               .setName(tagName)
               .setAnnotated(true)
               .setMessage("JMeter baseline: " + timestamp)
               .call();
            
            return "Created baseline tag: " + tagName;
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            throw new GitException("JMeter tag baseline failed: " + e.getMessage());
        }
    }
}
