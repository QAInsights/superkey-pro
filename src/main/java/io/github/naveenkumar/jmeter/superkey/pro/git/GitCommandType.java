package io.github.naveenkumar.jmeter.superkey.pro.git;

/**
 * Enum defining all supported Git command types.
 * 
 * This enum categorizes Git commands into logical groups:
 * - Repository setup (INIT, CLONE)
 * - Status and information (STATUS, LOG, DIFF, SHOW, BRANCH, REMOTE, LS_FILES)
 * - Staging and committing (ADD, RESTORE_STAGED, COMMIT)
 * - Branching (CHECKOUT, SWITCH, BRANCH_DELETE, BRANCH_RENAME)
 * - Remote operations (FETCH, PUSH)
 * - Stash operations (STASH, STASH_POP, STASH_APPLY, STASH_LIST, STASH_DROP, STASH_CLEAR)
 * - Undoing changes (RESTORE, RESET)
 * - Tagging (TAG, TAG_DELETE)
 * - Search and blame (GREP, BLAME)
 * - Configuration (CONFIG)
 * - JMeter-specific presets (JMETER_INIT, JMETER_SNAPSHOT, JMETER_TAG_BASELINE)
 * 
 * Requirements: 1.2
 */
public enum GitCommandType {
    // Repository setup
    INIT,
    CLONE,
    
    // Status & info
    STATUS,
    LOG,
    DIFF,
    SHOW,
    BRANCH,
    REMOTE,
    LS_FILES,
    
    // Staging & committing
    ADD,
    RESTORE_STAGED,
    COMMIT,
    
    // Branching
    CHECKOUT,
    SWITCH,
    BRANCH_DELETE,
    BRANCH_RENAME,
    
    // Remote operations
    FETCH,
    PUSH,
    
    // Stash operations
    STASH,
    STASH_POP,
    STASH_APPLY,
    STASH_LIST,
    STASH_DROP,
    STASH_CLEAR,
    
    // Undoing changes
    RESTORE,
    RESET,
    
    // Tagging
    TAG,
    TAG_DELETE,
    
    // Search & blame
    GREP,
    BLAME,
    
    // Configuration
    CONFIG,
    
    // JMeter-specific presets
    JMETER_INIT,
    JMETER_SNAPSHOT,
    JMETER_TAG_BASELINE
}
