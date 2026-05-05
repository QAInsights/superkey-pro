package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.Repository;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;

/**
 * Handles Git search and inspection commands.
 * 
 * Supported commands:
 * - show: Show commit details or file contents
 * - blame: Show line-by-line authorship information
 * - grep: Search for pattern in tracked files
 * 
 * Requirements: 17.1-17.6, 18.1-18.5
 */
public class GitSearchCommands extends GitCommandExecutorBase {
    
    public GitSearchCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.SHOW ||
               type == GitCommandType.BLAME ||
               type == GitCommandType.GREP;
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case SHOW:
                return executeShow(git, command);
            case BLAME:
                return executeBlame(git, command);
            case GREP:
                return executeGrep(git, command);
            default:
                throw new GitException("Unsupported search command: " + command.getType());
        }
    }
    
    /**
     * Execute git show command.
     * 
     * Shows commit details or file contents:
     * - git show: shows last commit details
     * - git show <commit>: shows specific commit details
     * - git show <commit>:<file>: shows file contents at commit
     * 
     * Requirements: 17.1, 17.2, 17.5, 17.6
     */
    private String executeShow(Git git, GitCommand command) throws Exception {
        String commitArg = command.getArgument("commit");
        String fileArg = command.getArgument("file");
        
        if (fileArg != null) {
            // Show file contents at specific commit
            if (commitArg == null) {
                throw new GitException("Commit hash required for file show: git show <commit>:<file>");
            }
            
            var repository = git.getRepository();
            var objectId = repository.resolve(commitArg);
            if (objectId == null) {
                throw new GitException("fatal: bad revision '" + commitArg + "'");
            }
            
            // Get file contents from commit
            try (var revWalk = new org.eclipse.jgit.revwalk.RevWalk(repository)) {
                var commit = revWalk.parseCommit(objectId);
                var treeWalk = org.eclipse.jgit.treewalk.TreeWalk.forPath(repository, fileArg, commit.getTree());
                
                if (treeWalk == null) {
                    throw new GitException("fatal: path '" + fileArg + "' does not exist in '" + commitArg + "'");
                }
                
                var objectLoader = repository.open(treeWalk.getObjectId(0));
                return new String(objectLoader.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
        } else {
            // Show commit details
            var repository = git.getRepository();
            var objectId = commitArg != null ? repository.resolve(commitArg) : repository.resolve("HEAD");
            
            if (objectId == null) {
                throw new GitException("fatal: bad revision '" + (commitArg != null ? commitArg : "HEAD") + "'");
            }
            
            try (var revWalk = new org.eclipse.jgit.revwalk.RevWalk(repository)) {
                var commit = revWalk.parseCommit(objectId);
                
                StringBuilder result = new StringBuilder();
                result.append("commit ").append(commit.getName()).append("\n");
                result.append("Author: ").append(commit.getAuthorIdent().getName())
                      .append(" <").append(commit.getAuthorIdent().getEmailAddress()).append(">\n");
                result.append("Date:   ").append(commit.getAuthorIdent().getWhen()).append("\n\n");
                result.append("    ").append(commit.getFullMessage()).append("\n");
                
                return result.toString();
            }
        }
    }
    
    /**
     * Execute git blame command.
     * 
     * Shows line-by-line authorship information for a file.
     * 
     * Requirements: 17.3, 17.4, 17.5, 17.6
     */
    private String executeBlame(Git git, GitCommand command) throws Exception {
        String filepath = command.getArgument("file");
        
        if (filepath == null || filepath.trim().isEmpty()) {
            throw new GitException("File path is required for blame command");
        }
        
        filepath = filepath.trim();
        
        try {
            // Check if file exists in repository
            var repository = git.getRepository();
            var headId = repository.resolve("HEAD^{tree}");
            
            if (headId != null) {
                try (var treeWalk = org.eclipse.jgit.treewalk.TreeWalk.forPath(repository, filepath, headId)) {
                    if (treeWalk == null) {
                        throw new GitException("fatal: path '" + filepath + "' does not exist");
                    }
                }
            }
            
            // Execute blame
            var blameResult = git.blame()
                .setFilePath(filepath)
                .call();
            
            if (blameResult == null) {
                throw new GitException("fatal: path '" + filepath + "' does not exist");
            }
            
            StringBuilder result = new StringBuilder();
            int lineCount = blameResult.getResultContents().size();
            
            for (int i = 0; i < lineCount; i++) {
                var commit = blameResult.getSourceCommit(i);
                var author = blameResult.getSourceAuthor(i);
                
                if (commit != null && author != null) {
                    result.append(commit.abbreviate(8).name()).append(" ");
                    result.append("(").append(author.getName()).append(" ");
                    result.append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
                        .format(author.getWhen())).append(" ");
                    result.append(String.format("%4d", i + 1)).append(") ");
                    result.append(blameResult.getResultContents().getString(i));
                    result.append("\n");
                }
            }
            
            return result.toString().trim();
            
        } catch (org.eclipse.jgit.api.errors.GitAPIException e) {
            if (e.getMessage() != null && e.getMessage().contains("does not exist")) {
                throw new GitException("fatal: path '" + filepath + "' does not exist");
            }
            throw new GitException("Blame failed: " + e.getMessage());
        }
    }
    
    /**
     * Execute git grep command.
     * 
     * Searches for a pattern in tracked files.
     * 
     * Requirements: 18.1, 18.2, 18.3, 18.4, 18.5
     */
    private String executeGrep(Git git, GitCommand command) throws Exception {
        String pattern = command.getArgument("pattern");
        String path = command.getArgument("path");
        
        if (pattern == null || pattern.trim().isEmpty()) {
            throw new GitException("Search pattern is required for grep command");
        }
        
        pattern = pattern.trim();
        
        try {
            // Compile regex pattern
            java.util.regex.Pattern regex;
            try {
                regex = java.util.regex.Pattern.compile(pattern);
            } catch (java.util.regex.PatternSyntaxException e) {
                throw new GitException("fatal: invalid pattern: " + pattern);
            }
            
            var repository = git.getRepository();
            var headId = repository.resolve("HEAD^{tree}");
            
            if (headId == null) {
                return "No matches found for '" + pattern + "'";
            }
            
            StringBuilder result = new StringBuilder();
            int matchCount = 0;
            
            // Walk the tree and search in files
            try (var treeWalk = new org.eclipse.jgit.treewalk.TreeWalk(repository)) {
                treeWalk.addTree(headId);
                treeWalk.setRecursive(true);
                
                while (treeWalk.next()) {
                    String filePath = treeWalk.getPathString();
                    
                    // Filter by path if specified
                    if (path != null && !path.trim().isEmpty()) {
                        if (!filePath.startsWith(path.trim())) {
                            continue;
                        }
                    }
                    
                    // Skip binary files (simple heuristic: check file extension)
                    if (filePath.endsWith(".class") || filePath.endsWith(".jar") || 
                        filePath.endsWith(".png") || filePath.endsWith(".jpg") ||
                        filePath.endsWith(".gif") || filePath.endsWith(".zip")) {
                        continue;
                    }
                    
                    // Read file content
                    var objectId = treeWalk.getObjectId(0);
                    var loader = repository.open(objectId);
                    
                    // Skip large files (> 1MB)
                    if (loader.getSize() > 1024 * 1024) {
                        continue;
                    }
                    
                    try {
                        String content = new String(loader.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        String[] lines = content.split("\n");
                        
                        for (int i = 0; i < lines.length; i++) {
                            if (regex.matcher(lines[i]).find()) {
                                result.append(filePath).append(":")
                                      .append(i + 1).append(":")
                                      .append(lines[i]).append("\n");
                                matchCount++;
                            }
                        }
                    } catch (Exception e) {
                        // Skip files that can't be read as text
                        continue;
                    }
                }
            }
            
            if (matchCount == 0) {
                return "No matches found for '" + pattern + "'";
            }
            
            return result.toString().trim();
            
        } catch (org.eclipse.jgit.errors.MissingObjectException e) {
            return "No matches found for '" + pattern + "'";
        } catch (Exception e) {
            throw new GitException("Grep failed: " + e.getMessage());
        }
    }
}
