package io.github.naveenkumar.jmeter.superkey.pro.git;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Parser for Git command strings entered by users in the SuperKey dialog.
 * 
 * This class converts user-entered Git command strings (e.g., "git add .", "git commit -m 'message'")
 * into structured GitCommand objects that can be executed by GitCommandExecutor.
 * 
 * The parser uses regex patterns to match and extract command components:
 * - Command type (status, add, commit, push, etc.)
 * - Arguments (file paths, commit messages, branch names, etc.)
 * - Flags (-a, -m, --force, etc.)
 * 
 * Supported command categories:
 * - Repository setup: init, clone
 * - Status & info: status, log, diff, show, branch, remote, ls-files
 * - Staging & committing: add, restore --staged, commit
 * - Branching: checkout, switch, branch operations
 * - Remote operations: fetch, push
 * - Stash operations: stash, stash pop, stash apply, etc.
 * - Undoing: restore, reset
 * - Tagging: tag operations
 * - Search & blame: grep, blame
 * - Configuration: config
 * - JMeter presets: jmeter-init, jmeter-snapshot, jmeter-tag-baseline
 * 
 * Example usage:
 * <pre>
 * GitCommandParser parser = new GitCommandParser();
 * GitCommand cmd = parser.parse("git commit -m \"Initial commit\"");
 * // Returns: GitCommand{type=COMMIT, arguments={message=Initial commit}, flags={}}
 * </pre>
 * 
 * Requirements: 1.1, 1.2, 1.3, 1.4
 */
public class GitCommandParser {
    private static final Logger log = LoggerFactory.getLogger(GitCommandParser.class);
    
    // Repository setup patterns
    private static final Pattern INIT_PATTERN = Pattern.compile("^git\\s+init\\s*$");
    private static final Pattern CLONE_PATTERN = Pattern.compile("^git\\s+clone\\s+(?:-b\\s+(\\S+)\\s+)?(\\S+)\\s*$");
    
    // Status & info patterns
    private static final Pattern STATUS_PATTERN = Pattern.compile("^git\\s+status\\s*$");
    private static final Pattern LOG_PATTERN = Pattern.compile("^git\\s+log(?:\\s+-n\\s+(\\d+))?(?:\\s+--grep\\s+[\"']?([^\"']+)[\"']?)?(?:\\s+-S\\s+[\"']?([^\"']+)[\"']?)?\\s*$");
    private static final Pattern DIFF_PATTERN = Pattern.compile("^git\\s+diff(?:\\s+(--staged|--cached))?(?:\\s+(\\S+))?(?:\\s+(\\S+))?\\s*$");
    private static final Pattern SHOW_PATTERN = Pattern.compile("^git\\s+show(?:\\s+(\\S+?)(?::(\\S+))?)?\\s*$");
    private static final Pattern BRANCH_LIST_PATTERN = Pattern.compile("^git\\s+branch\\s*$");
    private static final Pattern REMOTE_LIST_PATTERN = Pattern.compile("^git\\s+remote(?:\\s+(-v))?\\s*$");
    private static final Pattern LS_FILES_PATTERN = Pattern.compile("^git\\s+ls-files\\s*$");
    
    // Staging & committing patterns
    private static final Pattern ADD_PATTERN = Pattern.compile("^git\\s+add\\s+(.+)$");
    private static final Pattern RESTORE_STAGED_PATTERN = Pattern.compile("^git\\s+restore\\s+--staged\\s+(.+)$");
    private static final Pattern COMMIT_PATTERN = Pattern.compile("^git\\s+commit(?:\\s+(-[am]+))?(?:\\s+-m\\s+[\"']([^\"']*)[\"'])?(?:\\s+(--amend))?(?:\\s+(--no-edit))?\\s*$");
    
    // Branching patterns - support both quoted and unquoted branch names
    private static final Pattern CHECKOUT_PATTERN = Pattern.compile("^git\\s+checkout(?:\\s+(-b))?(?:\\s+(--))?\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    private static final Pattern SWITCH_PATTERN = Pattern.compile("^git\\s+switch(?:\\s+(-c))?\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    private static final Pattern BRANCH_CREATE_PATTERN = Pattern.compile("^git\\s+branch\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    private static final Pattern BRANCH_DELETE_PATTERN = Pattern.compile("^git\\s+branch\\s+(-[dD])\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    private static final Pattern BRANCH_RENAME_PATTERN = Pattern.compile("^git\\s+branch\\s+-m\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    
    // Remote operations patterns
    private static final Pattern FETCH_PATTERN = Pattern.compile("^git\\s+fetch(?:\\s+(--all))?(?:\\s+(\\S+))?\\s*$");
    private static final Pattern PUSH_PATTERN = Pattern.compile("^git\\s+push(?:\\s+(--force-with-lease))?(?:\\s+(--tags))?(?:\\s+(-u))?(?:\\s+(\\S+))?(?:\\s+(\\S+))?\\s*$");
    
    // Stash patterns
    private static final Pattern STASH_PATTERN = Pattern.compile("^git\\s+stash\\s*$");
    private static final Pattern STASH_POP_PATTERN = Pattern.compile("^git\\s+stash\\s+pop(?:\\s+(stash@\\{\\d+\\}))?\\s*$");
    private static final Pattern STASH_APPLY_PATTERN = Pattern.compile("^git\\s+stash\\s+apply(?:\\s+(stash@\\{\\d+\\}))?\\s*$");
    private static final Pattern STASH_LIST_PATTERN = Pattern.compile("^git\\s+stash\\s+list\\s*$");
    private static final Pattern STASH_DROP_PATTERN = Pattern.compile("^git\\s+stash\\s+drop(?:\\s+(stash@\\{\\d+\\}))?\\s*$");
    private static final Pattern STASH_CLEAR_PATTERN = Pattern.compile("^git\\s+stash\\s+clear\\s*$");
    
    // Undoing patterns
    private static final Pattern RESTORE_PATTERN = Pattern.compile("^git\\s+restore\\s+(.+)$");
    private static final Pattern RESET_PATTERN = Pattern.compile("^git\\s+reset(?:\\s+(--soft|--mixed|--hard))?(?:\\s+(\\S+))?\\s*$");
    
    // Tagging patterns - support both quoted and unquoted values
    private static final Pattern TAG_LIST_PATTERN = Pattern.compile("^git\\s+tag\\s*$");
    private static final Pattern TAG_CREATE_PATTERN = Pattern.compile("^git\\s+tag(?:\\s+(-a))?\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))(?:\\s+-m\\s+(?:\"([^\"]+)\"|'([^']+)'))?\\s*$");
    private static final Pattern TAG_DELETE_PATTERN = Pattern.compile("^git\\s+tag\\s+-d\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    
    // Search & blame patterns - support both quoted and unquoted values
    private static final Pattern GREP_PATTERN = Pattern.compile("^git\\s+grep\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))(?:\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+)))?\\s*$");
    private static final Pattern BLAME_PATTERN = Pattern.compile("^git\\s+blame\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    
    // Configuration patterns - support both quoted and unquoted values
    private static final Pattern CONFIG_LIST_PATTERN = Pattern.compile("^git\\s+config\\s+--list\\s*$");
    private static final Pattern CONFIG_GET_PATTERN = Pattern.compile("^git\\s+config\\s+(\\S+)\\s*$");
    private static final Pattern CONFIG_SET_PATTERN = Pattern.compile("^git\\s+config\\s+(\\S+)\\s+(?:\"([^\"]+)\"|'([^']+)'|(\\S+))\\s*$");
    
    // Remote management patterns
    private static final Pattern REMOTE_ADD_PATTERN = Pattern.compile("^git\\s+remote\\s+add\\s+(\\S+)\\s+(\\S+)\\s*$");
    private static final Pattern REMOTE_REMOVE_PATTERN = Pattern.compile("^git\\s+remote\\s+remove\\s+(\\S+)\\s*$");
    
    // JMeter preset patterns
    private static final Pattern JMETER_INIT_PATTERN = Pattern.compile("^git\\s+jmeter-init\\s*$");
    private static final Pattern JMETER_SNAPSHOT_PATTERN = Pattern.compile("^git\\s+jmeter-snapshot\\s*$");
    private static final Pattern JMETER_TAG_BASELINE_PATTERN = Pattern.compile("^git\\s+jmeter-tag-baseline\\s*$");
    
    /**
     * Parse a Git command string into a GitCommand object.
     * 
     * This method attempts to match the input string against all supported command patterns.
     * If a match is found, it extracts the command type, arguments, and flags, and returns
     * a structured GitCommand object.
     * 
     * @param commandString The user-entered command string (e.g., "git add .", "git commit -m 'message'")
     * @return GitCommand object representing the parsed command, or null if not a Git command
     * @throws GitParseException if the command is a Git command but has invalid syntax
     * 
     * Requirements: 1.1, 1.2, 1.3, 1.4
     */
    public GitCommand parse(String commandString) throws GitParseException {
        if (commandString == null || commandString.trim().isEmpty()) {
            log.debug("Received null or empty command string");
            return null;
        }
        
        String normalized = commandString.trim();
        log.debug("Parsing Git command: {}", normalized);
        
        // Check if it's a Git command
        if (!isGitCommand(normalized)) {
            log.debug("Command is not a Git command: {}", normalized);
            return null;
        }
        
        // Try to match against each pattern in order of specificity
        
        // Repository setup
        if (INIT_PATTERN.matcher(normalized).matches()) {
            log.debug("Parsed as INIT command");
            return new GitCommand(GitCommandType.INIT);
        }
        
        Matcher cloneMatcher = CLONE_PATTERN.matcher(normalized);
        if (cloneMatcher.matches()) {
            log.debug("Parsed as CLONE command");
            GitCommand cmd = new GitCommand(GitCommandType.CLONE);
            if (cloneMatcher.group(1) != null) {
                cmd.withArgument("branch", cloneMatcher.group(1));
            }
            cmd.withArgument("url", cloneMatcher.group(2));
            return cmd;
        }
        
        // Status & info
        if (STATUS_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.STATUS);
        }
        
        Matcher logMatcher = LOG_PATTERN.matcher(normalized);
        if (logMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.LOG);
            if (logMatcher.group(1) != null) {
                cmd.withArgument("count", logMatcher.group(1));
            }
            if (logMatcher.group(2) != null) {
                cmd.withArgument("grep", logMatcher.group(2));
            }
            if (logMatcher.group(3) != null) {
                cmd.withArgument("search", logMatcher.group(3));
            }
            return cmd;
        }
        
        Matcher diffMatcher = DIFF_PATTERN.matcher(normalized);
        if (diffMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.DIFF);
            if (diffMatcher.group(1) != null) {
                cmd.withFlag("staged", true);
            }
            if (diffMatcher.group(2) != null) {
                cmd.withArgument("path", diffMatcher.group(2));
            }
            if (diffMatcher.group(3) != null) {
                cmd.withArgument("commit2", diffMatcher.group(3));
            }
            return cmd;
        }
        
        Matcher showMatcher = SHOW_PATTERN.matcher(normalized);
        if (showMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.SHOW);
            if (showMatcher.group(1) != null) {
                cmd.withArgument("commit", showMatcher.group(1));
            }
            if (showMatcher.group(2) != null) {
                cmd.withArgument("file", showMatcher.group(2));
            }
            return cmd;
        }
        
        if (LS_FILES_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.LS_FILES);
        }
        
        // Remote list (must come before branch list due to similar patterns)
        Matcher remoteListMatcher = REMOTE_LIST_PATTERN.matcher(normalized);
        if (remoteListMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.REMOTE);
            if (remoteListMatcher.group(1) != null) {
                cmd.withFlag("verbose", true);
            }
            return cmd;
        }
        
        // Remote management
        Matcher remoteAddMatcher = REMOTE_ADD_PATTERN.matcher(normalized);
        if (remoteAddMatcher.matches()) {
            return new GitCommand(GitCommandType.REMOTE)
                .withArgument("operation", "add")
                .withArgument("name", remoteAddMatcher.group(1))
                .withArgument("url", remoteAddMatcher.group(2));
        }
        
        Matcher remoteRemoveMatcher = REMOTE_REMOVE_PATTERN.matcher(normalized);
        if (remoteRemoveMatcher.matches()) {
            return new GitCommand(GitCommandType.REMOTE)
                .withArgument("operation", "remove")
                .withArgument("name", remoteRemoveMatcher.group(1));
        }
        
        // Branching (order matters: specific patterns before general ones)
        Matcher branchDeleteMatcher = BRANCH_DELETE_PATTERN.matcher(normalized);
        if (branchDeleteMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.BRANCH_DELETE);
            String branchName = extractQuotedOrUnquoted(branchDeleteMatcher, 2, 3, 4);
            cmd.withArgument("name", branchName);
            if ("-D".equals(branchDeleteMatcher.group(1))) {
                cmd.withFlag("force", true);
            }
            return cmd;
        }
        
        Matcher branchRenameMatcher = BRANCH_RENAME_PATTERN.matcher(normalized);
        if (branchRenameMatcher.matches()) {
            String oldName = extractQuotedOrUnquoted(branchRenameMatcher, 1, 2, 3);
            String newName = extractQuotedOrUnquoted(branchRenameMatcher, 4, 5, 6);
            return new GitCommand(GitCommandType.BRANCH_RENAME)
                .withArgument("oldName", oldName)
                .withArgument("newName", newName);
        }
        
        Matcher branchCreateMatcher = BRANCH_CREATE_PATTERN.matcher(normalized);
        if (branchCreateMatcher.matches()) {
            String branchName = extractQuotedOrUnquoted(branchCreateMatcher, 1, 2, 3);
            return new GitCommand(GitCommandType.BRANCH)
                .withArgument("name", branchName);
        }
        
        if (BRANCH_LIST_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.BRANCH);
        }
        
        // Checkout and switch
        Matcher checkoutMatcher = CHECKOUT_PATTERN.matcher(normalized);
        if (checkoutMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.CHECKOUT);
            if (checkoutMatcher.group(1) != null) {
                cmd.withFlag("create", true);
            }
            if (checkoutMatcher.group(2) != null) {
                cmd.withFlag("discard", true);
            }
            String branchName = extractQuotedOrUnquoted(checkoutMatcher, 3, 4, 5);
            cmd.withArgument("name", branchName);  // Changed from "branch" to "name" to match executor
            return cmd;
        }
        
        Matcher switchMatcher = SWITCH_PATTERN.matcher(normalized);
        if (switchMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.SWITCH);
            if (switchMatcher.group(1) != null) {
                cmd.withFlag("create", true);
            }
            String branchName = extractQuotedOrUnquoted(switchMatcher, 2, 3, 4);
            cmd.withArgument("name", branchName);  // Changed from "branch" to "name" to match executor
            return cmd;
        }
        
        // Staging & committing (restore --staged must come before restore)
        Matcher restoreStagedMatcher = RESTORE_STAGED_PATTERN.matcher(normalized);
        if (restoreStagedMatcher.matches()) {
            return new GitCommand(GitCommandType.RESTORE_STAGED)
                .withArgument("path", restoreStagedMatcher.group(1));
        }
        
        Matcher addMatcher = ADD_PATTERN.matcher(normalized);
        if (addMatcher.matches()) {
            return new GitCommand(GitCommandType.ADD)
                .withArgument("filepattern", addMatcher.group(1).trim());
        }
        
        Matcher commitMatcher = COMMIT_PATTERN.matcher(normalized);
        if (commitMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.COMMIT);
            
            String flags = commitMatcher.group(1);
            if (flags != null) {
                if (flags.contains("a")) {
                    cmd.withFlag("all", true);
                }
                if (flags.contains("m")) {
                    // -m flag is present, message should be in group 2
                }
            }
            
            if (commitMatcher.group(2) != null) {
                cmd.withArgument("message", commitMatcher.group(2));
            }
            
            if (commitMatcher.group(3) != null) {
                cmd.withFlag("amend", true);
            }
            
            if (commitMatcher.group(4) != null) {
                cmd.withFlag("no-edit", true);
            }
            
            return cmd;
        }
        
        // Remote operations
        Matcher fetchMatcher = FETCH_PATTERN.matcher(normalized);
        if (fetchMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.FETCH);
            if (fetchMatcher.group(1) != null) {
                cmd.withFlag("all", true);
            }
            if (fetchMatcher.group(2) != null) {
                cmd.withArgument("remote", fetchMatcher.group(2));
            }
            return cmd;
        }
        
        Matcher pushMatcher = PUSH_PATTERN.matcher(normalized);
        if (pushMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.PUSH);
            if (pushMatcher.group(1) != null) {
                cmd.withFlag("force-with-lease", true);
            }
            if (pushMatcher.group(2) != null) {
                cmd.withFlag("tags", true);
            }
            if (pushMatcher.group(3) != null) {
                cmd.withFlag("set-upstream", true);
            }
            if (pushMatcher.group(4) != null) {
                cmd.withArgument("remote", pushMatcher.group(4));
            }
            if (pushMatcher.group(5) != null) {
                cmd.withArgument("branch", pushMatcher.group(5));
            }
            return cmd;
        }
        
        // Stash operations (specific patterns before general)
        if (STASH_LIST_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.STASH_LIST);
        }
        
        if (STASH_CLEAR_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.STASH_CLEAR);
        }
        
        Matcher stashPopMatcher = STASH_POP_PATTERN.matcher(normalized);
        if (stashPopMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.STASH_POP);
            if (stashPopMatcher.group(1) != null) {
                cmd.withArgument("stash", stashPopMatcher.group(1));
            }
            return cmd;
        }
        
        Matcher stashApplyMatcher = STASH_APPLY_PATTERN.matcher(normalized);
        if (stashApplyMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.STASH_APPLY);
            if (stashApplyMatcher.group(1) != null) {
                cmd.withArgument("stash", stashApplyMatcher.group(1));
            }
            return cmd;
        }
        
        Matcher stashDropMatcher = STASH_DROP_PATTERN.matcher(normalized);
        if (stashDropMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.STASH_DROP);
            if (stashDropMatcher.group(1) != null) {
                cmd.withArgument("stash", stashDropMatcher.group(1));
            }
            return cmd;
        }
        
        if (STASH_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.STASH);
        }
        
        // Undoing
        Matcher restoreMatcher = RESTORE_PATTERN.matcher(normalized);
        if (restoreMatcher.matches()) {
            return new GitCommand(GitCommandType.RESTORE)
                .withArgument("path", restoreMatcher.group(1).trim());
        }
        
        Matcher resetMatcher = RESET_PATTERN.matcher(normalized);
        if (resetMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.RESET);
            if (resetMatcher.group(1) != null) {
                String mode = resetMatcher.group(1).substring(2); // Remove "--" prefix
                cmd.withArgument("mode", mode);
            }
            if (resetMatcher.group(2) != null) {
                cmd.withArgument("commit", resetMatcher.group(2));
            }
            return cmd;
        }
        
        // Tagging (specific patterns before general)
        Matcher tagDeleteMatcher = TAG_DELETE_PATTERN.matcher(normalized);
        if (tagDeleteMatcher.matches()) {
            String tagName = extractQuotedOrUnquoted(tagDeleteMatcher, 1, 2, 3);
            return new GitCommand(GitCommandType.TAG_DELETE)
                .withArgument("name", tagName);
        }
        
        Matcher tagCreateMatcher = TAG_CREATE_PATTERN.matcher(normalized);
        if (tagCreateMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.TAG);
            if (tagCreateMatcher.group(1) != null) {
                cmd.withFlag("annotated", true);
            }
            String tagName = extractQuotedOrUnquoted(tagCreateMatcher, 2, 3, 4);
            cmd.withArgument("name", tagName);
            // Message is in groups 5 (double-quoted) or 6 (single-quoted)
            if (tagCreateMatcher.group(5) != null) {
                cmd.withArgument("message", tagCreateMatcher.group(5));
            } else if (tagCreateMatcher.group(6) != null) {
                cmd.withArgument("message", tagCreateMatcher.group(6));
            }
            return cmd;
        }
        
        if (TAG_LIST_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.TAG);
        }
        
        // Search & blame
        Matcher grepMatcher = GREP_PATTERN.matcher(normalized);
        if (grepMatcher.matches()) {
            GitCommand cmd = new GitCommand(GitCommandType.GREP);
            String pattern = extractQuotedOrUnquoted(grepMatcher, 1, 2, 3);
            cmd.withArgument("pattern", pattern);
            String path = extractQuotedOrUnquoted(grepMatcher, 4, 5, 6);
            if (path != null) {
                cmd.withArgument("path", path);
            }
            return cmd;
        }
        
        Matcher blameMatcher = BLAME_PATTERN.matcher(normalized);
        if (blameMatcher.matches()) {
            String file = extractQuotedOrUnquoted(blameMatcher, 1, 2, 3);
            return new GitCommand(GitCommandType.BLAME)
                .withArgument("file", file);
        }
        
        // Configuration (specific patterns before general)
        if (CONFIG_LIST_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.CONFIG)
                .withFlag("list", true);
        }
        
        Matcher configSetMatcher = CONFIG_SET_PATTERN.matcher(normalized);
        if (configSetMatcher.matches()) {
            String value = extractQuotedOrUnquoted(configSetMatcher, 2, 3, 4);
            return new GitCommand(GitCommandType.CONFIG)
                .withArgument("key", configSetMatcher.group(1))
                .withArgument("value", value);
        }
        
        Matcher configGetMatcher = CONFIG_GET_PATTERN.matcher(normalized);
        if (configGetMatcher.matches()) {
            return new GitCommand(GitCommandType.CONFIG)
                .withArgument("key", configGetMatcher.group(1));
        }
        
        // JMeter presets
        if (JMETER_INIT_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.JMETER_INIT);
        }
        
        if (JMETER_SNAPSHOT_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.JMETER_SNAPSHOT);
        }
        
        if (JMETER_TAG_BASELINE_PATTERN.matcher(normalized).matches()) {
            return new GitCommand(GitCommandType.JMETER_TAG_BASELINE);
        }
        
        // If we reach here, it's a Git command but not supported
        log.warn("Unsupported Git command: {}", normalized);
        throw new GitParseException("Command not supported. Type 'git help' for available commands");
    }
    
    /**
     * Check if a command string is a Git command.
     * 
     * This method performs a simple prefix check to determine if the user is attempting
     * to enter a Git command. It does not validate the command syntax.
     * 
     * @param commandString The command string to check
     * @return true if the string starts with "git ", false otherwise
     * 
     * Requirements: 1.1, 1.3
     */
    public boolean isGitCommand(String commandString) {
        return commandString != null && commandString.trim().startsWith("git ");
    }
    
    /**
     * Extract value from matcher groups that support both quoted and unquoted strings.
     * 
     * This helper method checks multiple groups in order (double-quoted, single-quoted, unquoted)
     * and returns the first non-null value found.
     * 
     * @param matcher The regex matcher
     * @param doubleQuoteGroup Group index for double-quoted value
     * @param singleQuoteGroup Group index for single-quoted value
     * @param unquotedGroup Group index for unquoted value
     * @return The extracted value, or null if all groups are null
     */
    private String extractQuotedOrUnquoted(Matcher matcher, int doubleQuoteGroup, int singleQuoteGroup, int unquotedGroup) {
        if (matcher.group(doubleQuoteGroup) != null) {
            return matcher.group(doubleQuoteGroup);
        }
        if (matcher.group(singleQuoteGroup) != null) {
            return matcher.group(singleQuoteGroup);
        }
        return matcher.group(unquotedGroup);
    }
}
