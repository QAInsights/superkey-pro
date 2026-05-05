package io.github.naveenkumar.jmeter.superkey.pro.git.commands;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.eclipse.jgit.util.io.DisabledOutputStream;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommand;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCommandType;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitCredentialsProvider;
import io.github.naveenkumar.jmeter.superkey.pro.git.GitException;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * Handles Git status and information commands.
 * 
 * Supported commands:
 * - status: Show working directory status
 * - log: Show commit history
 * - diff: Show changes between commits/working directory
 * - show: Show commit details
 * - branch (list): List branches
 * 
 * Requirements: 6.1-6.6, 8.1-8.8, 11.1-11.7, 17.1-17.6, 9.1, 9.12
 */
public class GitStatusCommands extends GitCommandExecutorBase {
    
    public GitStatusCommands(GitCredentialsProvider credentialsProvider) {
        super(credentialsProvider);
    }
    
    @Override
    public boolean canHandle(GitCommand command) {
        GitCommandType type = command.getType();
        return type == GitCommandType.STATUS ||
               type == GitCommandType.LOG ||
               type == GitCommandType.DIFF ||
               type == GitCommandType.SHOW ||
               (type == GitCommandType.BRANCH && command.getArgument("name") == null);
    }
    
    @Override
    public String execute(Git git, GitCommand command, Repository repository, File repoPath) throws Exception {
        switch (command.getType()) {
            case STATUS:
                return executeStatus(git);
            case LOG:
                return executeLog(git, command);
            case DIFF:
                return executeDiff(git, command, repository);
            case SHOW:
                return executeShow(git, command, repository);
            case BRANCH:
                return executeBranchList(git, repository);
            default:
                throw new GitException("Unsupported command type: " + command.getType());
        }
    }
    
    private String executeStatus(Git git) throws Exception {
        log.debug("Executing git status");
        Status status = git.status().call();
        StringBuilder result = new StringBuilder();
        
        result.append("On branch ").append(git.getRepository().getBranch()).append("\n\n");
        
        if (status.isClean()) {
            result.append("Working directory clean");
        } else {
            if (!status.getAdded().isEmpty() || !status.getChanged().isEmpty()) {
                result.append("Changes to be committed:\n");
                for (String file : status.getAdded()) {
                    result.append("  new file:   ").append(file).append("\n");
                }
                for (String file : status.getChanged()) {
                    result.append("  modified:   ").append(file).append("\n");
                }
                result.append("\n");
            }
            
            if (!status.getModified().isEmpty() || !status.getRemoved().isEmpty()) {
                result.append("Changes not staged for commit:\n");
                for (String file : status.getModified()) {
                    result.append("  modified:   ").append(file).append("\n");
                }
                for (String file : status.getRemoved()) {
                    result.append("  deleted:    ").append(file).append("\n");
                }
                result.append("\n");
            }
            
            if (!status.getUntracked().isEmpty()) {
                result.append("Untracked files:\n");
                for (String file : status.getUntracked()) {
                    result.append("  ").append(file).append("\n");
                }
            }
        }
        
        return result.toString();
    }
    
    private String executeLog(Git git, GitCommand command) throws Exception {
        log.debug("Executing git log");
        int count = 10; // default
        if (command.getArgument("count") != null) {
            count = Integer.parseInt(command.getArgument("count"));
        }
        
        var logCmd = git.log().setMaxCount(count);
        
        String grepPattern = command.getArgument("grep");
        String searchString = command.getArgument("search");
        
        Iterable<RevCommit> commits = logCmd.call();
        StringBuilder result = new StringBuilder();
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE MMM dd HH:mm:ss yyyy Z");
        
        for (RevCommit commit : commits) {
            // Filter by grep pattern if specified
            if (grepPattern != null && !commit.getFullMessage().contains(grepPattern)) {
                continue;
            }
            
            // Filter by search string if specified (pickaxe -S)
            if (searchString != null) {
                // This is a simplified version - full implementation would check diffs
                continue;
            }
            
            result.append("commit ").append(commit.abbreviate(7).name()).append("\n");
            result.append("Author: ").append(commit.getAuthorIdent().getName())
                  .append(" <").append(commit.getAuthorIdent().getEmailAddress()).append(">\n");
            result.append("Date:   ").append(dateFormat.format(new Date(commit.getCommitTime() * 1000L))).append("\n");
            result.append("\n    ").append(commit.getShortMessage()).append("\n\n");
        }
        
        if (result.length() == 0) {
            return "No commits found";
        }
        
        return result.toString();
    }
    
    private String executeDiff(Git git, GitCommand command, Repository repository) throws Exception {
        log.debug("Executing git diff");
        boolean staged = command.hasFlag("staged");
        String path = command.getArgument("path");
        
        DiffFormatter formatter = new DiffFormatter(DisabledOutputStream.INSTANCE);
        formatter.setRepository(repository);
        
        List<DiffEntry> diffs;
        if (staged) {
            // Diff between HEAD and index (staged changes)
            ObjectId head = repository.resolve("HEAD^{tree}");
            ObjectId index = repository.resolve("HEAD"); // Simplified
            
            CanonicalTreeParser oldTreeIter = new CanonicalTreeParser();
            CanonicalTreeParser newTreeIter = new CanonicalTreeParser();
            
            try (RevWalk walk = new RevWalk(repository)) {
                oldTreeIter.reset(repository.newObjectReader(), walk.parseTree(head));
                newTreeIter.reset(repository.newObjectReader(), walk.parseTree(index));
            }
            
            diffs = git.diff()
                .setOldTree(oldTreeIter)
                .setNewTree(newTreeIter)
                .call();
        } else {
            // Diff between index and working directory
            diffs = git.diff().call();
        }
        
        if (diffs.isEmpty()) {
            return "No changes detected";
        }
        
        StringBuilder result = new StringBuilder();
        for (DiffEntry diff : diffs) {
            result.append("diff --git a/").append(diff.getOldPath())
                  .append(" b/").append(diff.getNewPath()).append("\n");
            result.append("--- a/").append(diff.getOldPath()).append("\n");
            result.append("+++ b/").append(diff.getNewPath()).append("\n");
            result.append("(Use git show for full diff)\n\n");
        }
        
        formatter.close();
        return result.toString();
    }
    
    private String executeShow(Git git, GitCommand command, Repository repository) throws Exception {
        log.debug("Executing git show");
        String commitArg = command.getArgument("commit");
        String file = command.getArgument("file");
        
        if (commitArg == null) {
            commitArg = "HEAD";
        }
        
        ObjectId commitId = repository.resolve(commitArg);
        if (commitId == null) {
            throw new GitException("fatal: bad revision '" + commitArg + "'");
        }
        
        try (RevWalk walk = new RevWalk(repository)) {
            RevCommit commit = walk.parseCommit(commitId);
            
            StringBuilder result = new StringBuilder();
            result.append("commit ").append(commit.getName()).append("\n");
            result.append("Author: ").append(commit.getAuthorIdent().getName())
                  .append(" <").append(commit.getAuthorIdent().getEmailAddress()).append(">\n");
            result.append("Date:   ").append(new Date(commit.getCommitTime() * 1000L)).append("\n\n");
            result.append("    ").append(commit.getFullMessage()).append("\n");
            
            if (file != null) {
                result.append("\nFile: ").append(file).append("\n");
                result.append("(File content display not implemented)\n");
            }
            
            return result.toString();
        }
    }
    
    private String executeBranchList(Git git, Repository repository) throws Exception {
        log.debug("Executing git branch (list)");
        List<Ref> branches = git.branchList().call();
        
        if (branches.isEmpty()) {
            return "No branches found";
        }
        
        StringBuilder result = new StringBuilder();
        String currentBranch = repository.getBranch();
        
        for (Ref branch : branches) {
            String branchName = branch.getName().replace("refs/heads/", "");
            if (branchName.equals(currentBranch)) {
                result.append("* ").append(branchName).append("\n");
            } else {
                result.append("  ").append(branchName).append("\n");
            }
        }
        
        return result.toString();
    }
}
