package com.tiltguard.api.intervention;

/** Concrete actions an operator can surface to a player, ordered by escalation. */
public enum InterventionAction {
    MONITOR,
    REALITY_CHECK,
    SESSION_TIME_REMINDER,
    NET_POSITION_REMINDER,
    DEPOSIT_LIMIT_PROMPT,
    COOL_OFF_SUGGESTION,
    SUPPORT_RESOURCES
}
